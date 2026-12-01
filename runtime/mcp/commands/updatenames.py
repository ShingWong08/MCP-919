"""The updatenames command: the CSV names and javadoc, applied to the sources again."""

import argparse
import logging
import time
from concurrent.futures import Executor
from functools import partial

from mcp.console import confirm
from mcp.sides import Side, forEachSide, selectedSides
from mcp.text import javadoc, names, passes

log = logging.getLogger(__name__)


def updateNames(options: argparse.Namespace) -> None:
    """
    Command: apply the CSV names and javadoc to the sources again, after asking.

    Parameters:
        Mandatory:
            - options (argparse.Namespace): Parsed options.
    """

    if not options.force:
        confirm(
            "The updatenames script is unsupported, not recommended, and can break your\n"
            "code in hard to detect ways.\n"
            "Only use this script if you absolutely know what you are doing, or when a\n"
            "MCP team member asks you to do so.",
            "update all classes",
        )

    sides = [eachSide for eachSide in selectedSides(options) if eachSide.isDecompiled()]
    if sides:
        with passes.makePool() as pool:
            forEachSide(sides, partial(renameSide, pool = pool, withJavadoc = True))


def renameSide(
    side: Side,
    pool: Executor,
    withJavadoc: bool,
) -> None:
    """
    Apply the CSV names, and optionally javadoc, to the sources and the reobf mapping files.

    Parameters:
        Mandatory:
            - side (Side): A decompiled side.
            - pool (Executor): Runs the text fixes.
            - withJavadoc (bool): Also add the CSV descriptions as javadoc.
    """

    startTime = time.perf_counter()
    log.info("== Updating %s ==", side.name)
    rename = partial(names.renameSymbols, csvSide = side.csvSide)
    if withJavadoc:
        log.info("> [%s] Adding javadoc and renaming sources", side.name)
        addJavadoc = partial(javadoc.addJavadoc, csvSide = side.csvSide)
        passes.fixSources(pool, side.srcDir, (addJavadoc, rename))
    else:
        log.info("> [%s] Renaming sources", side.name)
        passes.fixSources(pool, side.srcDir, (rename,))

    for eachFile in (side.classSrg, side.accessors):
        if eachFile.is_file():
            passes.fixFiles([str(eachFile)], (rename,))
        else:
            log.warning("!! %s not found: reobfuscate needs a fresh decompile !!", eachFile)
    log.info("- [%s] Done in %.2f seconds", side.name, time.perf_counter() - startTime)
