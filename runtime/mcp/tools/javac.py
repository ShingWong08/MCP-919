"""javac: compiles the decompiled sources into binDir."""

from pathlib import Path

from mcp.settings import TEMP_DIR
from mcp.sides import Side
from mcp.tools.jdk import findJdkBin, joinClasspath
from mcp.tools.process import runTool

# Target JDK 25 so the client compiles cleanly against modern 2026 dependencies.
JAVA_RELEASE = "25"


def compileSources(
    side: Side,
    classpath: list[Path],
) -> None:
    """
    Compile the sources into binDir for JAVA_RELEASE (Java 25). Old classes are deleted
    first; other files in binDir stay.

    Parameters:
        Mandatory:
            - side (Side): A decompiled side.
            - classpath (list[Path]): Minecraft and its libraries.
    """

    for eachClass in side.binDir.rglob("*.class"):
        eachClass.unlink()
    side.binDir.mkdir(parents = True, exist_ok = True)

    # An argument file keeps thousands of paths off the command line; quotes allow spaces.
    sources = [f'"{eachSource.as_posix()}"\n' for eachSource in side.srcDir.rglob("*.java")]
    argumentFile = TEMP_DIR / f"java_src_{side.name}.txt"
    argumentFile.write_text("".join(sources), encoding = "utf-8")

    runTool(
        "javac",
        [
            findJdkBin() / "javac", "-Xlint:-options", "-deprecation", "-g",
            "--release", JAVA_RELEASE, "-classpath", joinClasspath(classpath),
            "-sourcepath", side.srcDir, "-d", side.binDir, f"@{argumentFile}",
        ],
        logFile = side.compileLog,
    )
