"""
The srg mappings that reobfuscate needs: joined.srg read in, and the side's reverse mapping
written out with its access$ methods numbered as javac numbered them.
"""

from dataclasses import dataclass
from pathlib import Path

from mcp.settings import JOINED_SRG
from mcp.sides import Side


@dataclass(frozen = True, slots = True)
class Accessor:
    """A synthetic access$NNN method as MCInjector logs it."""

    owner: str
    name: str
    desc: str
    ops: str


def writeReobfSrg(side: Side) -> None:
    """
    Write the mapping that turns the recompiled jar back into notch names: classSrg, with
    access$ methods renamed where javac numbered them differently from the vanilla jar.

    Parameters:
        Mandatory:
            - side (Side): A side whose recompiled jar MCInjector has logged.
    """

    vanilla = readAccessors(side.excMeta)
    recompiled = readAccessors(side.reobfExcLog)

    renamed = {}
    for eachKey, eachNew in recompiled.items():
        if (old := vanilla.get(eachKey)) is not None and old.ops == eachNew.ops:
            continue
        shape = (eachNew.owner, eachNew.desc, eachNew.ops)
        for eachOld in vanilla.values():
            if (eachOld.owner, eachOld.desc, eachOld.ops) == shape:
                newName = f"{eachNew.owner}/{eachNew.name}"
                renamed[f"{eachOld.owner}/{eachOld.name}"] = newName
                break

    lines = []
    for eachLine in side.classSrg.read_text(encoding = "utf-8").splitlines():
        eachLine = eachLine.strip()
        parts = eachLine.split(" ")
        if parts[0] == "MD:" and parts[3] in renamed:
            eachLine = " ".join([*parts[:3], renamed[parts[3]], parts[4]])
        lines.append(eachLine + "\n")
    side.reobfSrg.write_text("".join(lines), encoding = "utf-8")


def readAccessors(logFile: Path) -> dict[str, Accessor]:
    """
    Read the access$ methods from an MCInjector log.

    Parameters:
        Mandatory:
            - logFile (Path): The log.
    Returns:
        dict[str, Accessor]: Keyed by "owner.name(descriptor)".
    """

    accessors = {}

    for eachLine in logFile.read_text(encoding = "utf-8", errors = "replace").splitlines():
        if "Access:" not in eachLine:
            continue
        parts = eachLine.strip().split(" ", 3)
        owner = parts[2].split("/access$")[0]
        signature, _, descTail = parts[2].partition("(")
        accessor = Accessor(owner = owner, name = signature[len(owner) + 1:],
                            desc = f"({descTail}", ops = parts[3])
        accessors[f"{owner}.{accessor.name}{accessor.desc}"] = accessor

    return accessors


def writeSrgNamesSrg(side: Side) -> None:
    """
    Write the mapping for --srgnames: readable names back to srg names, not notch names.

    Parameters:
        Mandatory:
            - side (Side): A side with its reobfSrg written.
    """

    srgNames = readSrg(JOINED_SRG)
    readableNames = readSrg(side.reobfSrg)

    lines = []
    for eachKind in ("PK:", "CL:", "FD:", "MD:"):
        pairs = {
            eachSrg: readableNames[eachKind][eachNotch]
            for eachNotch, eachSrg in srgNames[eachKind].items()
        }
        for eachSrg in sorted(pairs, key = pairs.get):
            lines.append(f"{eachKind} {eachSrg} {pairs[eachSrg]}\n")
    side.reobfSrgNames.write_text("".join(lines), encoding = "utf-8", newline = "\n")


def readSrg(srgFile: Path) -> dict[str, dict[str, str]]:
    """
    Read an srg mapping.

    Parameters:
        Mandatory:
            - srgFile (Path): e.g. conf/joined.srg.
    Returns:
        dict[str, dict[str, str]]: Per kind ("PK:", "CL:", "FD:", "MD:"), from name -> to
        name; for methods both sides are "name descriptor".
    """

    mapping = {"PK:": {}, "CL:": {}, "FD:": {}, "MD:": {}}

    for eachLine in srgFile.read_text(encoding = "utf-8").splitlines():
        parts = eachLine.split()
        if not parts or parts[0].startswith("#"):
            continue
        if parts[0] == "MD:":
            mapping["MD:"][f"{parts[1]} {parts[2]}"] = f"{parts[3]} {parts[4]}"
        else:
            mapping[parts[0]][parts[1]] = parts[2]

    return mapping
