"""The getchangedsrc command: the sources of the changed classes, copied into modsrc."""

import argparse
import shutil

from mcp import md5s
from mcp.console import done, heading, step, warn
from mcp.sides import Side, forEachSide, joinNames, selectedSides


def getChangedSources(options: argparse.Namespace) -> None:
    """
    Command: copy the sources of changed classes into modsrc.

    Parameters:
        Mandatory:
            - options (argparse.Namespace): Parsed options.
    """

    sides = selectedSides(options)
    heading(f"Get changed sources {joinNames(sides)}")
    forEachSide(sides, getChangedSourcesSide)


def getChangedSourcesSide(side: Side) -> None:
    """
    Copy one side's changed sources into modsrc.

    Parameters:
        Mandatory:
            - side (Side): A recompiled side.
    """

    if not side.md5File.is_file():
        warn("Skipped: no class checksums", side.name, hint = "Run decompile first")
        return
    if not side.hasSources():
        warn("Skipped: no sources", side.name, hint = "Run decompile first")
        return

    step("Looking for changed classes", side.name)
    md5s.writeMD5s(side.binDir, side.reobfMD5File)
    copiedCount = 0
    for eachClass in md5s.findChangedClasses(side):
        source = side.srcDir / f"{eachClass}.java"
        if not source.is_file():
            continue
        target = side.modSrcDir / f"{eachClass}.java"
        target.parent.mkdir(parents = True, exist_ok = True)
        shutil.copyfile(source, target)
        copiedCount += 1
    done(f"Copied {copiedCount} sources to {side.modSrcDir}", side.name)
