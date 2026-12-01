"""
The recompile command, which compiles the sources into bin, and updatemd5, which also
counts every class as unchanged afterwards.
"""

import argparse
import logging
import time

from mcp import md5s
from mcp.console import confirm
from mcp.minecraft.libraries import classpath
from mcp.settings import TEMP_DIR
from mcp.sides import Side, forEachSide, selectedSides
from mcp.tools import javac, jdk

log = logging.getLogger(__name__)


def recompile(options: argparse.Namespace) -> None:
    """
    Command: compile the selected sides.

    Parameters:
        Mandatory:
            - options (argparse.Namespace): Parsed options.
    """

    jdk.findJdkBin()
    forEachSide(selectedSides(options), recompileSide)


def updateMD5s(options: argparse.Namespace) -> None:
    """
    Command: recompile and reset which classes count as changed, after asking.

    Parameters:
        Mandatory:
            - options (argparse.Namespace): Parsed options.
    """

    sides = selectedSides(options)
    if not options.force and any(eachSide.md5File.is_file() for eachSide in sides):
        confirm(
            "The updatemd5 script is unsupported and should only be run in special\n"
            "cases, such as if there were compile errors in the last decompile which\n"
            "have now been corrected. It will reset the changed status of all classes\n"
            "for reobfuscation, and only classes modified afterwards will end up in\n"
            "the reobf directory.\n"
            "Only use this script if you absolutely know what you are doing, or when a\n"
            "MCP team member asks you to do so.",
            "update all classes",
        )

    jdk.findJdkBin()
    forEachSide(sides, updateMD5Side)


def updateMD5Side(side: Side) -> None:
    """
    Recompile a side and record its class MD5s as the unchanged state.

    Parameters:
        Mandatory:
            - side (Side): A decompiled side.
    """

    if recompileSide(side):
        log.info("> [%s] Generating md5s", side.name)
        md5s.writeMD5s(side.binDir, side.md5File)


def recompileSide(side: Side) -> bool:
    """
    Compile a side's sources into its bin folder.

    Parameters:
        Mandatory:
            - side (Side): The side.
    Returns:
        bool: False when the side has no sources to compile.
    """

    if not side.hasSources():
        log.warning("!! Can not find %s sources, try decompiling !!", side.name)
        return False

    startTime = time.perf_counter()
    log.info("== Recompiling %s ==", side.name)
    TEMP_DIR.mkdir(exist_ok = True)
    javac.compileSources(side, classpath(side))
    log.info("- [%s] Done in %.2f seconds", side.name, time.perf_counter() - startTime)

    return True
