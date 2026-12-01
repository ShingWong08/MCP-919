"""
The srg mappings that reobfuscate needs: joined.srg read in, and the side's reverse mapping
written out with its access$ methods numbered as javac numbered them.
"""

from collections import defaultdict
from dataclasses import dataclass
from pathlib import Path

from mcp.settings import JOINED_SRG
from mcp.sides import Side


@dataclass(frozen = True, slots = True)
class Accessor:
    """A synthetic access$NNN method as mcp.accessors lists it."""

    owner: str
    name: str
    desc: str
    ops: str


def writeReobfSrg(side: Side) -> None:
    """
    Write the mapping that turns the recompiled jar back into notch names: classSrg, with
    access$ methods renamed where javac numbered them differently from the vanilla jar.
    An access$ method that kept its name and body keeps its mapping. The others are paired
    with a vanilla one that does the same thing (same owner, descriptor and body), lowest
    numbers first, each vanilla one at most once, so the result does not depend on the
    order of the lists. A vanilla one left unpaired whose name javac gave to a different
    method loses its line, so nothing is renamed to it by mistake.

    Parameters:
        Mandatory:
            - side (Side): A side whose recompiled jar's access$ methods are listed.
    """

    vanilla = readAccessors(side.accessors)
    recompiled = readAccessors(side.reobfAccessors)

    unpaired = defaultdict(list)
    for eachKey in sorted(vanilla, key = accessorOrder):
        old, new = vanilla[eachKey], recompiled.get(eachKey)
        if new is None or new.ops != old.ops:
            unpaired[(old.owner, old.desc, old.ops)].append(old)

    renamed = {}
    for eachKey in sorted(recompiled, key = accessorOrder):
        new, old = recompiled[eachKey], vanilla.get(eachKey)
        if old is not None and old.ops == new.ops:
            continue
        if candidates := unpaired.get((new.owner, new.desc, new.ops)):
            old = candidates.pop(0)
            renamed[f"{old.owner}/{old.name}"] = f"{new.owner}/{new.name}"
    dropped = {
        f"{eachOld.owner}/{eachOld.name}"
        for eachCandidates in unpaired.values() for eachOld in eachCandidates
        if f"{eachOld.owner}.{eachOld.name}{eachOld.desc}" in recompiled
    }

    lines = []
    for eachLine in side.classSrg.read_text(encoding = "utf-8").splitlines():
        eachLine = eachLine.strip()
        parts = eachLine.split(" ")
        if parts[0] == "MD:" and parts[3] in dropped:
            continue
        if parts[0] == "MD:" and parts[3] in renamed:
            eachLine = " ".join([*parts[:3], renamed[parts[3]], parts[4]])
        lines.append(eachLine + "\n")
    side.reobfSrg.write_text("".join(lines), encoding = "utf-8")


def accessorOrder(key: str) -> tuple[str, int, str]:
    """
    Sort key for "owner.access$N(desc)" keys: by owner, then by the number N.

    Parameters:
        Mandatory:
            - key (str): e.g. "net/minecraft/client/Minecraft.access$100(...)V".
    Returns:
        tuple[str, int, str]: Shorter numbers first, so access$900 comes before access$1000.
    """

    owner, _, nameAndDesc = key.rpartition(".access$")
    name = nameAndDesc.partition("(")[0]

    return owner, len(name), name


def readAccessors(logFile: Path) -> dict[str, Accessor]:
    """
    Read the access$ methods that mcp.accessors listed. MCInjector 3.4's log, which a
    workspace decompiled before MCInjector 3.8 still has, writes them the same way after a
    "FINE: " prefix.

    Parameters:
        Mandatory:
            - logFile (Path): The list.
    Returns:
        dict[str, Accessor]: Keyed by "owner.name(descriptor)".
    """

    accessors = {}

    for eachLine in logFile.read_text(encoding = "utf-8", errors = "replace").splitlines():
        _, marker, entry = eachLine.partition("Access: ")
        if not marker:
            continue
        method, _, ops = entry.strip().partition(" ")
        owner = method.split("/access$")[0]
        signature, _, descTail = method.partition("(")
        accessor = Accessor(owner = owner, name = signature[len(owner) + 1:],
                            desc = f"({descTail}", ops = ops)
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
