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

# How the help shows the command line: mcp.ps1 is the way in; runtime\main.py works too.
PROG = r".\mcp.ps1"
DESCRIPTION = """\
{version}: turns Minecraft 1.8.9 into Java sources you
can change, compiles them, and writes the classes you changed back under
Minecraft's obfuscated names.

A command with --client and --server does both sides when neither is given.
Add -h after a command to see only that command's options."""
EXAMPLES = r"""
examples:
  .\mcp.ps1 decompile -w "C:\Games\.minecraft"  copy Minecraft, then decompile
  .\mcp.ps1 decompile --client                  only the client
  .\mcp.ps1 recompile                           compile after changing src
  .\mcp.ps1 startclient                         play the compiled client
  .\mcp.ps1 reobfuscate                         changed classes into reobf
  .\mcp.ps1 reobfuscate --srgnames              the same with srg names (Forge)
  .\mcp.ps1 cleanup -f -d                       back to a fresh clone, no asking"""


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
    parser = argparse.ArgumentParser(
        prog = PROG,
        description = DESCRIPTION.format(version = version),
        formatter_class = argparse.RawDescriptionHelpFormatter,
    )
    parser.add_argument("--version", action = "version", version = version)
    commands = parser.add_subparsers(title = "commands", metavar = "<command>",
                                     required = True)

    command = addCommand(
        commands, "decompile", decompile.decompile,
        "decompile, patch, rename and recompile Minecraft",
        "Turn the Minecraft jars into Java sources in src: SpecialSource, MCInjector,"
        " Vineflower, patches, cleanup, astyle, MCP names and javadoc, local variable"
        " names, then one compile"
        " that records which classes are unchanged. A side already decompiled is skipped;"
        " run cleanup first.",
    )
    command.add_argument(
        "-w", "--workDir", dest = "workDir", type = Path, metavar = "PATH",
        help = r"the .minecraft folder to copy Minecraft from (default"
               r" %%APPDATA%%\.minecraft); only files missing from jars are copied",
    )
    command.add_argument("--nocopy", dest = "noCopy", action = "store_true",
                         help = "do not copy Minecraft; use what jars already holds")
    addFlag(command, "-r", "--norecompile", "noRecompile",
            "do not compile at the end; run updatemd5 before reobfuscate or"
            " getchangedsrc")
    addFlag(command, "-d", "--nocomments", "noComments", "do not add javadoc")
    addFlag(command, "-a", "--noreformat", "noReformat",
            "do not clean up or run astyle (comments are still stripped)")
    addFlag(command, "-n", "--norenamer", "noRenamer",
            "keep srg names such as func_71410_x and Vineflower's i, d0, itemstack;"
            " no javadoc")
    addFlag(command, "-g", "--kill_generics", "killGenerics", "erase generic signatures")
    addFlag(command, "-l", "--kill_lvt", "killLvt",
            "erase local variable tables; only with -g, since generics need them")
    addFlag(command, "-o", "--onlypatch", "onlyPatch",
            "only decompile, patch and strip comments: the same as -d -a -n -r")

    addCommand(
        commands, "recompile", recompile.recompile, "compile the sources into bin",
        "Compile src into bin as Java 8 classes; old classes are deleted first."
        " javac's output goes to logs/<side>_compile.log.",
    )

    command = addCommand(
        commands, "reobfuscate", reobfuscate.reobfuscate,
        "write the changed classes, obfuscated, into reobf",
        "Write the classes changed since decompile (or the last updatemd5) into reobf,"
        " renamed back to Minecraft's obfuscated names. Reads bin: run recompile first.",
    )
    addFlag(command, "-a", "--all", "includeUnchanged", "write unchanged classes too")
    command.add_argument("--srgnames", dest = "srgNames", action = "store_true",
                         help = "rename to srg names instead of obfuscated ones, for Forge")

    addCommand(
        commands, "startclient", start.startClient, "run the recompiled client",
        "Run the compiled client from bin until the game closes. Its game folder is jars"
        " (worlds go to jars/saves); it does not log in.",
        withSides = False,
    )
    addCommand(
        commands, "startserver", start.startServer, "run the recompiled server",
        "Run the compiled server from bin in this window; type stop to end it. Its folder"
        " is jars.",
        withSides = False,
    )

    command = addCommand(
        commands, "cleanup", cleanup.cleanup, "delete everything MCP made, including src",
        "Delete temp, src, bin, reobf, logs and what the game wrote into jars, after"
        " asking for Yes. The Minecraft copy in jars stays, so decompile needs no -w.",
        withSides = False,
    )
    addFlag(command, "-f", "--force", "force", "do not ask first")
    addFlag(command, "-d", "--distclean", "distClean",
            "delete everything not in git: also all of jars (Minecraft copy, server jar,"
            " worlds), lib, modsrc and __pycache__")

    addCommand(
        commands, "getchangedsrc", getchangedsrc.getChangedSources,
        "copy the changed sources into modsrc",
        "Copy the sources of the classes changed since decompile into modsrc. Reads bin:"
        " run recompile first.",
    )
    addCommand(
        commands, "reformat", reformat.reformat, "clean up and reformat the sources again",
        "Run the cleanup fixes (imports, blank lines, GL constants) and astyle over src"
        " again.",
    )
    command = addCommand(
        commands, "updatemd5", recompile.updateMD5s,
        "recompile, then count every class as unchanged",
        "Recompile, then record every class as unchanged: reobfuscate and getchangedsrc"
        " only see changes made after this. Asks for Yes when such a record exists.",
    )
    addFlag(command, "-f", "--force", "force", "do not ask first")
    command = addCommand(
        commands, "updatenames", updatenames.updateNames,
        "apply the CSV names and javadoc again",
        "Apply conf/methods.csv, fields.csv and params.csv to src again (names and"
        " javadoc), and to the mappings reobfuscate uses. Asks for Yes first.",
    )
    addFlag(command, "-f", "--force", "force", "do not ask first")

    commandHelp = [eachCommand.format_help() for eachCommand in commands.choices.values()]
    parser.epilog = "\n".join(["command options:", "", *commandHelp]) + EXAMPLES

    return parser.parse_args()


def addCommand(
    commands: argparse._SubParsersAction,
    name: str,
    run: Callable[[argparse.Namespace], None],
    summary: str,
    description: str,

    withSides: bool = True,
) -> argparse.ArgumentParser:
    """
    Add one command, with --client and --server unless it has no sides. Its -h works but
    is left out of the option lists, where it would only repeat on every command.

    Parameters:
        Mandatory:
            - commands (argparse._SubParsersAction): From add_subparsers.
            - name (str): The command, e.g. "decompile".
            - run (Callable[[argparse.Namespace], None]): Runs it.
            - summary (str): One line for the command list.
            - description (str): What it does, for its own help.
        Optional:
            - withSides (bool): Add --client and --server.
        Default:
            - withSides: True
    Returns:
        argparse.ArgumentParser: The command's parser, for its own options.
    """

    command = commands.add_parser(name, help = summary, description = description,
                                  add_help = False)
    command.add_argument("-h", "--help", action = "help", help = argparse.SUPPRESS)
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
