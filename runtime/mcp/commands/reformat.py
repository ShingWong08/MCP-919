"""The reformat command: the cleanup fixes and astyle, run over the sources again."""

import argparse
import logging
import time
from concurrent.futures import Executor
from functools import partial

from mcp.sides import CLIENT, Side, forEachSide, selectedSides
from mcp.text import cleanup, opengl, passes
from mcp.tools import astyle

log = logging.getLogger(__name__)


def reformat(options: argparse.Namespace) -> None:
    """
    Command: run the cleanup fixes and astyle over the sources again.

    Parameters:
        Mandatory:
            - options (argparse.Namespace): Parsed options.
    """

    with passes.makePool() as pool:
        forEachSide(selectedSides(options), partial(reformatSide, pool = pool))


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
        return

    startTime = time.perf_counter()
    log.info("== Reformating %s ==", side.name)
    passes.fixSources(pool, side.srcDir, reformatFixes(side))
    astyle.formatSources(side)
    log.info("- [%s] Done in %.2f seconds", side.name, time.perf_counter() - startTime)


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
