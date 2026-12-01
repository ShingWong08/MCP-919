"""The mapping CSVs: readable names for srg names (func_, field_, p_), and their docs."""

import csv
import functools
import re
from pathlib import Path

from mcp.settings import CONF_DIR

METHODS_CSV = CONF_DIR / "methods.csv"
FIELDS_CSV = CONF_DIR / "fields.csv"
PARAMS_CSV = CONF_DIR / "params.csv"
SRG_NAME = re.compile(r"func_[0-9]+_[a-zA-Z_]+|field_[0-9]+_[a-zA-Z_]+|p_\w+_\d+_")


def renameSymbols(
    text: str,
    csvSide: str,
) -> str:
    """
    Replace srg names with the names from the CSVs.

    Parameters:
        Mandatory:
            - text (str): One source file, srg file or MCInjector log.
            - csvSide (str): "0" for client, "1" for server.
    Returns:
        str: The renamed text; names missing from the CSVs stay.
    Example:
        "func_100011_g" -> "getIsPotionDurationMax"
    """

    names = loadNames(csvSide)

    return SRG_NAME.sub(lambda symbol: names.get(symbol[0], symbol[0]), text)


@functools.cache
def loadNames(csvSide: str) -> dict[str, str]:
    """
    Read srg -> readable names for one side from the three CSVs, once per worker.

    Parameters:
        Mandatory:
            - csvSide (str): "0" for client, "1" for server; rows marked "2" count for both.
    Returns:
        dict[str, str]: e.g. {"func_100011_g": "getIsPotionDurationMax",
        "p_100012_1_": "maxDuration"}.
    """

    names = {}

    for eachPath in (METHODS_CSV, FIELDS_CSV):
        for eachRow in readCsv(eachPath):
            if eachRow["side"] in (csvSide, "2") and eachRow["name"] != eachRow["searge"]:
                names[eachRow["searge"]] = eachRow["name"]
    for eachRow in readCsv(PARAMS_CSV):
        if eachRow["side"] in (csvSide, "2"):
            names[eachRow["param"]] = eachRow["name"]

    return names


@functools.cache
def loadDocs(csvSide: str) -> tuple[dict[str, str], dict[str, str]]:
    """
    Read the method and field descriptions for one side, once per worker. "*/" is broken
    up so a description cannot end its javadoc early.

    Parameters:
        Mandatory:
            - csvSide (str): "0" for client, "1" for server; rows marked "2" count for both.
    Returns:
        tuple[dict[str, str], dict[str, str]]: Method docs and field docs,
        srg name -> description.
    """

    return tuple(
        {
            eachRow["searge"]: eachRow["desc"].replace("*/", "* /")
            for eachRow in readCsv(eachPath)
            if eachRow["side"] in (csvSide, "2") and eachRow["desc"]
        }
        for eachPath in (METHODS_CSV, FIELDS_CSV)
    )


def readCsv(path: Path) -> list[dict[str, str]]:
    """
    Read a mapping CSV into rows.

    Parameters:
        Mandatory:
            - path (Path): e.g. conf/methods.csv.
    Returns:
        list[dict[str, str]]: One dict per row, keyed by the header.
    """

    with path.open(newline = "", encoding = "utf-8") as file:
        return list(csv.DictReader(file))
