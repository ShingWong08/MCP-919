"""Versions, folders and files that several MCP modules share."""

from pathlib import Path

MCP_VERSION = "9.19"
MINECRAFT_VERSION = "1.8.9"
# MCP 9.19 targets Windows: it ships applydiff.exe and astyle.exe, and the natives it
# extracts are the Windows ones.
NATIVES_OS = "windows"

# runtime/: this package and, in runtime/bin, the tools.
RUNTIME_DIR = Path(__file__).resolve().parent.parent
ROOT = RUNTIME_DIR.parent
CONF_DIR = ROOT / "conf"
TEMP_DIR = ROOT / "temp"
SRC_DIR = ROOT / "src"
BIN_DIR = ROOT / "bin"
REOBF_DIR = ROOT / "reobf"
MODSRC_DIR = ROOT / "modsrc"
LOGS_DIR = ROOT / "logs"
JARS_DIR = ROOT / "jars"
# Extra jars a mod needs; they join the compile and run classpath.
LIB_DIR = ROOT / "lib"
TOOLS_DIR = RUNTIME_DIR / "bin"

JOINED_SRG = CONF_DIR / "joined.srg"

CLIENT_VERSION_DIR = JARS_DIR / "versions" / MINECRAFT_VERSION
CLIENT_JSON = CLIENT_VERSION_DIR / f"{MINECRAFT_VERSION}.json"
CLIENT_NATIVES_DIR = CLIENT_VERSION_DIR / f"{MINECRAFT_VERSION}-natives"
# MCP 9.19 accepted the server jar under either name.
SERVER_JARS = (
    JARS_DIR / "minecraft_server.jar",
    JARS_DIR / f"minecraft_server.{MINECRAFT_VERSION}.jar",
)

# Libraries bundled inside the vanilla jars: never decompiled and never reobfuscated.
IGNORED_PACKAGES = (
    "paulscode", "com", "isom", "ibxm", "de/matthiasmann/twl", "org", "javax", "argo",
    "gnu", "io/netty", "oshi",
)
# The heap MCP 9.19 gave every Java tool and the game.
JVM_HEAP = ("-Xms1024M", "-Xmx8192M")
