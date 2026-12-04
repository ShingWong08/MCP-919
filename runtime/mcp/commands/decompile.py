"""
The decompile command: the vanilla jars become sources in src, patched, cleaned up, renamed
and compiled once, so later runs can tell which classes a mod changed.
"""

import argparse
import time
from concurrent.futures import Executor
from functools import partial
from pathlib import Path

from mcp import accessors, md5s
from mcp.commands.recompile import updateMD5Side
from mcp.commands.reformat import reformatFixes
from mcp.commands.updatenames import renameSide
from mcp.console import done, fail, heading, skip, step, warn
from mcp.errors import ToolFailed
from mcp.minecraft.install import installClient
from mcp.minecraft.libraries import classpath, clientLibraries
from mcp.settings import CONF_DIR, LIB_DIR, TEMP_DIR
from mcp.sides import CLIENT, Side, forEachSide, joinNames, selectedSides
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
    heading(f"Decompile {joinNames(sides)}")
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
        warn(f"Skipped: no jar at {side.vanillaJar}", side.name,
             hint = "-w copies the client from a .minecraft folder; the server jar has to "
                    "be placed there by hand")
        return
    if side.isDecompiled():
        warn("Skipped: already decompiled", side.name,
             hint = "Run cleanup first to decompile again")
        return

    startTime = time.perf_counter()
    md5s.checkJarMD5(side)
    step("Renaming to SRG names (SpecialSource)", side.name)
    # Generics need the local variable tables, so -l only counts together with -g.
    keepGenerics = not options.killGenerics
    keepLvt = not options.killLvt or keepGenerics
    specialsource.remapToSrg(side, keepLvt = keepLvt, keepGenerics = keepGenerics)
    step("Adding exceptions and parameter names (MCInjector)", side.name)
    mcinjector.injectExceptions(side)
    accessors.writeAccessors(side.srgJar, side.accessors)
    step("Decompiling (Vineflower)", side.name)
    decompiledDir = vineflower.decompileJar(side, libraries)
    step("Writing the sources and fixing known problems", side.name)
    passes.extractSources(pool, decompiledDir, side.srcDir)
    if side is CLIENT:
        passes.writeSource(side.srcDir / START_JAVA.name, passes.readSource(START_JAVA))
    step("Applying patches", side.name)
    applydiff.applyPatches(side)

    if options.noReformat:
        step("Stripping comments", side.name)
        passes.fixSources(pool, side.srcDir, (comments.stripComments,))
    else:
        step("Stripping comments and tidying the code", side.name)
        passes.fixSources(pool, side.srcDir, (comments.stripComments, *reformatFixes(side)))
        step("Formatting with astyle", side.name)
        astyle.formatSources(side)
    done(f"Sources written in {time.perf_counter() - startTime:.1f} s", side.name)

    if options.noRenamer:
        skip("Keeping SRG names (-n)", side.name)
    else:
        renameSide(side, pool, withJavadoc = not options.noComments)
        # After the CSV names: getCurrentItem() can then name a local currentItem.
        step("Renaming local variables", side.name)
        try:
            done(renamelocals.renameLocals(side, classpath(side)), side.name)
        except ToolFailed:
            fail("The sources do not compile, so local variables cannot be renamed",
                 side.name, hint = "Fix the errors below in src, then run updatemd5")
            raise

    if options.noRecompile:
        skip("Not compiling (-r); run updatemd5 before reobfuscate", side.name)
        return
    try:
        updateMD5Side(side)
    except ToolFailed:
        fail("The first compile failed", side.name,
             hint = "Fix the errors below in src, then run updatemd5")
        raise
