"""
The recompile command, which compiles the sources into bin, and updatemd5, which also
counts every class as unchanged afterwards.
"""

import argparse
import time

from mcp import md5s
from mcp.console import confirm, done, heading, step, warn
from mcp.minecraft.libraries import classpath
from mcp.settings import TEMP_DIR
from mcp.sides import Side, forEachSide, joinNames, selectedSides
from mcp.tools import javac, jdk


def recompile(options: argparse.Namespace) -> None:
    """
    Command: compile the selected sides.

    Parameters:
        Mandatory:
            - options (argparse.Namespace): Parsed options.
    """

    jdk.findJdkBin()
    sides = selectedSides(options)
    heading(f"Recompile {joinNames(sides)}")
    forEachSide(sides, recompileSide)


def updateMD5s(options: argparse.Namespace) -> None:
    """
    Command: recompile and reset which classes count as changed, after asking.

    Parameters:
        Mandatory:
            - options (argparse.Namespace): Parsed options.
    """

    sides = selectedSides(options)
    heading(f"Reset changed classes {joinNames(sides)}")
    if not options.force and any(eachSide.md5File.is_file() for eachSide in sides):
        confirm(
            "This script is unsupported. Use it only in special cases, such as after "
            "fixing the compile errors of the last decompile. It resets which classes "
            "count as changed: after it, only classes you modify end up in reobf.",
            "reset the changed classes",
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
        step("Recording class checksums", side.name)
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
        warn("No sources found", side.name, hint = "Run decompile first")
        return False

    startTime = time.perf_counter()
    step("Compiling with javac", side.name)
    TEMP_DIR.mkdir(exist_ok = True)
    javac.compileSources(side, classpath(side))
    done(f"Compiled in {time.perf_counter() - startTime:.1f} s", side.name)

    return True
