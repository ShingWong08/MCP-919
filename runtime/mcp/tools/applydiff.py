"""applydiff, GNU patch 2.5.4: the patches that make Vineflower's output compile."""

import logging
from concurrent.futures import ThreadPoolExecutor
from dataclasses import dataclass
from functools import partial
from pathlib import Path

from mcp.console import detail, warn
from mcp.errors import ToolFailed
from mcp.settings import TEMP_DIR, TOOLS_DIR
from mcp.sides import Side
from mcp.tools.process import runTool

# GNU patch under a name without "patch", which would make Windows ask for admin rights.
PATCHER = TOOLS_DIR / "applydiff.exe"


@dataclass(frozen = True, slots = True)
class PatchFailure:
    """A patch file that did not apply cleanly, and what applydiff printed."""

    name: str
    output: str


def applyPatches(side: Side) -> None:
    """
    Apply the Vineflower patches, one applydiff run per patch file, several at once: each
    patch changes a different file. Hunks that fail are reported, not fatal; their rejects
    are saved next to the file, as MCP always did.
    The patches cannot be joined into one run: some end with a hunk shorter than its header
    says, which applydiff accepts only at the end of a patch file.

    Parameters:
        Mandatory:
            - side (Side): A decompiled side.
    """

    patchDir = TEMP_DIR / f"{side.name}_patches"
    patchDir.mkdir(exist_ok = True)
    patches = sorted(side.patchDir.glob("*.patch"))

    with ThreadPoolExecutor(thread_name_prefix = f"{side.name}-patch") as threads:
        failures = list(threads.map(partial(applyPatch, side, patchDir), patches))

    for eachFailure in failures:
        if eachFailure is None:
            continue
        warn(f"Patch did not apply cleanly: {eachFailure.name}", side.name)
        for eachLine in eachFailure.output.splitlines():
            if "saving rejects" in eachLine or "FAILED" in eachLine or "**" in eachLine:
                detail(eachLine, logging.WARNING)


def applyPatch(
    side: Side,
    patchDir: Path,
    patch: Path,
) -> PatchFailure | None:
    """
    Apply one patch to the side's sources.

    Parameters:
        Mandatory:
            - side (Side): A decompiled side.
            - patchDir (Path): Where the copy that applydiff reads goes.
            - patch (Path): The patch, e.g.
              conf/patches/minecraft_vf/net.minecraft.util.Cartesian.java.patch.
    Returns:
        PatchFailure | None: What went wrong, or None when every hunk applied.
    """

    # applydiff wants backslash paths and Windows line ends, like the sources.
    lines = []
    with patch.open("rb") as source:
        for eachLine in source:
            eachLine = eachLine.rstrip(b"\r\n")
            if eachLine[:3] in (b"+++", b"---", b"Onl", b"dif"):
                eachLine = eachLine.replace(b"/", b"\\")
            lines.append(eachLine + b"\r\n")
    normalised = patchDir / patch.name
    normalised.write_bytes(b"".join(lines))

    try:
        runTool("applydiff", [PATCHER, "-p1", "-u", "-i", normalised, "-d", side.srcDir])
    except ToolFailed as failure:
        return PatchFailure(name = patch.name, output = failure.output)

    return None
