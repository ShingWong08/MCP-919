"""
MCP 9.19 for Minecraft 1.8.9: decompile the game, rebuild it from source, run it, and
reobfuscate mods.

Usage: python runtime/main.py <command> [options], or through mcp.ps1 in the MCP folder.
"""

import sys

# The text fixes run in concurrent.futures.InterpreterPoolExecutor, new in Python 3.14.
MIN_PYTHON = (3, 14)

if __name__ == "__main__":
    if sys.version_info < MIN_PYTHON:
        sys.exit(f"MCP needs Python {MIN_PYTHON[0]}.{MIN_PYTHON[1]} or newer; "
                 f"this is Python {sys.version.split()[0]}")

    # Imported after the check: older Pythons cannot even parse the package.
    from mcp import cli

    cli.main()
