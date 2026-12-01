"""SpecialSource: renames the classes, fields and methods of a jar with an srg mapping."""

import shutil

from mcp.settings import IGNORED_PACKAGES, JOINED_SRG, TOOLS_DIR
from mcp.sides import Side
from mcp.tools.process import runJar

SPECIAL_SOURCE = TOOLS_DIR / "specialsource.jar"


def remapToSrg(
    side: Side,
    keepLvt: bool,
    keepGenerics: bool,
) -> None:
    """
    Rename the vanilla jar from notch names to srg names, and start the class srg that
    reobfuscation is later built from.

    Parameters:
        Mandatory:
            - side (Side): The side to remap; the result is its srgJar.
            - keepLvt (bool): Keep the local variable tables.
            - keepGenerics (bool): Keep generic signatures.
    """

    flags = ["--kill-source"]
    if not keepLvt:
        flags.append("--kill-lvt")
    if not keepGenerics:
        flags.append("--kill-generics")

    runJar("SpecialSource", SPECIAL_SOURCE,
           ["-i", side.vanillaJar, "-o", side.srgJar, "-m", JOINED_SRG, *flags])
    shutil.copyfile(JOINED_SRG, side.classSrg)


def reobfuscateJar(
    side: Side,
    srgNames: bool,
) -> None:
    """
    Map recompJar back to notch names (or srg names); library packages stay as they are.

    Parameters:
        Mandatory:
            - side (Side): A side with its mapping written.
            - srgNames (bool): Use reobfSrgNames, for mods loaded by Forge.
    """

    mapping, identifier = (side.reobfSrg, "RGMCP")
    if srgNames:
        mapping, identifier = (side.reobfSrgNames, "RGMCPSRG")

    runJar("SpecialSource", SPECIAL_SOURCE,
           ["-i", side.recompJar, "-o", side.reobfJar, "-r", "-m", mapping,
            "-d", identifier, "-e", ",".join(IGNORED_PACKAGES), "--kill-generics"])
