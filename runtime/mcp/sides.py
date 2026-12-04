"""
The client and the server: the jar, folders and files of each, and running one job for
both at the same time.
"""

import argparse
from collections.abc import Callable
from concurrent.futures import ThreadPoolExecutor
from dataclasses import dataclass
from pathlib import Path

from mcp.console import logFailure
from mcp.errors import McpError
from mcp.settings import (
    BIN_DIR,
    CLIENT_VERSION_DIR,
    CONF_DIR,
    LOGS_DIR,
    MINECRAFT_VERSION,
    MODSRC_DIR,
    REOBF_DIR,
    SERVER_JARS,
    SRC_DIR,
    TEMP_DIR,
)


@dataclass(frozen = True, slots = True)
class Side:
    """
    Everything that differs between the client and the server.
    Files that one command writes and a later one reads keep their MCP 9.19 names, so a
    workspace decompiled before the rewrite can still be recompiled and reobfuscated.

    Attributes:
        - name (str): "client" or "server", also the prefix of its temp files.
        - csvSide (str): Its value in the "side" column of the CSVs; "2" means both.
        - vanillaJar (Path): The Mojang jar to decompile.
        - jarMD5 (str): MD5 of the unmodified Mojang jar.
        - testClass (str): A class that exists once the side is decompiled,
          e.g. "net/minecraft/client/main/Main".
        - srcDir, binDir, reobfDir, modSrcDir, patchDir (Path): Its folders.
        - md5File, reobfMD5File (Path): Class MD5s after the last decompile, and before the
          last reobfuscate.
        - srgJar (Path): The vanilla jar with srg names, from SpecialSource.
        - excJar (Path): srgJar with exceptions and parameter names, from MCInjector.
        - classSrg (Path): joined.srg with the CSV names applied; the base of the reobf map.
        - accessors (Path): The access$ methods of srgJar, renamed like the sources.
        - reobfSrg, reobfSrgNames (Path): What SpecialSource reobfuscates with, to notch
          names or to srg names.
        - reobfAccessors (Path): The access$ methods of the recompiled jar.
        - recompJar, reobfJar (Path): The recompiled jar and its reobfuscated copy.
        - compileLog (Path): javac's output.
    """

    name: str
    csvSide: str
    vanillaJar: Path
    jarMD5: str
    testClass: str
    srcDir: Path
    binDir: Path
    reobfDir: Path
    modSrcDir: Path
    patchDir: Path
    md5File: Path
    reobfMD5File: Path
    srgJar: Path
    excJar: Path
    classSrg: Path
    accessors: Path
    reobfSrg: Path
    reobfSrgNames: Path
    reobfAccessors: Path
    recompJar: Path
    reobfJar: Path
    compileLog: Path

    def isDecompiled(self) -> bool:
        """
        Whether src holds this side, decompiled.

        Returns:
            bool: True once decompile has written its sources.
        """

        return (self.srcDir / "net").is_dir()

    def hasSources(self) -> bool:
        """
        Whether the sources hold testClass, so there is something to compile.

        Returns:
            bool: True when testClass.java exists.
        """

        return (self.srcDir / f"{self.testClass}.java").is_file()

    def hasClasses(self) -> bool:
        """
        Whether binDir holds testClass compiled, so there is something to run or to
        reobfuscate.

        Returns:
            bool: True when testClass.class exists.
        """

        return (self.binDir / f"{self.testClass}.class").is_file()


def makeSide(
    name: str,
    csvSide: str,
    folder: str,
    vanillaJar: Path,
    jarMD5: str,
    testClass: str,
) -> Side:
    """
    Build a Side whose folders and files follow the MCP 9.19 layout.

    Parameters:
        Mandatory:
            - name (str): "client" or "server".
            - csvSide (str): "0" for the client, "1" for the server.
            - folder (str): Folder name under src, bin and reobf, e.g. "minecraft".
            - vanillaJar (Path): The Mojang jar.
            - jarMD5 (str): Its expected MD5.
            - testClass (str): A class that proves the side was decompiled.
    Returns:
        Side: The paths of that side.
    """

    return Side(
        name = name,
        csvSide = csvSide,
        vanillaJar = vanillaJar,
        jarMD5 = jarMD5,
        testClass = testClass,
        srcDir = SRC_DIR / folder,
        binDir = BIN_DIR / folder,
        reobfDir = REOBF_DIR / folder,
        modSrcDir = MODSRC_DIR / folder,
        patchDir = CONF_DIR / "patches" / f"{folder}_vf",
        md5File = TEMP_DIR / f"{name}.md5",
        reobfMD5File = TEMP_DIR / f"{name}_reobf.md5",
        srgJar = TEMP_DIR / f"{name}_rg.jar",
        excJar = TEMP_DIR / f"{name}_exc.jar",
        classSrg = TEMP_DIR / f"{name}_ro_cls.srg",
        accessors = TEMP_DIR / f"{name}_meta.log",
        reobfSrg = TEMP_DIR / f"{name}_ro.srg",
        reobfSrgNames = TEMP_DIR / f"{name}_ro_srg.srg",
        reobfAccessors = LOGS_DIR / f"{name}_reobf_exc.log",
        recompJar = TEMP_DIR / f"{name}_recomp.jar",
        reobfJar = TEMP_DIR / f"{name}_reobf.jar",
        compileLog = LOGS_DIR / f"{name}_compile.log",
    )


CLIENT = makeSide(
    name = "client",
    csvSide = "0",
    folder = "minecraft",
    vanillaJar = CLIENT_VERSION_DIR / f"{MINECRAFT_VERSION}.jar",
    jarMD5 = "6585891791e0d75dc54cfb547a866db0",
    testClass = "net/minecraft/client/main/Main",
)
SERVER = makeSide(
    name = "server",
    csvSide = "1",
    folder = "minecraft_server",
    vanillaJar = next(
        (eachJar for eachJar in SERVER_JARS if eachJar.is_file()), SERVER_JARS[-1],
    ),
    jarMD5 = "a0671390aa0691e70a950155aab06ffb",
    testClass = "net/minecraft/server/MinecraftServer",
)


def selectedSides(options: argparse.Namespace) -> list[Side]:
    """
    The sides chosen with --client and --server; both when neither or both are given.

    Parameters:
        Mandatory:
            - options (argparse.Namespace): Parsed options.
    Returns:
        list[Side]: e.g. [CLIENT, SERVER].
    """

    wanted = [eachSide for eachSide in (CLIENT, SERVER) if getattr(options, eachSide.name)]

    return wanted or [CLIENT, SERVER]


def joinNames(sides: list[Side]) -> str:
    """
    The sides as words for a heading.

    Parameters:
        Mandatory:
            - sides (list[Side]): The sides.
    Returns:
        str: e.g. "client + server".
    """

    return " + ".join(eachSide.name for eachSide in sides)


def forEachSide(
    sides: list[Side],
    work: Callable[[Side], None],
) -> None:
    """
    Run work for each side at the same time. A side that fails does not stop the other.

    Parameters:
        Mandatory:
            - sides (list[Side]): The sides.
            - work (Callable[[Side], None]): Does the job for one side.
    Raises:
        McpError: At least one side failed; each failure has been logged.
    """

    with ThreadPoolExecutor(max_workers = len(sides)) as threads:
        futures = {eachSide: threads.submit(work, eachSide) for eachSide in sides}

    failed = []
    for eachSide, eachFuture in futures.items():
        error = eachFuture.exception()
        if error is None:
            continue
        if not isinstance(error, McpError):
            raise error
        logFailure(error)
        failed.append(eachSide.name)

    if failed:
        raise McpError(f"Failed: {' and '.join(failed)}. See the errors above.")
