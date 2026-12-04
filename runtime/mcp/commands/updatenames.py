"""The updatenames command: the CSV names and javadoc, applied to the sources again."""

import argparse
import time
from concurrent.futures import Executor
from functools import partial

from mcp.console import confirm, done, heading, step, warn
from mcp.sides import Side, forEachSide, joinNames, selectedSides
from mcp.text import javadoc, names, passes


def updateNames(options: argparse.Namespace) -> None:
    """
    Command: apply the CSV names and javadoc to the sources again, after asking.

    Parameters:
        Mandatory:
            - options (argparse.Namespace): Parsed options.
    """

    heading(f"Update names {joinNames(selectedSides(options))}")
    if not options.force:
        confirm(
            "This script is unsupported and can break your code in ways that are hard "
            "to spot. Use it only if you know exactly what you are doing.",
            "reapply all names",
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
    rename = partial(names.renameSymbols, csvSide = side.csvSide)
    if withJavadoc:
        step("Renaming sources and adding javadoc", side.name)
        addJavadoc = partial(javadoc.addJavadoc, csvSide = side.csvSide)
        passes.fixSources(pool, side.srcDir, (addJavadoc, rename))
    else:
        step("Renaming sources", side.name)
        passes.fixSources(pool, side.srcDir, (rename,))

    for eachFile in (side.classSrg, side.accessors):
        if eachFile.is_file():
            passes.fixFiles([str(eachFile)], (rename,))
        else:
            warn(f"{eachFile} not found", side.name,
                 hint = "reobfuscate needs a fresh decompile")
    done(f"Names applied in {time.perf_counter() - startTime:.1f} s", side.name)
