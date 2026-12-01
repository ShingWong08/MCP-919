"""The GL constants that client sources pass to LWJGL as bare numbers, named again."""

import re

from mcp.text.glconstants import CONSTANT_GROUPS, GL_PACKAGES

GL_CALL = re.compile(r"(" + "|".join(GL_PACKAGES) + r")\.(\w+)\(.+\)")
GL_NUMBER = re.compile(r"(?<![-.\w])\d+(?![.\w])")
# New GL imports go right after this one, which every file calling OpenGL has.
GL_IMPORT_ANCHOR = "import org.lwjgl.opengl.GL11;\n"


def annotateGlConstants(text: str) -> str:
    """
    Replace numbers in LWJGL calls with the GL constants they stand for, and import the GL
    classes used.

    Parameters:
        Mandatory:
            - text (str): One client source file.
    Returns:
        str: The annotated text; unchanged if the file does not import org.lwjgl.opengl.
    Example:
        "GL11.glBegin(7)" -> "GL11.glBegin(GL11.GL_QUADS)"
    """

    if "import org.lwjgl.opengl." not in text:
        return text

    text = GL_CALL.sub(expandGlCall, text)
    for eachPackage in GL_PACKAGES:
        importLine = f"import org.lwjgl.opengl.{eachPackage};\n"
        if f"{eachPackage}." in text and importLine not in text:
            text = text.replace(GL_IMPORT_ANCHOR, GL_IMPORT_ANCHOR + importLine)

    return text


def expandGlCall(match: re.Match[str]) -> str:
    """
    Replace the numbers inside one GL call with constant names, if that method takes any.

    Parameters:
        Mandatory:
            - match (re.Match[str]): A GL_CALL match: group 1 the class, group 2 the method.
    Returns:
        str: The call with constants filled in.
    """

    constants = GL_LOOKUP.get((match[1], match[2]))
    if constants is None:
        return match[0]

    return GL_NUMBER.sub(lambda number: constants.get(int(number[0]), number[0]), match[0])


def buildGlLookup() -> dict[tuple[str, str], dict[int, str]]:
    """
    Flatten CONSTANT_GROUPS into (class, method) -> {value: "Class.CONSTANT"}, keeping the
    first name each value gets in group and package order.

    Returns:
        dict[tuple[str, str], dict[int, str]]: e.g.
        ("GL11", "glBegin") -> {7: "GL11.GL_QUADS", ...}.
    """

    lookup = {}

    for eachMethods, eachConstants in CONSTANT_GROUPS:
        for eachPackage, eachMethodNames in eachMethods.items():
            for eachMethod in eachMethodNames:
                values = lookup.setdefault((eachPackage, eachMethod), {})
                for eachConstantPackage, eachNames in eachConstants.items():
                    for eachValue, eachName in eachNames.items():
                        values.setdefault(eachValue, f"{eachConstantPackage}.{eachName}")

    return lookup


GL_LOOKUP = buildGlLookup()
