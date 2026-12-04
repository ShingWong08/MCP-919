"""Vineflower: decompiles the Minecraft classes of a jar into Java sources."""

import threading
import zipfile
from pathlib import Path

from mcp.errors import McpError
from mcp.files import removeTree
from mcp.settings import IGNORED_PACKAGES, TEMP_DIR, TOOLS_DIR
from mcp.sides import Side
from mcp.tools.jdk import findJdkBin
from mcp.tools.process import runJar

VINEFLOWER = TOOLS_DIR / "vineflower.jar"
# Vineflower needs the JDK's classes as context to resolve generics such as List.add(E);
# without them it writes casts that do not compile. The JDK's ct.sym holds the Java 8 API
# as class files (for javac --release 8): the API Minecraft 1.8.9 was built against.
JAVA8_API_JAR = TEMP_DIR / "java8_api.jar"
# The options the patches in conf/patches/*_vf were made against; other options break them.
VINEFLOWER_OPTIONS = (
    "-din=1", "-rbr=1", "-dgs=1", "-asc=1", "-rsy=1", "-iec=1", "-jvn=1", "-log=WARN",
)
# Vineflower holds the whole jar in memory and uses every core; two at once could push an
# 8 GB machine into swap, so the sides take turns.
VINEFLOWER_LOCK = threading.Lock()


def decompileJar(
    side: Side,
    libraries: list[Path],
) -> Path:
    """
    Decompile the Minecraft classes of excJar. The bundled libraries and all non-class
    entries (textures, sounds) are left out; the libraries only give Vineflower context.

    Parameters:
        Mandatory:
            - side (Side): A side processed by MCInjector.
            - libraries (list[Path]): Library jars for context; the client's.
    Returns:
        Path: The folder Vineflower wrote the .java files into, e.g. temp/client_vf.
    """

    classesJar = TEMP_DIR / f"{side.name}_vf_in.jar"
    bundledJar = TEMP_DIR / f"{side.name}_vf_extra.jar"
    outDir = TEMP_DIR / f"{side.name}_vf"

    with (
        zipfile.ZipFile(side.excJar) as injected,
        zipfile.ZipFile(classesJar, "w") as classes,
        zipfile.ZipFile(bundledJar, "w") as bundled,
    ):
        for eachEntry in injected.infolist():
            if eachEntry.filename.endswith(".class"):
                isBundled = eachEntry.filename.startswith(IGNORED_PACKAGES)
                (bundled if isBundled else classes).writestr(eachEntry.filename,
                                                             injected.read(eachEntry))
    removeTree(outDir)
    outDir.mkdir()

    contextFlags = [f"-e={eachJar}" for eachJar in (JAVA8_API_JAR, *libraries, bundledJar)]
    arguments = [*VINEFLOWER_OPTIONS, *contextFlags, classesJar, outDir]
    with VINEFLOWER_LOCK:
        if not JAVA8_API_JAR.is_file():
            writeJava8Api(JAVA8_API_JAR)
        runJar("vineflower", VINEFLOWER, arguments)

    return outDir


def writeJava8Api(apiJar: Path) -> None:
    """
    Copy the Java 8 API out of the JDK's ct.sym into a jar Vineflower can read. ct.sym keeps
    one class file per class and release set, in folders named by the releases that share it
    ("8", "89A", ...), each class under its module: 89A/java.base/java/util/ArrayList.sig.

    Parameters:
        Mandatory:
            - apiJar (Path): The jar to write, e.g. temp/java8_api.jar.
    Raises:
        McpError: The JDK has no lib/ct.sym.
    """

    ctSym = findJdkBin().parent / "lib" / "ct.sym"
    if not ctSym.is_file():
        raise McpError(f"{ctSym} was not found. Vineflower needs it for the Java 8 API.")

    with zipfile.ZipFile(ctSym) as releases, zipfile.ZipFile(apiJar, "w") as api:
        for eachName in releases.namelist():
            releaseSet, _, modulePath = eachName.partition("/")
            sigName = modulePath.partition("/")[2]
            if "8" not in releaseSet or not sigName.endswith(".sig"):
                continue
            if sigName != "module-info.sig":
                classData = releases.read(eachName)
                api.writestr(sigName.removesuffix(".sig") + ".class", classData)
