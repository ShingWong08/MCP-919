"""
The decompile command: the vanilla jars become sources in src, patched, cleaned up, renamed
and compiled once, so later runs can tell which classes a mod changed.
"""

import argparse
import logging
import time
from concurrent.futures import Executor
from functools import partial
from pathlib import Path

from mcp import accessors, md5s
from mcp.commands.recompile import updateMD5Side
from mcp.commands.reformat import reformatFixes
from mcp.commands.updatenames import renameSide
from mcp.errors import ToolFailed
from mcp.minecraft.install import installClient
from mcp.minecraft.libraries import classpath, clientLibraries
from mcp.settings import CONF_DIR, LIB_DIR, TEMP_DIR
from mcp.sides import CLIENT, Side, forEachSide, selectedSides
from mcp.text import comments, passes
from mcp.tools import (
    applydiff,
    astyle,
    jdk,
    mcinjector,
    renamelocals,
    specialsource,
    vineflower,
)

log = logging.getLogger(__name__)

# The launcher class that startclient runs; it joins the client sources.
START_JAVA = CONF_DIR / "patches" / "Start.java"


def decompile(options: argparse.Namespace) -> None:
    """
    Command: decompile the selected sides into src, then reformat, rename and recompile.

    Parameters:
        Mandatory:
            - options (argparse.Namespace): Parsed decompile options.
    """

    if options.onlyPatch:
        options.noComments = options.noReformat = True
        options.noRenamer = options.noRecompile = True
    sides = selectedSides(options)
    jdk.findJdkBin()
    TEMP_DIR.mkdir(exist_ok = True)
    LIB_DIR.mkdir(exist_ok = True)

    libraries = []
    if CLIENT in sides:
        if not options.noCopy:
            installClient(options.workDir)
        if CLIENT.vanillaJar.is_file():
            libraries = clientLibraries()

    with passes.makePool() as pool:
        forEachSide(sides, partial(decompileSide, options = options, pool = pool,
                                   libraries = libraries))


def decompileSide(
    side: Side,
    options: argparse.Namespace,
    pool: Executor,
    libraries: list[Path],
) -> None:
    """
    Decompile one side: SpecialSource, MCInjector, Vineflower, fixes and patches, then the
    optional reformat, rename and recompile.

    Parameters:
        Mandatory:
            - side (Side): The side.
            - options (argparse.Namespace): Parsed decompile options.
            - pool (Executor): Runs the text fixes.
            - libraries (list[Path]): The client libraries, empty for the server.
    Raises:
        ToolFailed: A tool failed, including the first compile.
    """

    if not side.vanillaJar.is_file():
        log.warning("!! Missing %s jar file %s. Aborting !!", side.name, side.vanillaJar)
        return
    if side.isDecompiled():
        log.warning("!! %s already decompiled. Run cleanup before decompiling again !!",
                    side.name)
        return

    startTime = time.perf_counter()
    log.info("== Decompiling %s using Vineflower ==", side.name)
    md5s.checkJarMD5(side)
    log.info("> [%s] Applying SpecialSource", side.name)
    # Generics need the local variable tables, so -l only counts together with -g.
    keepGenerics = not options.killGenerics
    keepLvt = not options.killLvt or keepGenerics
    specialsource.remapToSrg(side, keepLvt = keepLvt, keepGenerics = keepGenerics)
    log.info("> [%s] Applying MCInjector", side.name)
    mcinjector.injectExceptions(side)
    accessors.writeAccessors(side.srgJar, side.accessors)
    log.info("> [%s] Decompiling", side.name)
    decompiledDir = vineflower.decompileJar(side, libraries)
    log.info("> [%s] Writing and fixing sources", side.name)
    passes.extractSources(pool, decompiledDir, side.srcDir)
    if side is CLIENT:
        passes.writeSource(side.srcDir / START_JAVA.name, passes.readSource(START_JAVA))
    log.info("> [%s] Applying patches", side.name)
    applydiff.applyPatches(side)

    if options.noReformat:
        log.info("> [%s] Cleaning comments", side.name)
        passes.fixSources(pool, side.srcDir, (comments.stripComments,))
    else:
        log.info("> [%s] Cleaning comments and sources", side.name)
        passes.fixSources(pool, side.srcDir, (comments.stripComments, *reformatFixes(side)))
        log.info("> [%s] Reformating sources", side.name)
        astyle.formatSources(side)
    log.info("- [%s] Done in %.2f seconds", side.name, time.perf_counter() - startTime)

    if options.noRenamer:
        log.warning("!! [%s] renaming disabled !!", side.name)
    else:
        renameSide(side, pool, withJavadoc = not options.noComments)
        # After the CSV names: getCurrentItem() can then name a local currentItem.
        log.info("> [%s] Renaming local variables", side.name)
        try:
            log.info("- [%s] %s", side.name, renamelocals.renameLocals(side, classpath(side)))
        except ToolFailed:
            log.error("!! %s sources do not compile, correct source then run updatemd5 !!",
                      side.name)
            raise

    if options.noRecompile:
        log.info("!! [%s] recompile disabled !!", side.name)
        return
    try:
        updateMD5Side(side)
    except ToolFailed:
        log.error("!! Initial %s recompile failed, correct source then run updatemd5 !!",
                  side.name)
        raise
