"""The reformat command: the cleanup fixes and astyle, run over the sources again."""

import argparse
import time
from concurrent.futures import Executor
from functools import partial

from mcp.console import done, heading, step, warn
from mcp.sides import CLIENT, Side, forEachSide, joinNames, selectedSides
from mcp.text import cleanup, opengl, passes
from mcp.tools import astyle


def reformat(options: argparse.Namespace) -> None:
    """
    Command: run the cleanup fixes and astyle over the sources again.

    Parameters:
        Mandatory:
            - options (argparse.Namespace): Parsed options.
    """

    sides = selectedSides(options)
    heading(f"Reformat {joinNames(sides)}")
    with passes.makePool() as pool:
        forEachSide(sides, partial(reformatSide, pool = pool))


def reformatSide(
    side: Side,
    pool: Executor,
) -> None:
    """
    Clean up and reformat one side's sources.

    Parameters:
        Mandatory:
            - side (Side): The side; skipped if not decompiled.
            - pool (Executor): Runs the text fixes.
    """

    if not side.isDecompiled():
        warn("Skipped: not decompiled", side.name, hint = "Run decompile first")
        return

    startTime = time.perf_counter()
    step("Tidying the code and formatting with astyle", side.name)
    passes.fixSources(pool, side.srcDir, reformatFixes(side))
    astyle.formatSources(side)
    done(f"Reformatted in {time.perf_counter() - startTime:.1f} s", side.name)


def reformatFixes(side: Side) -> tuple[passes.Fix, ...]:
    """
    The cleanup fixes for a side; only the client calls OpenGL.

    Parameters:
        Mandatory:
            - side (Side): The side.
    Returns:
        tuple[passes.Fix, ...]: Fixes to run before astyle.
    """

    if side is CLIENT:
        return (cleanup.cleanupSource, opengl.annotateGlConstants)

    return (cleanup.cleanupSource,)
