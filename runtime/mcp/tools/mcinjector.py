"""
MCInjector: adds the exceptions, parameter names and local variable tables of joined.exc,
and logs the synthetic access$ methods of a jar.
"""

from mcp.settings import CONF_DIR, TOOLS_DIR
from mcp.sides import Side
from mcp.tools.process import runJar

MCINJECTOR = TOOLS_DIR / "mcinjector.jar"
JOINED_EXC = CONF_DIR / "joined.exc"


def injectExceptions(side: Side) -> None:
    """
    Turn srgJar into excJar. MCInjector's log becomes the excMeta file that reobfuscation
    compares against.

    Parameters:
        Mandatory:
            - side (Side): A side remapped to srg names.
    """

    runJar("MCInjector", MCINJECTOR,
           ["--jarIn", side.srgJar, "--jarOut", side.excJar, "--mapIn", JOINED_EXC,
            "--log", side.excMeta, "--applyMarkers", "--generateParams", "--lvt=LVT"])


def logRecompiledAccessors(side: Side) -> None:
    """
    Log the access$ methods of the recompiled jar, without changing it.

    Parameters:
        Mandatory:
            - side (Side): A side with its recompJar packed.
    """

    runJar("MCInjector", MCINJECTOR,
           ["--jarIn", side.recompJar, "--mapIn", JOINED_EXC, "--log", side.reobfExcLog,
            "--applyMarkers", "--lvt=LVT"])
