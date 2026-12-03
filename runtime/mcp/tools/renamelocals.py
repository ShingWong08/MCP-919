"""RenameLocals.java: readable names for the variables Vineflower named after their type."""

from pathlib import Path

from mcp.settings import CONF_DIR, JVM_HEAP, TEMP_DIR
from mcp.sides import Side
from mcp.tools.jdk import findJdkBin, joinClasspath
from mcp.tools.process import runTool

RENAME_LOCALS = Path(__file__).with_name("RenameLocals.java")
# Names chosen by reading the code, for the parameters and locals no mapping names.
VARIABLES_CSV = CONF_DIR / "variables.csv"
# Where javac put a variable's name is only in its own tree classes, which the jdk.compiler
# module does not export.
JAVAC_TREE_EXPORT = "jdk.compiler/com.sun.tools.javac.tree=ALL-UNNAMED"


def renameLocals(
    side: Side,
    classpath: list[Path],
) -> str:
    """
    Rename the local variables and unnamed parameters of a side's sources in place, names
    from conf/variables.csv first, and list every candidate with its key in
    temp/<side>_variables.tsv. The sources must compile: javac resolves every name first,
    and nothing changes otherwise.

    Parameters:
        Mandatory:
            - side (Side): A decompiled side with the CSV names applied.
            - classpath (list[Path]): Minecraft's libraries, as for compiling.
    Returns:
        str: The summary line, e.g. "RenameLocals: 1613 files, 1103 changed, {...}".
    Raises:
        ToolFailed: The sources do not compile, or a name was not where javac said.
    """

    output = runTool("RenameLocals", [
        findJdkBin() / "java", *JVM_HEAP, "--add-exports", JAVAC_TREE_EXPORT,
        RENAME_LOCALS, side.srcDir, joinClasspath(classpath), VARIABLES_CSV,
        TEMP_DIR / f"{side.name}_variables.tsv",
    ])

    return output.strip().splitlines()[-1]
