"""
MCInjector 3.8: adds the exceptions of conf/exceptions.txt to the methods of a jar, names
their parameters after their srg number (p_12345_1_, constructors p_i12345_1_ from
conf/constructors.txt) and applies the access changes of conf/access.txt.
"""

from mcp.settings import CONF_DIR, TOOLS_DIR
from mcp.sides import Side
from mcp.tools.process import runJar

MCINJECTOR = TOOLS_DIR / "mcinjector.jar"
# MCP 9.19's joined.exc, split into the three files MCInjector 3.8 reads.
EXCEPTIONS = CONF_DIR / "exceptions.txt"
CONSTRUCTORS = CONF_DIR / "constructors.txt"
ACCESS = CONF_DIR / "access.txt"


def injectExceptions(side: Side) -> None:
    """
    Turn srgJar into excJar.

    Parameters:
        Mandatory:
            - side (Side): A side remapped to srg names.
    """

    runJar("MCInjector", MCINJECTOR,
           ["--in", side.srgJar, "--out", side.excJar, "--lvt=LVT", "--exc", EXCEPTIONS,
            "--ctr", CONSTRUCTORS, "--acc", ACCESS])
