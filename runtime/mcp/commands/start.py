"""The startclient and startserver commands: the recompiled game, run from jars."""

import argparse
import logging
import subprocess

from mcp.console import heading, step
from mcp.errors import McpError
from mcp.minecraft.libraries import classpath
from mcp.settings import CLIENT_NATIVES_DIR, JARS_DIR, JVM_HEAP
from mcp.sides import CLIENT, SERVER
from mcp.tools.jdk import findJdkBin, joinClasspath

log = logging.getLogger(__name__)

# Without these, JDK 24+ warns about LWJGL's native libraries and netty's Unsafe use.
GAME_FLAGS = ("--enable-native-access=ALL-UNNAMED", "--sun-misc-unsafe-memory-access=allow")


def startClient(options: argparse.Namespace) -> None:
    """
    Command: run the recompiled client from jars, its game folder, until the game closes.

    Parameters:
        Mandatory:
            - options (argparse.Namespace): Parsed options (none are used).
    Raises:
        McpError: The client is not compiled, or exited with an error.
    """

    if not CLIENT.hasClasses():
        raise McpError("The client is not compiled yet. Run recompile first.")

    heading("Start client")
    gameClasspath = [CLIENT.binDir, CLIENT.srcDir, *classpath(CLIENT)]
    runGame("Minecraft", [*GAME_FLAGS, "-cp", joinClasspath(gameClasspath),
                          f"-Djava.library.path={CLIENT_NATIVES_DIR}",
                          f"-Dorg.lwjgl.librarypath={CLIENT_NATIVES_DIR}", "Start"])


def startServer(options: argparse.Namespace) -> None:
    """
    Command: run the recompiled server from jars. Its console reads commands such as "stop".

    Parameters:
        Mandatory:
            - options (argparse.Namespace): Parsed options (none are used).
    Raises:
        McpError: The server is not compiled, or exited with an error.
    """

    if not SERVER.hasClasses():
        raise McpError("The server is not compiled yet. Run recompile first.")

    heading("Start server")
    gameClasspath = [SERVER.binDir, *classpath(SERVER)]
    runGame("Minecraft server", [*GAME_FLAGS, "-cp", joinClasspath(gameClasspath),
                                 "net.minecraft.server.MinecraftServer"])


def runGame(
    name: str,
    arguments: list[str],
) -> None:
    """
    Run the game in jars with this console as its console. No timeout: a game lasts as long
    as the player wants.

    Parameters:
        Mandatory:
            - name (str): For messages, e.g. "Minecraft".
            - arguments (list[str]): Everything after java and the heap options.
    Raises:
        McpError: The game exited with an error.
    """

    command = [str(findJdkBin() / "java"), *JVM_HEAP, *arguments]
    step(f"Starting {name}; its output follows")
    log.debug("run: %s", subprocess.list2cmdline(command))
    exitCode = subprocess.run(command, cwd = JARS_DIR).returncode
    if exitCode:
        raise McpError(f"{name} exited with code {exitCode}")
