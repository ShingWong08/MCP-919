"""
What MCP shows: styled lines on the console, plain ones in logs/, failures, and "Yes"
prompts. Modules say what happened with title, heading, step, done, skip, warn, fail and
detail; only this file knows how that looks.
"""

import logging
import os
import shutil
import sys
import textwrap

from mcp.errors import McpError, ToolFailed
from mcp.settings import LOGS_DIR

# Every MCP module logs to a child of this logger, named after the module.
log = logging.getLogger("mcp")

# The widest a heading rule gets; on a wider window the lines stay easy to scan.
MAX_WIDTH = 78
# Columns of the icon and the gap around it, so wrapped text lines up under the first line.
TEXT_INDENT = 5
# Enough for "client" and "server", so the text after a side tag lines up.
SIDE_WIDTH = 6
# Bit of the Windows console mode that makes it understand ANSI escape sequences.
WINDOWS_VT_FLAG = 0x0004
WINDOWS_STD_HANDLES = (-11, -12)

# ANSI SGR codes, from the 256 color palette so they look the same in every modern console.
RESET = "\x1b[0m"
BOLD = "1"
DIM = "2"
GREEN = "38;5;78"
CYAN = "38;5;80"
YELLOW = "38;5;221"
RED = "38;5;203"
GREY = "38;5;245"
SIDE_STYLES = {"client": "38;5;75", "server": "38;5;141"}

# kind: (icon, plain-text icon, icon style, text style). A plain-text icon is for consoles
# that cannot show the icon, such as output redirected into a cp1252 file.
LINE_KINDS = {
    "step": ("›", ">", CYAN, ""),
    "done": ("✓", "+", GREEN, ""),
    "skip": ("·", "-", GREY, GREY),
    "warn": ("!", "!", YELLOW, YELLOW),
    "fail": ("✗", "x", RED, RED),
}


class ConsoleFormatter(logging.Formatter):
    """
    Turns a log record into a styled console line. Before detect runs it writes plain text.

    Attributes:
        - isColored (bool): Use ANSI colors.
        - isUnicode (bool): Use icons outside ASCII.
    """

    def __init__(self) -> None:
        """
        Start with no colors and ASCII icons: the safe choice until detect has looked at the
        console.
        """

        super().__init__()
        self.isColored = False
        self.isUnicode = False

    def detect(
        self,
        stream,
    ) -> None:
        """
        Decide colors and icons from the stream. Colors need a console that is not
        redirected, NO_COLOR unset (https://no-color.org) and, on Windows, a console that
        accepts escape sequences.

        Parameters:
            Mandatory:
                - stream (TextIO): Where the lines go, e.g. sys.stderr.
        """

        self.isUnicode = (stream.encoding or "").lower().startswith("utf")
        self.isColored = (stream.isatty() and "NO_COLOR" not in os.environ
                          and enableAnsiEscapes())

    def paint(
        self,
        text: str,
        *styles: str,
    ) -> str:
        """
        Wrap text in ANSI styles; plain text when colors are off.

        Parameters:
            Mandatory:
                - text (str): What to style.
                - styles (str): SGR codes such as BOLD or GREEN; empty ones are ignored.
        Returns:
            str: The styled text.
        """

        codes = [eachStyle for eachStyle in styles if eachStyle]
        if not self.isColored or not codes:
            return text

        return f"\x1b[{';'.join(codes)}m{text}{RESET}"

    def render(
        self,
        kind: str,
        text: str,

        side: str | None = None,
    ) -> str:
        """
        Lay out one line of the given kind.

        Parameters:
            Mandatory:
                - kind (str): title, heading, hint, detail, ask, or a key of LINE_KINDS.
                - text (str): The message.
            Optional:
                - side (str | None): "client" or "server": shown as a colored tag.
        Default:
            - side: None
        Returns:
            str: The line, without a newline at the end; headings and titles start with a
            blank line.
        """

        match kind:
            case "title":
                return "\n" + self.paint(f"  {text}", BOLD, GREEN)
            case "heading":
                rule = "━" if self.isUnicode else "="
                tail = max(windowWidth() - len(text) - 4, 3)
                return ("\n" + self.paint(rule * 2, GREY) + " " + self.paint(text, BOLD)
                        + " " + self.paint(rule * tail, GREY))
            case "hint":
                arrow = "↳" if self.isUnicode else "->"
                lines = wrapText(text, windowWidth() - TEXT_INDENT - 2)
                indent = "\n" + " " * (TEXT_INDENT + 2)
                return " " * TEXT_INDENT + self.paint(f"{arrow} {indent.join(lines)}", DIM)
            case "detail":
                bar = "│" if self.isUnicode else "|"
                return " " * TEXT_INDENT + self.paint(bar, GREY) + " " + text
            case "ask":
                return f"  {self.paint('?', BOLD, YELLOW)}  {self.paint(text, BOLD)} "

        icon, plainIcon, iconStyle, textStyle = LINE_KINDS[kind]
        tag = ""
        if side:
            tag = self.paint(side.ljust(SIDE_WIDTH), SIDE_STYLES.get(side, GREY)) + "  "
        indent = TEXT_INDENT + (SIDE_WIDTH + 2 if side else 0)
        lines = wrapText(text, windowWidth() - indent)
        first = (f"  {self.paint(icon if self.isUnicode else plainIcon, BOLD, iconStyle)}  "
                 f"{tag}{self.paint(lines[0], textStyle)}")
        rest = [" " * indent + self.paint(eachLine, textStyle) for eachLine in lines[1:]]

        return "\n".join([first, *rest])

    def format(
        self,
        record: logging.LogRecord,
    ) -> str:
        """
        Format a record: with its kind if a helper of this file made it, else as plain text.

        Parameters:
            Mandatory:
                - record (logging.LogRecord): The record.
        Returns:
            str: The console line, with the traceback below it when there is one.
        """

        text = record.getMessage()
        kind = getattr(record, "kind", None)
        line = self.render(kind, text, getattr(record, "side", None)) if kind else text
        if record.exc_info:
            line += "\n" + self.paint(self.formatException(record.exc_info), DIM)

        return line


class FileFormatter(logging.Formatter):
    """Turns a log record into a plain line for logs/: time, level, [side], message."""

    def __init__(self) -> None:
        """Set the time format of the lines."""

        super().__init__(datefmt = "%H:%M:%S")

    def format(
        self,
        record: logging.LogRecord,
    ) -> str:
        """
        Format a record without styles, so the log files stay easy to search.

        Parameters:
            Mandatory:
                - record (logging.LogRecord): The record.
        Returns:
            str: e.g. "17:30:05  WARNING  [client] The jar is not the official one".
        """

        message = record.getMessage()
        side = getattr(record, "side", None)
        if side:
            message = f"[{side}] {message}"
        line = f"{self.formatTime(record, self.datefmt)}  {record.levelname:<7}  {message}"
        if record.exc_info:
            line += "\n" + self.formatException(record.exc_info)

        return line


# The formatter of the console, shared so that confirm lays out its prompt the same way.
console = ConsoleFormatter()


def windowWidth() -> int:
    """
    How wide MCP lays out lines: the console window, but never wider than MAX_WIDTH.

    Returns:
        int: Columns, leaving the last one free so a full line does not wrap.
    """

    return min(shutil.get_terminal_size().columns - 1, MAX_WIDTH)


def wrapText(
    text: str,
    width: int,
) -> list[str]:
    """
    Break text into lines of at most width columns. A word longer than that, such as a
    path, stays whole: cut in the middle it could not be copied.

    Parameters:
        Mandatory:
            - text (str): The text.
            - width (int): Columns for the text; at least 20 are used.
    Returns:
        list[str]: At least one line, even for empty text.
    """

    lines = textwrap.wrap(text, max(width, 20), break_long_words = False,
                          break_on_hyphens = False)

    return lines or [""]


def enableAnsiEscapes() -> bool:
    """
    Make the Windows console understand ANSI escape sequences. Other systems always do.

    Returns:
        bool: False when the console does not accept them (an old Windows console).
    """

    if sys.platform != "win32":
        return True

    import ctypes
    from ctypes import wintypes

    kernel32 = ctypes.WinDLL("kernel32", use_last_error = True)
    kernel32.GetStdHandle.restype = wintypes.HANDLE
    kernel32.GetConsoleMode.argtypes = [wintypes.HANDLE, wintypes.LPDWORD]
    kernel32.SetConsoleMode.argtypes = [wintypes.HANDLE, wintypes.DWORD]

    isEnabled = False
    for eachHandleId in WINDOWS_STD_HANDLES:
        handle = kernel32.GetStdHandle(eachHandleId)
        mode = wintypes.DWORD()
        if kernel32.GetConsoleMode(handle, ctypes.byref(mode)):
            isEnabled = bool(kernel32.SetConsoleMode(handle, mode.value | WINDOWS_VT_FLAG))

    return isEnabled


def setupLogging() -> None:
    """
    Show INFO and above on the console, write everything to logs/mcp.log and warnings to
    logs/mcperr.log.
    """

    LOGS_DIR.mkdir(exist_ok = True)

    console.detect(sys.stderr)
    consoleHandler = logging.StreamHandler()
    consoleHandler.setLevel(logging.INFO)
    consoleHandler.setFormatter(console)
    everything = logging.FileHandler(LOGS_DIR / "mcp.log", encoding = "utf-8")
    everything.setFormatter(FileFormatter())
    warnings = logging.FileHandler(LOGS_DIR / "mcperr.log", encoding = "utf-8")
    warnings.setLevel(logging.WARNING)
    warnings.setFormatter(FileFormatter())

    log.setLevel(logging.DEBUG)
    for eachHandler in (consoleHandler, everything, warnings):
        log.addHandler(eachHandler)


def emit(
    level: int,
    kind: str,
    text: str,

    side: str | None = None,
    hasTraceback: bool = False,
) -> None:
    """
    Log one line, tagged with how the console should lay it out.

    Parameters:
        Mandatory:
            - level (int): A logging level.
            - kind (str): See ConsoleFormatter.render.
            - text (str): The message.
        Optional:
            - side (str | None): "client" or "server" for work that belongs to one side.
            - hasTraceback (bool): Add the exception being handled.
    Default:
            - side: None, hasTraceback: False
    """

    log.log(level, text, extra = {"kind": kind, "side": side}, exc_info = hasTraceback)


def title(text: str) -> None:
    """
    Show the first line of a run, e.g. "MCP 9.19 for Minecraft 1.8.9".

    Parameters:
        Mandatory:
            - text (str): The title.
    """

    emit(logging.INFO, "title", text)


def heading(text: str) -> None:
    """
    Start a section of the run, e.g. "Decompile client + server".

    Parameters:
        Mandatory:
            - text (str): The section.
    """

    emit(logging.INFO, "heading", text)


def step(
    text: str,

    side: str | None = None,
) -> None:
    """
    Say what is being done now, e.g. "Decompiling with Vineflower".

    Parameters:
        Mandatory:
            - text (str): The step, as an -ing phrase.
        Optional:
            - side (str | None): The side it belongs to.
    Default:
        - side: None
    """

    emit(logging.INFO, "step", text, side)


def done(
    text: str,

    side: str | None = None,
) -> None:
    """
    Say that something finished, e.g. "Decompiled in 41.3 s".

    Parameters:
        Mandatory:
            - text (str): What finished.
        Optional:
            - side (str | None): The side it belongs to.
    Default:
        - side: None
    """

    emit(logging.INFO, "done", text, side)


def skip(
    text: str,

    side: str | None = None,
) -> None:
    """
    Say that a step was left out on purpose, e.g. because of an option.

    Parameters:
        Mandatory:
            - text (str): What was left out and why.
        Optional:
            - side (str | None): The side it belongs to.
    Default:
        - side: None
    """

    emit(logging.INFO, "skip", text, side)


def warn(
    text: str,

    side: str | None = None,
    hint: str | None = None,
) -> None:
    """
    Say that something is wrong but the run goes on, with what to do about it.

    Parameters:
        Mandatory:
            - text (str): What is wrong.
        Optional:
            - side (str | None): The side it belongs to.
            - hint (str | None): What to do or what it means, on the line below.
    Default:
        - side: None, hint: None
    """

    emit(logging.WARNING, "warn", text, side)
    if hint:
        emit(logging.WARNING, "hint", hint, side)


def fail(
    text: str,

    side: str | None = None,
    hint: str | None = None,
    hasTraceback: bool = False,
) -> None:
    """
    Say that something failed, with what to do about it.

    Parameters:
        Mandatory:
            - text (str): What failed.
        Optional:
            - side (str | None): The side it belongs to.
            - hint (str | None): What to do next, on the line below.
            - hasTraceback (bool): Add the exception being handled.
    Default:
        - side: None, hint: None, hasTraceback: False
    """

    emit(logging.ERROR, "fail", text, side, hasTraceback)
    if hint:
        emit(logging.ERROR, "hint", hint, side)


def detail(
    text: str,

    level: int = logging.INFO,
) -> None:
    """
    Show a line that a tool printed, below the message it belongs to.

    Parameters:
        Mandatory:
            - text (str): The line.
        Optional:
            - level (int): A logging level.
    Default:
        - level: logging.INFO
    """

    emit(level, "detail", text)


def logFailure(error: McpError) -> None:
    """
    Show a failure: what the tool printed, if a tool failed, then the message.

    Parameters:
        Mandatory:
            - error (McpError): The failure.
    """

    if isinstance(error, ToolFailed):
        for eachLine in error.output.splitlines():
            if eachLine.strip():
                detail(eachLine, logging.ERROR)
    fail(str(error))


def confirm(
    warning: str,
    action: str,
) -> None:
    """
    Show a warning and stop unless the user types "Yes".

    Parameters:
        Mandatory:
            - warning (str): What will happen.
            - action (str): Completes "Type Yes to ...", e.g. "clean up".
    Raises:
        McpError: The user did not type "Yes".
    """

    warn(" ".join(warning.split()))

    if input(console.render("ask", f"Type Yes to {action}:")).strip().lower() != "yes":
        raise McpError("Cancelled. Nothing was changed.")
