"""The cleanup command: everything MCP made, deleted after asking."""

import argparse
import logging

from mcp.console import confirm
from mcp.files import removeTree
from mcp.settings import BIN_DIR, JARS_DIR, LIB_DIR, LOGS_DIR, REOBF_DIR, SRC_DIR, TEMP_DIR

log = logging.getLogger(__name__)


def cleanup(options: argparse.Namespace) -> None:
    """
    Command: delete what MCP made, after asking. --distclean also deletes lib, the worlds
    and the Minecraft copy in jars.

    Parameters:
        Mandatory:
            - options (argparse.Namespace): Parsed cleanup options.
    """

    if not options.force:
        confirm(
            "The cleanup script will delete all folders created by MCP, including the\n"
            "src folder which may contain changes you made to the code, along with any\n"
            "saved worlds from the client or server.",
            "clean up",
        )

    folders = [TEMP_DIR, SRC_DIR, BIN_DIR, REOBF_DIR]
    jarsFolders = ["stats", "texturepacks", "texturepacks-mp-cache"]
    if options.distClean:
        folders.append(LIB_DIR)
        jarsFolders += ["saves", "mcpworld", "versions", "assets", "libraries"]
    for eachFolder in folders + [JARS_DIR / eachName for eachName in jarsFolders]:
        log.info("> Cleaning %s", eachFolder.name)
        removeTree(eachFolder)
    for eachFile in [JARS_DIR / "server.log", *JARS_DIR.glob("*.txt")]:
        eachFile.unlink(missing_ok = True)

    log.info("> Cleaning logs")
    logging.shutdown()
    removeTree(LOGS_DIR)
