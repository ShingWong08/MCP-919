"""
The client copied from a launcher install into jars/: its jar and version JSON, libraries,
extracted natives and assets.
"""

import json
import logging
import os
import shutil
import zipfile
from pathlib import Path

from mcp.errors import McpError
from mcp.minecraft.assets import copyAssets
from mcp.minecraft.libraries import Library, readLibraries
from mcp.settings import (
    CLIENT_JSON,
    CLIENT_NATIVES_DIR,
    CLIENT_VERSION_DIR,
    JARS_DIR,
    MINECRAFT_VERSION,
)
from mcp.sides import CLIENT

log = logging.getLogger(__name__)


def installClient(workDir: Path | None) -> None:
    """
    Copy the client jar, its libraries, natives and assets from a launcher install into
    jars/. Only missing files are copied, and nothing at all when jars/ is complete and no
    workDir is given.

    Parameters:
        Mandatory:
            - workDir (Path | None): The .minecraft folder to copy from;
              None for %APPDATA%/.minecraft.
    Raises:
        McpError: The install has no Minecraft 1.8.9, or misses one of its libraries.
    """

    if workDir is None and CLIENT_JSON.is_file():
        if isInstalled(readLibraries(CLIENT_JSON)):
            return

    source = workDir or Path(os.environ["APPDATA"]) / ".minecraft"
    sourceVersion = source / "versions" / MINECRAFT_VERSION
    if not (sourceVersion / CLIENT_JSON.name).is_file():
        raise McpError(f"Minecraft {MINECRAFT_VERSION} not found in {source}: start it "
                       f"once in the launcher, or pass -w with the .minecraft folder")

    log.info("> Copying Minecraft %s from %s", MINECRAFT_VERSION, source)
    if not (CLIENT.vanillaJar.is_file() and CLIENT_JSON.is_file()):
        CLIENT_VERSION_DIR.mkdir(parents = True, exist_ok = True)
        shutil.copy2(sourceVersion / CLIENT.vanillaJar.name, CLIENT.vanillaJar)
        shutil.copy2(sourceVersion / CLIENT_JSON.name, CLIENT_JSON)

    libraries = readLibraries(CLIENT_JSON)
    for eachLibrary in libraries:
        target = JARS_DIR / eachLibrary.path
        if target.is_file():
            continue
        if not (source / eachLibrary.path).is_file():
            raise McpError(f"{eachLibrary.name} is missing from {source}: start Minecraft "
                           f"{MINECRAFT_VERSION} once in the launcher so it downloads it")
        target.parent.mkdir(parents = True, exist_ok = True)
        shutil.copy2(source / eachLibrary.path, target)

    for eachLibrary in libraries:
        if eachLibrary.excludes is None:
            continue
        with zipfile.ZipFile(JARS_DIR / eachLibrary.path) as jar:
            for eachName in nativeEntries(jar, eachLibrary.excludes):
                if not (CLIENT_NATIVES_DIR / eachName).exists():
                    jar.extract(eachName, CLIENT_NATIVES_DIR)

    versionData = json.loads(CLIENT_JSON.read_text(encoding = "utf-8"))
    copyAssets(source, versionData.get("assets", "legacy"))


def isInstalled(libraries: list[Library]) -> bool:
    """
    Whether jars/ holds the client jar, every library and every extracted native.

    Parameters:
        Mandatory:
            - libraries (list[Library]): From readLibraries(CLIENT_JSON).
    Returns:
        bool: True when nothing needs copying.
    """

    if not CLIENT.vanillaJar.is_file():
        return False

    for eachLibrary in libraries:
        jarPath = JARS_DIR / eachLibrary.path
        if not jarPath.is_file():
            return False
        if eachLibrary.excludes is None:
            continue
        with zipfile.ZipFile(jarPath) as jar:
            natives = nativeEntries(jar, eachLibrary.excludes)
        if not all((CLIENT_NATIVES_DIR / eachName).exists() for eachName in natives):
            return False

    return True


def nativeEntries(
    jar: zipfile.ZipFile,
    excludes: tuple[str, ...],
) -> list[str]:
    """
    The entries of a natives jar that get extracted.

    Parameters:
        Mandatory:
            - jar (zipfile.ZipFile): The natives jar.
            - excludes (tuple[str, ...]): Entries containing one of these are skipped.
    Returns:
        list[str]: e.g. ["lwjgl64.dll", "OpenAL64.dll"].
    """

    return [
        eachName for eachName in jar.namelist()
        if not any(eachExclude in eachName for eachExclude in excludes)
    ]
