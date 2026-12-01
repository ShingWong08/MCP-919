<#
.SYNOPSIS
    MCP 9.19 for Minecraft 1.8.9: runs one MCP command with Python 3.14 or newer.

.DESCRIPTION
    The options after the command go to it unchanged; -h lists them, e.g.
    .\mcp.ps1 decompile -h. Everything is logged to logs\mcp.log.

.EXAMPLE
    .\mcp.ps1 decompile

.EXAMPLE
    .\mcp.ps1 recompile --client

.EXAMPLE
    .\mcp.ps1 reobfuscate --srgnames
#>
param(
    # The MCP command; Tab completes it. A completer, not ValidateSet, so that --help and
    # --version still reach Python, which checks the command.
    [ArgumentCompleter({
        param($commandName, $parameterName, $wordToComplete)
        "decompile", "recompile", "reobfuscate", "startclient", "startserver",
            "getchangedsrc", "reformat", "updatemd5", "updatenames", "cleanup" |
            Where-Object { $_ -like "$wordToComplete*" }
    })]
    [string] $Command
)

# PowerShell ignores case, Python does not.
$arguments = @($args)
if ($Command) {
    $arguments = @($Command.ToLowerInvariant()) + $args
}

& python "$PSScriptRoot\runtime\main.py" @arguments
exit $LASTEXITCODE
