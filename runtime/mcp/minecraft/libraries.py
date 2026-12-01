"""The client's libraries from its version JSON, and the classpath of each side."""

import json
import platform
import re
from dataclasses import dataclass
from pathlib import Path

from mcp.errors import McpError
from mcp.settings import (
    CLIENT_JSON,
    CLIENT_NATIVES_DIR,
    JARS_DIR,
    LIB_DIR,
    MINECRAFT_VERSION,
    NATIVES_OS,
)
from mcp.sides import CLIENT, SERVER, Side

# The value of ${arch} in natives names such as natives-windows-${arch}.
ARCH = "32" if platform.machine() in ("x86", "i386") else "64"


@dataclass(frozen = True, slots = True)
class Library:
    """
    One library of the version JSON.

    Attributes:
        - name (str): Maven name, e.g. "org.lwjgl.lwjgl:lwjgl:2.9.4-nightly-20150209".
        - path (Path): Relative to .minecraft or jars,
          e.g. libraries/org/lwjgl/lwjgl/lwjgl/2.9.4-nightly-20150209/lwjgl-....jar.
        - excludes (tuple[str, ...] | None): For a natives jar, entries containing one of
          these are not extracted (e.g. "META-INF/"); None for a normal jar.
    """

    name: str
    path: Path
    excludes: tuple[str, ...] | None


def readLibraries(versionJson: Path) -> list[Library]:
    """
    Read the libraries of a version JSON that apply to this OS.

    Parameters:
        Mandatory:
            - versionJson (Path): e.g. jars/versions/1.8.9/1.8.9.json.
    Returns:
        list[Library]: One per artifact name; a later entry for an artifact replaces an
        earlier one.
    """

    libraries = {}

    for eachLibrary in json.loads(versionJson.read_text(encoding = "utf-8"))["libraries"]:
        natives = eachLibrary.get("natives")
        if not isAllowed(eachLibrary.get("rules")):
            continue
        if natives is not None and NATIVES_OS not in natives:
            continue
        group, artifact, version = eachLibrary["name"].split(":")[:3]
        classifier = ""
        if natives is not None:
            classifier = "-" + natives[NATIVES_OS].replace("${arch}", ARCH)
        extract = eachLibrary.get("extract")
        libraries[artifact] = Library(
            name = eachLibrary["name"],
            path = Path("libraries", *group.split("."), artifact, version,
                        f"{artifact}-{version}{classifier}.jar"),
            excludes = None if extract is None else tuple(extract.get("exclude", ())),
        )

    return list(libraries.values())


def isAllowed(rules: list[dict] | None) -> bool:
    """
    Apply the launcher's library rules: the last rule that matches this OS decides.

    Parameters:
        Mandatory:
            - rules (list[dict] | None): The "rules" of a library, e.g.
              [{"action": "allow"}, {"action": "disallow", "os": {"name": "osx"}}].
    Returns:
        bool: True when the library is used here; a library without rules always is.
    """

    if rules is None:
        return True

    allowed = False
    for eachRule in rules:
        osRule = eachRule.get("os")
        if osRule is not None:
            if osRule.get("name") != NATIVES_OS:
                continue
            if not re.match(osRule.get("version", ""), platform.release()):
                continue
        allowed = eachRule["action"] == "allow"

    return allowed


def clientLibraries() -> list[Path]:
    """
    The library jars of the client in jars/, checked to exist.

    Returns:
        list[Path]: Absolute paths.
    Raises:
        McpError: jars/ has no client, or a library or the natives are missing.
    """

    if not CLIENT_JSON.is_file():
        raise McpError(f"{CLIENT_JSON} not found: run decompile, which copies Minecraft "
                       f"{MINECRAFT_VERSION} from the launcher")

    libraries = [JARS_DIR / eachLibrary.path for eachLibrary in readLibraries(CLIENT_JSON)]
    missing = [eachPath for eachPath in libraries if not eachPath.is_file()]
    if not CLIENT_NATIVES_DIR.is_dir():
        missing.append(CLIENT_NATIVES_DIR)
    if missing:
        raise McpError(f"Libraries check FAILED, missing {', '.join(map(str, missing))}: "
                       f"run decompile without --nocopy, or copy .minecraft/libraries into "
                       f"jars")

    return libraries


def classpath(side: Side) -> list[Path]:
    """
    What a side compiles and runs against: its vanilla jar for resources, lib/ for mod
    dependencies and, for the client, the launcher libraries.

    Parameters:
        Mandatory:
            - side (Side): CLIENT or SERVER.
    Returns:
        list[Path]: Classpath entries in order.
    """

    if side is SERVER:
        return [LIB_DIR, LIB_DIR / "*", SERVER.vanillaJar]

    return [CLIENT.vanillaJar, LIB_DIR, LIB_DIR / "*", *clientLibraries()]
