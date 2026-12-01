"""
The tidying MCP 9.19 did before astyle: imports of the file's own package, blank lines at
block edges, GL comments, and constants the decompiler prints as bare numbers.
"""

import re

from mcp.text.whitespace import BLANK_LINES, TRAILING_SPACES

PACKAGE = re.compile(r"^package (?P<package>[\w.]+);$", re.MULTILINE)
IMPORT = re.compile(
    r"^import (?:(?P<package>[\w.]*?)\.)?(?P<class>\w+);\n", re.MULTILINE
)
# Blank lines right after "{" and right before "}".
BLOCK_START = re.compile(r"(?<={)\s+(?=\n[ \t]*\S)")
BLOCK_END = re.compile(r"(?<=[;}])\s+(?=\n\s*})")
GL_COMMENT = re.compile(r"\s*/\*\s*GL_[^*]+\*/\s*")
MAX_DOUBLE = re.compile(r"1\.7976[0-9]*[Ee]\+308[Dd]")
UNICODE_CHAR = re.compile(r"'\\u([0-9a-fA-F]{4})'")
CHARACTER_VALUE_OF = re.compile(r"Character\.valueOf\(('.')\)")
# Decimal expansions of pi, and the expression they came from. Vineflower writes most of
# them as Math.PI itself but still prints a few (3 on 1.8.9) as decimals.
# One regex each: a literal prefix lets the engine jump straight to candidates, which one
# alternation of all of them cannot (measured 60 times slower).
PI_CONSTANTS = tuple(
    (re.compile(eachPattern), eachReplacement)
    for eachPattern, eachReplacement in (
        (r"3\.1415[0-9]*[Dd]", "Math.PI"),
        (r"3\.1415[0-9]*[Ff]", "(float)Math.PI"),
        (r"6\.2831[0-9]*[Dd]", "(Math.PI * 2D)"),
        (r"6\.2831[0-9]*[Ff]", "((float)Math.PI * 2F)"),
        (r"1\.5707[0-9]*[Dd]", "(Math.PI / 2D)"),
        (r"1\.5707[0-9]*[Ff]", "((float)Math.PI / 2F)"),
        (r"4\.7123[0-9]*[Dd]", "(Math.PI * 3D / 2D)"),
        (r"4\.7123[0-9]*[Ff]", "((float)Math.PI * 3F / 2F)"),
        (r"0\.7853[0-9]*[Dd]", "(Math.PI / 4D)"),
        (r"0\.7853[0-9]*[Ff]", "((float)Math.PI / 4F)"),
        (r"0\.6283[0-9]*[Dd]", "(Math.PI / 5D)"),
        (r"0\.6283[0-9]*[Ff]", "((float)Math.PI / 5F)"),
        (r"57\.295[0-9]*[Dd]", "(180D / Math.PI)"),
        (r"57\.295[0-9]*[Ff]", "(180F / (float)Math.PI)"),
        (r"0\.6981[0-9]*[Dd]", "(Math.PI * 2D / 9D)"),
        (r"0\.6981[0-9]*[Ff]", "((float)Math.PI * 2F / 9F)"),
        (r"0\.3141[0-9]*[Dd]", "(Math.PI / 10D)"),
        (r"0\.3141[0-9]*[Ff]", "((float)Math.PI / 10F)"),
        (r"1\.2566[0-9]*[Dd]", "(Math.PI * 2D / 5D)"),
        (r"1\.2566[0-9]*[Ff]", "((float)Math.PI * 2F / 5F)"),
        (r"0\.21991[0-9]*[Dd]", "(Math.PI * 7D / 100D)"),
        (r"0\.21991[0-9]*[Ff]", "((float)Math.PI * 7F / 100F)"),
        (r"5\.8119[0-9]*[Dd]", "(Math.PI * 185D / 100D)"),
        (r"5\.8119[0-9]*[Ff]", "((float)Math.PI * 185F / 100F)"),
    )
)


def cleanupSource(text: str) -> str:
    """
    Tidy a source file before astyle: drop imports of the file's own package, trim both
    ends, remove blank lines at block edges and GL comments, and turn unicode chars,
    Character.valueOf and decimal expansions of pi back into readable code.

    Parameters:
        Mandatory:
            - text (str): One source file.
    Returns:
        str: The tidied text.
    Example:
        "6.2831855F" -> "((float)Math.PI * 2F)"
    """

    if packageMatch := PACKAGE.search(text):
        package = packageMatch["package"]
        text = IMPORT.sub(
            lambda imported: "" if imported["package"] == package else imported[0], text
        )

    text = text.lstrip()
    if (stripped := text.rstrip()) != text:
        text = stripped + "\n"
    text = TRAILING_SPACES.sub("", text)
    text = BLANK_LINES.sub("\n", text)
    text = BLOCK_START.sub("", text)
    text = BLOCK_END.sub("", text)
    if "/*" in text:
        text = GL_COMMENT.sub("", text)
    text = MAX_DOUBLE.sub("Double.MAX_VALUE", text)
    text = UNICODE_CHAR.sub(unicodeToNumber, text)
    text = CHARACTER_VALUE_OF.sub(r"\1", text)
    for eachPattern, eachReplacement in PI_CONSTANTS:
        text = eachPattern.sub(eachReplacement, text)

    return text


def unicodeToNumber(match: re.Match[str]) -> str:
    """
    Turn a '\\uXXXX' char constant above 255 into its number. Smaller ones stay, because
    MinecraftServer calls replace('\\u00a7', '$') and a few places use '\\u0000'.

    Parameters:
        Mandatory:
            - match (re.Match[str]): A UNICODE_CHAR match.
    Returns:
        str: The number, or the constant unchanged.
    Example:
        "'\\u2603'" -> "9731"
    """

    value = int(match[1], 16)

    return str(value) if value > 255 else match[0]
