"""Finding a JDK 25 or newer, and classpaths for its java and javac."""

import os
import re
import shutil
from functools import cache
from pathlib import Path

from mcp.errors import McpError

# The JDK this MCP is set up for; its java and javac take every flag used here.
MIN_JDK = 25
JAVA_VERSION = re.compile(r'^JAVA_VERSION="([^"]+)"', re.MULTILINE)


@cache
def findJdkBin() -> Path:
    """
    Find the bin folder of a JDK 25 or newer: JAVA_HOME first, then the javac on PATH.
    The version comes from the JDK's release file, so no Java process is started.

    Returns:
        Path: e.g. C:/Program Files/Microsoft/jdk-25/bin.
    Raises:
        McpError: Neither place has a JDK that new.
    """

    homes = []
    if javaHome := os.environ.get("JAVA_HOME"):
        homes.append(Path(javaHome))
    if javac := shutil.which("javac"):
        homes.append(Path(javac).resolve().parent.parent)

    found = []
    for eachHome in homes:
        release = eachHome / "release"
        version = None
        if release.is_file():
            version = JAVA_VERSION.search(release.read_text())
        if version is None:
            found.append(f"{eachHome} (not a JDK)")
            continue
        parts = version[1].split(".")
        major = int(parts[1] if parts[0] == "1" else parts[0])
        if major >= MIN_JDK and (eachHome / "bin" / "javac.exe").is_file():
            return eachHome / "bin"
        found.append(f"{eachHome} (Java {version[1]})")

    raise McpError(f"MCP needs JDK {MIN_JDK} or newer. Set JAVA_HOME to one. "
                   f"Found: {', '.join(found) or 'nothing'}")


def joinClasspath(entries: list[Path]) -> str:
    """
    Join classpath entries for java -cp and javac -classpath.

    Parameters:
        Mandatory:
            - entries (list[Path]): The entries.
    Returns:
        str: The entries separated by ";".
    """

    return os.pathsep.join(map(str, entries))
