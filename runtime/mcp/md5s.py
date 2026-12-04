"""
Class MD5s: which classes a mod changed since the last decompile, and whether the vanilla
jars are the ones the mappings were made for.
"""

import hashlib
import logging
from collections import defaultdict
from pathlib import Path

from mcp.console import step, warn
from mcp.sides import Side

log = logging.getLogger(__name__)


def checkJarMD5(side: Side) -> None:
    """
    Warn when the vanilla jar is not the one the mappings were made for.

    Parameters:
        Mandatory:
            - side (Side): Its vanillaJar must exist.
    """

    digest = hashlib.md5(side.vanillaJar.read_bytes(), usedforsecurity = False).hexdigest()
    log.debug("%s md5: %s", side.name, digest)
    if digest != side.jarMD5:
        warn("This is not the official Minecraft 1.8.9 jar", side.name,
             hint = "The mappings and patches were made for the official jar, so the "
                    "sources may be wrong or fail to compile")


def writeMD5s(
    binDir: Path,
    md5File: Path,
) -> None:
    """
    Record the MD5 of every class, so a later run can tell which classes a mod changed.

    Parameters:
        Mandatory:
            - binDir (Path): The compiled classes.
            - md5File (Path): Gets one "<class> <md5>" line per class,
              e.g. "net/minecraft/block/Block 9f2c...".
    """

    lines = []
    for eachClass in binDir.rglob("*.class"):
        name = eachClass.relative_to(binDir).with_suffix("").as_posix()
        digest = hashlib.md5(eachClass.read_bytes(), usedforsecurity = False).hexdigest()
        lines.append(f"{name} {digest}\n")
    md5File.write_text("".join(lines), encoding = "utf-8")


def findChangedClasses(
    side: Side,

    includeUnchanged: bool = False,
) -> list[str]:
    """
    Compare the class MD5s of the last decompile with the current ones. A changed or new
    class brings its outer class and all inner classes, because they compile together.

    Parameters:
        Mandatory:
            - side (Side): A side with md5File and reobfMD5File written.
        Optional:
            - includeUnchanged (bool): Return unchanged classes too.
        Default:
            - includeUnchanged: False
    Returns:
        list[str]: Class names,
        e.g. ["net/minecraft/client/Minecraft", "net/minecraft/client/Minecraft$1"].
    """

    before = readMD5s(side.md5File)
    after = readMD5s(side.reobfMD5File)

    family = defaultdict(list)
    for eachClass in after:
        family[eachClass.split("$")[0]].append(eachClass)

    targets = {}
    for eachClass, eachDigest in after.items():
        if before.get(eachClass) != eachDigest:
            targets.update(dict.fromkeys(family[eachClass.split("$")[0]]))
        elif includeUnchanged:
            targets[eachClass] = None

    for eachClass in targets:
        state = "Modified" if eachClass in before else "New"
        kind = "inner class" if "$" in eachClass else "class"
        step(f"{state} {kind}: {eachClass}", side.name)

    return list(targets)


def readMD5s(md5File: Path) -> dict[str, str]:
    """
    Read a file written by writeMD5s.

    Parameters:
        Mandatory:
            - md5File (Path): The file.
    Returns:
        dict[str, str]: Class name -> MD5.
    """

    return dict(
        eachLine.split()
        for eachLine in md5File.read_text(encoding = "utf-8").splitlines()
        if len(eachLine.split()) == 2
    )
