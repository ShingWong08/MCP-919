"""Javadoc from the CSV descriptions, put above the methods and fields they describe."""

import re
import textwrap

from mcp.text.names import loadDocs

# Runs after astyle, which indents members by four spaces.
DECLARATION_START = r"(?P<indent> {4}|\t)(?:[\w$.[\]]+ )*"
FIELD_DECLARATION = re.compile(
    DECLARATION_START + r"(?P<name>field_[0-9]+_[a-zA-Z_]+) *(?:=|;)"
)
METHOD_DECLARATION = re.compile(DECLARATION_START + r"(?P<name>func_[0-9]+_[a-zA-Z_]+)\(")
# Short field docs stay on one line: /** text */
SHORT_DOC_LENGTH = 70
DOC_WIDTH = 120


def addJavadoc(
    text: str,
    csvSide: str,
) -> str:
    """
    Put the CSV descriptions of methods and fields above their declarations as javadoc.

    Parameters:
        Mandatory:
            - text (str): One source file, formatted by astyle.
            - csvSide (str): "0" for client, "1" for server.
    Returns:
        str: The text with javadoc added.
    """

    methodDocs, fieldDocs = loadDocs(csvSide)
    wrapper = textwrap.TextWrapper(width = DOC_WIDTH)
    output = []

    for eachLine in text.split("\n"):
        fieldMatch = FIELD_DECLARATION.match(eachLine) if "field_" in eachLine else None
        methodMatch = None
        if fieldMatch is None and "func_" in eachLine:
            methodMatch = METHOD_DECLARATION.match(eachLine)
        declaration = fieldMatch or methodMatch
        doc = None
        if declaration:
            doc = (fieldDocs if fieldMatch else methodDocs).get(declaration["name"])
        if doc is not None:
            indent = declaration["indent"]
            if output and output[-1].strip() not in ("", "{"):
                output.append("")
            if fieldMatch and len(doc) < SHORT_DOC_LENGTH and r"\n" not in doc:
                output.append(f"{indent}/** {doc} */")
            else:
                output.append(f"{indent}/**")
                wrapper.initial_indent = wrapper.subsequent_indent = f"{indent} * "
                for eachDocLine in doc.split(r"\n"):
                    wrapper.drop_whitespace = eachDocLine != " "
                    output.append(wrapper.fill(eachDocLine))
                output.append(f"{indent} */")
        output.append(eachLine)

    return "\n".join(output)
