"""
The command line: one subcommand per MCP 9.19 script, with its options under their old
names, and failures turned into a message and exit code 1.
"""

import argparse
import logging
import sys
from collections.abc import Callable
from pathlib import Path

from mcp.commands import (
    cleanup,
    decompile,
    getchangedsrc,
    recompile,
    reformat,
    reobfuscate,
    start,
    updatenames,
)
from mcp.console import logFailure, setupLogging
from mcp.errors import McpError
from mcp.settings import MCP_VERSION, MINECRAFT_VERSION

log = logging.getLogger(__name__)


def main() -> None:
    """
    Parse the command line, run the command, and turn failures into a message and exit 1.
    """

    options = parseArguments()
    setupLogging()
    log.info("== MCP %s (Minecraft %s) ==", MCP_VERSION, MINECRAFT_VERSION)

    try:
        options.run(options)
    except McpError as error:
        logFailure(error)
        sys.exit(1)
    except KeyboardInterrupt:
        log.error("!! Interrupted !!")
        sys.exit(130)
    except Exception:
        log.exception("FATAL ERROR")
        sys.exit(1)


def parseArguments() -> argparse.Namespace:
    """
    Define the commands and their options.

    Returns:
        argparse.Namespace: The options; options.run is the command's function.
    """

    version = f"MCP {MCP_VERSION} (Minecraft {MINECRAFT_VERSION})"
    parser = argparse.ArgumentParser(prog = "mcp", description = version)
    parser.add_argument("--version", action = "version", version = version)
    commands = parser.add_subparsers(required = True, metavar = "command")

    command = addCommand(commands, "decompile", decompile.decompile,
                         "decompile, patch, rename and recompile Minecraft")
    addFlag(command, "-r", "--norecompile", "noRecompile", "do not recompile afterwards")
    addFlag(command, "-d", "--nocomments", "noComments", "do not add javadoc")
    addFlag(command, "-a", "--noreformat", "noReformat", "do not clean up or reformat")
    addFlag(command, "-n", "--norenamer", "noRenamer", "keep srg names, no javadoc")
    addFlag(command, "-l", "--kill_lvt", "killLvt",
            "erase local variable tables (only with -g: generics need them)")
    addFlag(command, "-g", "--kill_generics", "killGenerics", "erase generics")
    addFlag(command, "-o", "--onlypatch", "onlyPatch", "only patch and strip comments")
    command.add_argument(
        "-w", "--workDir", dest = "workDir", type = Path,
        help = r"the .minecraft to copy from (default %%APPDATA%%\.minecraft)",
    )
    command.add_argument("--nocopy", dest = "noCopy", action = "store_true",
                         help = "do not copy Minecraft from the launcher install")

    addCommand(commands, "recompile", recompile.recompile, "compile the sources into bin")

    command = addCommand(commands, "reobfuscate", reobfuscate.reobfuscate,
                         "write the changed classes, obfuscated, into reobf")
    addFlag(command, "-a", "--all", "includeUnchanged", "write unchanged classes too")
    command.add_argument("--srgnames", dest = "srgNames", action = "store_true",
                         help = "obfuscate to srg names, for Forge")

    addCommand(commands, "startclient", start.startClient, "run the recompiled client",
               withSides = False)
    addCommand(commands, "startserver", start.startServer, "run the recompiled server",
               withSides = False)

    command = addCommand(commands, "cleanup", cleanup.cleanup,
                         "delete everything MCP made, including src", withSides = False)
    addFlag(command, "-f", "--force", "force", "do not ask first")
    addFlag(command, "-d", "--distclean", "distClean",
            "delete everything not in git: also all of jars, lib, modsrc and caches")

    addCommand(commands, "getchangedsrc", getchangedsrc.getChangedSources,
               "copy the changed sources into modsrc")
    addCommand(commands, "reformat", reformat.reformat,
               "clean up and reformat the sources again")
    command = addCommand(commands, "updatemd5", recompile.updateMD5s,
                         "recompile, then count every class as unchanged")
    addFlag(command, "-f", "--force", "force", "do not ask first")
    command = addCommand(commands, "updatenames", updatenames.updateNames,
                         "apply the CSV names and javadoc again")
    addFlag(command, "-f", "--force", "force", "do not ask first")

    return parser.parse_args()


def addCommand(
    commands: argparse._SubParsersAction,
    name: str,
    run: Callable[[argparse.Namespace], None],
    summary: str,

    withSides: bool = True,
) -> argparse.ArgumentParser:
    """
    Add one command, with --client and --server unless it has no sides.

    Parameters:
        Mandatory:
            - commands (argparse._SubParsersAction): From add_subparsers.
            - name (str): The command, e.g. "decompile".
            - run (Callable[[argparse.Namespace], None]): Runs it.
            - summary (str): One line for --help.
        Optional:
            - withSides (bool): Add --client and --server.
        Default:
            - withSides: True
    Returns:
        argparse.ArgumentParser: The command's parser, for its own options.
    """

    command = commands.add_parser(name, help = summary, description = summary)
    command.set_defaults(run = run)
    if withSides:
        addFlag(command, "--client", "--client", "client", "only the client")
        addFlag(command, "--server", "--server", "server", "only the server")

    return command


def addFlag(
    command: argparse.ArgumentParser,
    shortName: str,
    longName: str,
    attribute: str,
    summary: str,
) -> None:
    """
    Add an on/off option that is off unless given.

    Parameters:
        Mandatory:
            - command (argparse.ArgumentParser): The command's parser.
            - shortName (str): e.g. "-r"; repeats longName if there is no short form.
            - longName (str): e.g. "--norecompile", the MCP 9.19 spelling.
            - attribute (str): Where the value lands in the options, e.g. "noRecompile".
            - summary (str): One line for --help.
    """

    names = dict.fromkeys((shortName, longName))
    command.add_argument(*names, dest = attribute, action = "store_true", help = summary)
