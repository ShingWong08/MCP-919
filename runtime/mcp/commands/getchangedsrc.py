"""The getchangedsrc command: the sources of the changed classes, copied into modsrc."""

import argparse
import logging
import shutil

from mcp import md5s
from mcp.sides import Side, forEachSide, selectedSides

log = logging.getLogger(__name__)


def getChangedSources(options: argparse.Namespace) -> None:
    """
    Command: copy the sources of changed classes into modsrc.

    Parameters:
        Mandatory:
            - options (argparse.Namespace): Parsed options.
    """

    forEachSide(selectedSides(options), getChangedSourcesSide)


def getChangedSourcesSide(side: Side) -> None:
    """
    Copy one side's changed sources into modsrc.

    Parameters:
        Mandatory:
            - side (Side): A recompiled side.
    """

    if not side.md5File.is_file():
        log.warning("!! Can not find %s md5s !!", side.name)
        return
    if not side.hasSources():
        log.warning("!! Can not find %s sources !!", side.name)
        return

    log.info("> Getting changed %s source", side.name)
    md5s.writeMD5s(side.binDir, side.reobfMD5File)
    for eachClass in md5s.findChangedClasses(side):
        source = side.srcDir / f"{eachClass}.java"
        if not source.is_file():
            continue
        target = side.modSrcDir / f"{eachClass}.java"
        target.parent.mkdir(parents = True, exist_ok = True)
        shutil.copyfile(source, target)
        log.info("> Outputted %s to %s", eachClass.ljust(35), side.modSrcDir)
