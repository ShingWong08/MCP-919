"""Removing comments from sources, never inside string or char literals."""

import re

from mcp.text.whitespace import BLANK_LINES, TRAILING_SPACES

# Group 1 keeps string and char literals; comments match without it and become "".
COMMENT_OR_LITERAL = re.compile(
    r"//.*?$|/\*.*?\*/|('(?:\\.|[^\\'])*'|\"(?:\\.|[^\\\"])*\")",
    re.MULTILINE | re.DOTALL,
)


def stripComments(text: str) -> str:
    """
    Remove // and /* */ comments, the spaces they leave at line ends, and runs of blank
    lines.

    Parameters:
        Mandatory:
            - text (str): One source file.
    Returns:
        str: The text without comments.
    """

    text = COMMENT_OR_LITERAL.sub(r"\1", text)
    text = TRAILING_SPACES.sub("", text)

    return BLANK_LINES.sub("\n", text)
