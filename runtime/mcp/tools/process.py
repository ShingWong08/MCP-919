"""Running external programs: no input, output captured and logged, failures raised."""

import logging
import subprocess
from pathlib import Path

from mcp.errors import McpError, ToolFailed
from mcp.settings import JVM_HEAP
from mcp.tools.jdk import findJdkBin

log = logging.getLogger(__name__)

# Vineflower on the client jar takes under a minute; an hour means it hung.
TIMEOUT_SECONDS = 3600


def runTool(
    tool: str,
    command: list[str | Path],

    logFile: Path | None = None,
    workingDir: Path | None = None,
    timeout: float = TIMEOUT_SECONDS,
) -> str:
    """
    Run a tool to the end with no input and return what it printed.

    Parameters:
        Mandatory:
            - tool (str): Name for messages, e.g. "vineflower".
            - command (list[str | Path]): The program and its arguments.
        Optional:
            - logFile (Path | None): Also save the output there.
            - workingDir (Path | None): Its folder; relative paths in command start there.
            - timeout (float): Seconds before the tool counts as hung.
        Default:
            - logFile: None
            - workingDir: None, the current folder
            - timeout: 3600
    Returns:
        str: stdout and stderr together.
    Raises:
        ToolFailed: The tool exited with an error.
        McpError: The program is missing or did not finish in time.
    """

    arguments = [str(eachPart) for eachPart in command]
    log.debug("run: %s", subprocess.list2cmdline(arguments))

    try:
        completed = subprocess.run(
            arguments,
            cwd = workingDir,
            stdin = subprocess.DEVNULL,
            stdout = subprocess.PIPE,
            stderr = subprocess.STDOUT,
            text = True,
            errors = "replace",
            timeout = timeout,
        )
    except FileNotFoundError as error:
        raise McpError(f"Could not start {tool}: {arguments[0]} was not found.") from error
    except subprocess.TimeoutExpired as error:
        raise McpError(f"{tool} timed out after {timeout:.0f} seconds.") from error

    if logFile is not None:
        logFile.write_text(completed.stdout, encoding = "utf-8")
    for eachLine in completed.stdout.splitlines():
        log.debug(eachLine)
    if completed.returncode:
        raise ToolFailed(tool, completed.returncode, completed.stdout)

    return completed.stdout


def runJar(
    tool: str,
    jar: Path,
    arguments: list[str | Path],

    jvmFlags: tuple[str, ...] = (),
) -> str:
    """
    Run an executable jar with the MCP heap settings.

    Parameters:
        Mandatory:
            - tool (str): Name for messages.
            - jar (Path): The jar, e.g. runtime/bin/vineflower.jar.
            - arguments (list[str | Path]): Its arguments.
        Optional:
            - jvmFlags (tuple[str, ...]): More options for the JVM itself.
        Default:
            - jvmFlags: ()
    Returns:
        str: What it printed.
    """

    command = [findJdkBin() / "java", *JVM_HEAP, *jvmFlags, "-jar", jar, *arguments]

    return runTool(tool, command)
