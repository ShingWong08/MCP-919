"""
The reobfuscate command: the classes a mod changed, renamed back to the names vanilla
Minecraft uses and written into reobf, ready to ship.
"""

import argparse
import logging
import time
import zipfile
from functools import partial

from mcp import accessors, md5s, srg
from mcp.files import removeTree
from mcp.settings import JOINED_SRG, TEMP_DIR
from mcp.sides import Side, forEachSide, selectedSides
from mcp.tools import jdk, specialsource

log = logging.getLogger(__name__)

# Classes the mapping leaves in this package go to the default package when reobfuscated.
NULL_PACKAGE = "net/minecraft/src"
# Windows cannot create files with these names, whatever the extension; such classes get a
# "_" prefix.
RESERVED_NAMES = (
    "CON", "PRN", "AUX", "NUL",
    *(f"COM{number}" for number in range(1, 10)),
    *(f"LPT{number}" for number in range(1, 10)),
)
RESERVED_PREFIXES = tuple(f"{eachName}." for eachName in RESERVED_NAMES)


def reobfuscate(options: argparse.Namespace) -> None:
    """
    Command: reobfuscate the changed classes of the selected sides into reobf.

    Parameters:
        Mandatory:
            - options (argparse.Namespace): Parsed reobfuscate options.
    """

    jdk.findJdkBin()
    TEMP_DIR.mkdir(exist_ok = True)
    work = partial(reobfuscateSide, includeUnchanged = options.includeUnchanged,
                   srgNames = options.srgNames)
    forEachSide(selectedSides(options), work)


def reobfuscateSide(
    side: Side,
    includeUnchanged: bool,
    srgNames: bool,
) -> None:
    """
    Reobfuscate one side: pack the classes, remap them back and keep the changed ones.

    Parameters:
        Mandatory:
            - side (Side): A recompiled side.
            - includeUnchanged (bool): Keep every class.
            - srgNames (bool): Map to srg names instead of notch names.
    """

    if not side.md5File.is_file():
        log.warning("!! Can not find %s md5s !!", side.name)
        return
    if not side.hasClasses():
        log.warning("!! Can not find %s bins, try recompiling !!", side.name)
        return

    startTime = time.perf_counter()
    log.info("== Reobfuscating %s ==", side.name)
    removeTree(side.reobfDir)
    side.reobfDir.mkdir(parents = True)
    log.info("> [%s] Generating md5s", side.name)
    md5s.writeMD5s(side.binDir, side.reobfMD5File)
    log.info("> [%s] Packing jar", side.name)
    packRecompiled(side)
    log.info("> [%s] Listing access$ methods", side.name)
    accessors.writeAccessors(side.recompJar, side.reobfAccessors)
    log.info("> [%s] Creating reobf mapping", side.name)
    srg.writeReobfSrg(side)
    if srgNames:
        log.info("> [%s] Creating srg mapping", side.name)
        srg.writeSrgNamesSrg(side)
    log.info("> [%s] Reobfuscating jar", side.name)
    specialsource.reobfuscateJar(side, srgNames)
    log.info("> [%s] Extracting modified classes", side.name)
    extractReobfClasses(side, includeUnchanged, srgNames)
    log.info("- [%s] Done in %.2f seconds", side.name, time.perf_counter() - startTime)


def packRecompiled(side: Side) -> None:
    """
    Put the compiled classes, except the Start launcher, into recompJar.

    Parameters:
        Mandatory:
            - side (Side): A compiled side.
    """

    with zipfile.ZipFile(side.recompJar, "w") as jar:
        for eachClass in side.binDir.rglob("*.class"):
            entryName = eachClass.relative_to(side.binDir).as_posix()
            if entryName != "Start.class":
                jar.write(eachClass, entryName)


def extractReobfClasses(
    side: Side,
    includeUnchanged: bool,
    srgNames: bool,
) -> None:
    """
    Copy the changed classes out of reobfJar into reobfDir under their obfuscated names.

    Parameters:
        Mandatory:
            - side (Side): A reobfuscated side.
            - includeUnchanged (bool): Copy every class, not only the changed ones.
            - srgNames (bool): The jar was reobfuscated to srg names.
    """

    classNames = srg.readSrg(side.reobfSrgNames if srgNames else JOINED_SRG)["CL:"]
    obfNames = {eachDeobf: eachObf for eachObf, eachDeobf in classNames.items()}

    with zipfile.ZipFile(side.reobfJar) as jar:
        for eachClass in md5s.findChangedClasses(side, includeUnchanged):
            if eachClass == "Start":
                continue
            outer, separator, inner = eachClass.partition("$")
            if eachClass in obfNames:
                entryName = f"{obfNames[eachClass]}.class"
            elif outer in obfNames:
                entryName = f"{obfNames[outer]}{separator}{inner}.class"
            else:
                entryName = f"{eachClass}.class".replace(NULL_PACKAGE, "").removeprefix("/")
            try:
                data = jar.read(entryName)
            except KeyError:
                log.error("* File %s not found for %s", entryName, eachClass)
                continue
            fileName = entryName
            if entryName.upper().startswith(RESERVED_PREFIXES):
                fileName = f"_{entryName}"
            target = side.reobfDir / fileName
            target.parent.mkdir(parents = True, exist_ok = True)
            target.write_bytes(data)
            log.info("> Outputted %s to %s as %s", eachClass.ljust(35), side.reobfDir,
                     fileName)
