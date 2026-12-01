"""What MCP shows: log lines on the console and in logs/, failures, and "Yes" prompts."""

import logging

from mcp.errors import McpError, ToolFailed
from mcp.settings import LOGS_DIR

# Every MCP module logs to a child of this logger, named after the module.
log = logging.getLogger("mcp")


def setupLogging() -> None:
    """
    Log INFO to the console, everything to logs/mcp.log and warnings to logs/mcperr.log.
    """

    LOGS_DIR.mkdir(exist_ok = True)
    fileFormat = logging.Formatter("%(asctime)s - %(message)s", datefmt = "%H:%M:%S")

    console = logging.StreamHandler()
    console.setLevel(logging.INFO)
    console.setFormatter(logging.Formatter("%(message)s"))
    everything = logging.FileHandler(LOGS_DIR / "mcp.log", encoding = "utf-8")
    everything.setFormatter(fileFormat)
    warnings = logging.FileHandler(LOGS_DIR / "mcperr.log", encoding = "utf-8")
    warnings.setLevel(logging.WARNING)
    warnings.setFormatter(fileFormat)

    log.setLevel(logging.DEBUG)
    for eachHandler in (console, everything, warnings):
        log.addHandler(eachHandler)


def logFailure(error: McpError) -> None:
    """
    Log a failure: what the tool printed, if a tool failed, then the message.

    Parameters:
        Mandatory:
            - error (McpError): The failure.
    """

    if isinstance(error, ToolFailed):
        for eachLine in error.output.splitlines():
            if eachLine.strip():
                log.error(eachLine)
    log.error("!! %s !!", error)


def confirm(
    warning: str,
    action: str,
) -> None:
    """
    Print a warning and stop unless the user types "Yes".

    Parameters:
        Mandatory:
            - warning (str): What will happen.
            - action (str): Completes "If you really want to ..., enter "Yes"".
    Raises:
        McpError: The user did not type "Yes".
    """

    print("WARNING:")
    print(warning)
    if input(f'If you really want to {action}, enter "Yes" ').strip().lower() != "yes":
        raise McpError('You have not entered "Yes", aborting')
