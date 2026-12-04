"""The client's sounds and languages: named asset files, hard-linked when possible."""

import json
import os
import shutil
from pathlib import Path

from mcp.console import warn
from mcp.settings import JARS_DIR

# Realms is removed; top-level icons/ duplicates minecraft/icons/; .icns is macOS-only.
SKIPPED_PREFIXES = ("realms/", "icons/")
SKIPPED_SUFFIXES = (".icns",)


def copyAssets(
    source: Path,
    indexName: str,
) -> None:
    """
    Populate jars/assets/objects using the meaningful resource paths from a launcher
    asset index (e.g. minecraft/sounds/music/game/calm1.ogg). Each file is hard-linked
    from the launcher's hashed object store when possible, skipping unused Realms and
    duplicate/macOS icon entries. A missing index only costs the game its sounds, so it
    is a warning.

    Parameters:
        Mandatory:
            - source (Path): The .minecraft folder.
            - indexName (str): The "assets" value of the version JSON, e.g. "1.8".
    """

    index = source / "assets" / "indexes" / f"{indexName}.json"
    if not index.is_file():
        warn(f"Asset index {indexName} not found in {source}",
             hint = "The client will run without sounds and languages")
        return

    sourceObjects = source / "assets" / "objects"
    targetObjects = JARS_DIR / "assets" / "objects"
    missing = 0

    objects = json.loads(index.read_text(encoding = "utf-8"))["objects"]
    for eachName, eachObject in objects.items():
        if eachName.startswith(SKIPPED_PREFIXES) or eachName.endswith(SKIPPED_SUFFIXES):
            continue
        destination = targetObjects / eachName
        if destination.is_file():
            continue
        assetHash = eachObject["hash"]
        sourceFile = sourceObjects / assetHash[:2] / assetHash
        if not sourceFile.is_file():
            missing += 1
            continue
        destination.parent.mkdir(parents = True, exist_ok = True)
        try:
            os.link(sourceFile, destination)
        except OSError:
            shutil.copy2(sourceFile, destination)

    if missing:
        warn(f"{missing} assets of index {indexName} are missing in {source}",
             hint = "Start Minecraft 1.8.9 once in the launcher so it downloads them")
