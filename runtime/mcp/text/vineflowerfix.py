"""
Fixes for what Vineflower prints: abstract method parameters named var1, var2..., and stray
whitespace.
"""

import re

from mcp.text.whitespace import BLANK_LINES, TRAILING_WHITESPACE

# Vineflower names the parameters of abstract methods var1, var2...;
# [^ ,\n] keeps a match on one line.
VF_PARAMETER = re.compile(
    r"(?P<type>[^ ,\n]+(?:<.*>)?(?: \.\.\.)?) var(?P<id>\d+)(?P<end>,? )?"
)
# The lookahead lets only lines ending in ";" try the nested parameter loop, which
# backtracks exponentially on long calls such as "if (func_1_a(var1 < var2, ...)) {".
ABSTRACT_METHOD = re.compile(
    r"(?=[^\n]*;$) func_(?P<number>\d+)_[a-zA-Z_]+"
    r"\((?P<arguments>(?:" + VF_PARAMETER.pattern + r")+)\)"
    r"(?: throws (?:[\w$.]+,? ?)+)?;$",
    re.MULTILINE,
)


def fixVineflower(text: str) -> str:
    """
    Clean up Vineflower output: name the parameters of abstract methods after their srg
    number, strip trailing whitespace, squeeze blank lines into one.

    Parameters:
        Mandatory:
            - text (str): One decompiled file.
    Returns:
        str: The fixed text.
    Example:
        "   void func_1_a(int var1);" -> "   void func_1_a(int p_1_1_);"
    """

    text = ABSTRACT_METHOD.sub(nameAbstractParameters, text)
    text = TRAILING_WHITESPACE.sub("", text)

    return BLANK_LINES.sub("\n", text)


def nameAbstractParameters(match: re.Match[str]) -> str:
    """
    Rename the varN parameters of one abstract method to p_<method number>_<N>_.

    Parameters:
        Mandatory:
            - match (re.Match[str]): An ABSTRACT_METHOD match.
    Returns:
        str: The declaration with the new names.
    """

    number = match["number"]
    arguments = VF_PARAMETER.sub(
        lambda parameter: (f"{parameter['type']} p_{number}_{parameter['id']}_"
                           f"{parameter['end'] or ''}"),
        match["arguments"],
    )

    return match[0].replace(match["arguments"], arguments)
