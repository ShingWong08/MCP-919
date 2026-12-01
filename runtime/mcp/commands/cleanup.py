"""The cleanup command: everything MCP made, deleted after asking."""

import argparse
import logging

from mcp.console import confirm
from mcp.files import removeTree
from mcp.settings import (
    BIN_DIR,
    JARS_DIR,
    LIB_DIR,
    LOGS_DIR,
    MODSRC_DIR,
    REOBF_DIR,
    ROOT,
    RUNTIME_DIR,
    SRC_DIR,
    TEMP_DIR,
)

log = logging.getLogger(__name__)

# What the game writes into jars while it runs; a plain cleanup keeps the Minecraft copy.
GAME_FOLDERS = ("stats", "texturepacks", "texturepacks-mp-cache")
WARNING = (
    "The cleanup script will delete all folders created by MCP, including the\n"
    "src folder which may contain changes you made to the code, along with any\n"
    "saved worlds from the client or server."
)
DISTCLEAN_WARNING = (
    "\nWith --distclean it also deletes all of jars (the Minecraft copy, the server\n"
    "jar and the worlds), lib, modsrc and Python's caches: only the files in git stay."
)


def cleanup(options: argparse.Namespace) -> None:
    """
    Command: delete what MCP made, after asking. A plain cleanup keeps the Minecraft copy in
    jars, so decompile runs again without -w. --distclean deletes everything that is not in
    git: all of jars, lib, modsrc and the __pycache__ folders, as on a fresh clone.

    Parameters:
        Mandatory:
            - options (argparse.Namespace): Parsed cleanup options.
    """

    if not options.force:
        confirm(WARNING + (DISTCLEAN_WARNING if options.distClean else ""), "clean up")

    folders = [TEMP_DIR, SRC_DIR, BIN_DIR, REOBF_DIR]
    if options.distClean:
        folders += [MODSRC_DIR, LIB_DIR, JARS_DIR, *RUNTIME_DIR.rglob("__pycache__")]
    else:
        folders += [JARS_DIR / eachName for eachName in GAME_FOLDERS]
    for eachFolder in folders:
        log.info("> Cleaning %s", eachFolder.relative_to(ROOT).as_posix())
        removeTree(eachFolder)
    if not options.distClean:
        for eachFile in [JARS_DIR / "server.log", *JARS_DIR.glob("*.txt")]:
            eachFile.unlink(missing_ok = True)

    log.info("> Cleaning logs")
    logging.shutdown()
    removeTree(LOGS_DIR)
