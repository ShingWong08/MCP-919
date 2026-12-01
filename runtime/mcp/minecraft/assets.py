"""The client's sounds and languages: the assets of its index, hard-linked if possible."""

import json
import logging
import os
import shutil
from pathlib import Path

from mcp.settings import JARS_DIR

log = logging.getLogger(__name__)


def copyAssets(
    source: Path,
    indexName: str,
) -> None:
    """
    Copy the assets of one asset index into jars/assets. Asset files are named by their
    hash and never change, so each is hard-linked when possible instead of copied, and
    files already there are skipped. A missing index only costs the game its sounds, so it
    is a warning.

    Parameters:
        Mandatory:
            - source (Path): The .minecraft folder.
            - indexName (str): The "assets" value of the version JSON, e.g. "1.8".
    """

    index = source / "assets" / "indexes" / f"{indexName}.json"
    if not index.is_file():
        log.warning("!! Asset index %s not found in %s: the client will run without sounds "
                    "and languages !!", indexName, source)
        return

    target = JARS_DIR / "assets"
    (target / "indexes").mkdir(parents = True, exist_ok = True)
    shutil.copy2(index, target / "indexes" / index.name)

    missing = 0
    for eachObject in json.loads(index.read_text(encoding = "utf-8"))["objects"].values():
        relative = Path("objects", eachObject["hash"][:2], eachObject["hash"])
        if (target / relative).is_file():
            continue
        if not (source / "assets" / relative).is_file():
            missing += 1
            continue
        (target / relative).parent.mkdir(parents = True, exist_ok = True)
        try:
            os.link(source / "assets" / relative, target / relative)
        except OSError:
            shutil.copy2(source / "assets" / relative, target / relative)
    if missing:
        log.warning("!! %d assets of index %s are missing in %s !!", missing, indexName,
                    source)
