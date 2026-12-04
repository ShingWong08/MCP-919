<#
.SYNOPSIS
    MCP 9.19 for Minecraft 1.8.9: runs MCP commands with Python 3.14 or newer.

.DESCRIPTION
    Without a command it opens a menu: pick a command with the arrow keys, tick its
    options, run it, and come back to the menu when it ends; Esc quits.
    With a command, the options after it go to Python unchanged; -h lists them, e.g.
    .\mcp.ps1 decompile -h. Everything is logged to logs\mcp.log.

.EXAMPLE
    .\mcp.ps1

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

$MAIN_SCRIPT = "$PSScriptRoot\runtime\main.py"
# Hidden option of runtime\main.py: prints its commands and their options as JSON, so the
# menu always offers exactly what Python accepts.
$DESCRIBE_OPTION = "--describe"
# Room left for the "> " marker and the window edge, so a line never wraps.
$LINE_MARGIN = 3


function Show-McpMenu {
    <#
    Show the command menu until Esc: pick a command, tick its options, run it, and come
    back to the menu when it ends.

    Parameters:
        Optional:
            - ReadKey (scriptblock): Returns the next key as a ConsoleKeyInfo.
        Default:
            - ReadKey: [Console]::ReadKey($true)
    Returns:
        int: The exit code of the last command run, 0 if none ran.
    #>
    param(
        [scriptblock] $ReadKey = { [Console]::ReadKey($true) }
    )

    $description = Get-McpCommand
    $commands = @($description.commands)
    $nameWidth = 0
    foreach ($eachCommand in $commands) {
        $nameWidth = [Math]::Max($nameWidth, $eachCommand.name.Length)
    }
    $lines = @()
    $details = @()
    foreach ($eachCommand in $commands) {
        $lines += "{0}  {1}" -f $eachCommand.name.PadRight($nameWidth), $eachCommand.summary
        $details += $eachCommand.description
    }

    $exitCode = 0
    $selected = 0
    while ($true) {
        $pick = Select-MenuItem -Title $description.version -Lines $lines -Details $details `
            -Hint "Up/Down move   Enter choose   Esc quit" -Selected $selected -ReadKey $ReadKey
        if (-not $pick) {
            Clear-Host
            return $exitCode
        }
        $selected = $pick.Index
        $command = $commands[$selected]

        $arguments = @($command.name)
        if (@($command.options).Count -gt 0) {
            $arguments = @(Select-CommandOption -Command $command -ReadKey $ReadKey)
            if ($arguments.Count -eq 0) {
                continue
            }
        }
        Clear-Host
        Write-Host "> .\mcp.ps1 $(Format-CommandLine $arguments)" -ForegroundColor Cyan
        & python $MAIN_SCRIPT @arguments
        $exitCode = $LASTEXITCODE
        Write-Host ""
        Write-Host "Exit code $exitCode. Any key: back to the menu   Esc: quit" -ForegroundColor DarkGray
        if ((& $ReadKey).Key -eq "Escape") {
            return $exitCode
        }
    }
}


function Get-McpCommand {
    <#
    Ask runtime\main.py for its commands and their options.

    Returns:
        pscustomobject: version, and commands with name, summary, description and options,
        as cli.describeCommands writes them.
    Raises:
        Exits the script with Python's exit code when Python fails; Python has said why,
        e.g. that it is too old.
    #>

    $json = & python $MAIN_SCRIPT $DESCRIBE_OPTION
    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }

    return ($json -join "`n") | ConvertFrom-Json
}


function Select-MenuItem {
    <#
    Draw a list with one highlighted line and wait for keys: Up/Down/Home/End move the
    highlight, Enter or Space picks the line, Esc gives up. Lines wider than the window are
    cut so each stays on one row; Details shows the highlighted item in full below the list.

    Parameters:
        Mandatory:
            - Title (string): The heading, e.g. "MCP 9.19 (Minecraft 1.8.9)".
            - Lines (string[]): One line per item.
            - Hint (string): The keys, shown last.
        Optional:
            - Details (string[]): Full text for each item, shown under the list.
            - Selected (int): The item highlighted first.
            - ReadKey (scriptblock): Returns the next key as a ConsoleKeyInfo.
        Default:
            - Details: none
            - Selected: 0
            - ReadKey: [Console]::ReadKey($true)
    Returns:
        hashtable: @{ Index = the item; Key = "Enter" or "Spacebar" }, or $null on Esc.
    #>
    param(
        [string] $Title,
        [string[]] $Lines,
        [string] $Hint,

        [string[]] $Details = @(),
        [int] $Selected = 0,
        [scriptblock] $ReadKey = { [Console]::ReadKey($true) }
    )

    $width = [Math]::Max(20, $Host.UI.RawUI.WindowSize.Width - $LINE_MARGIN)
    while ($true) {
        Clear-Host
        Write-Host $Title -ForegroundColor Cyan
        Write-Host ""
        for ($index = 0; $index -lt $Lines.Count; $index++) {
            $line = $Lines[$index]
            if ($line.Length -gt $width) {
                $line = $line.Substring(0, $width - 3) + "..."
            }
            if ($index -eq $Selected) {
                Write-Host "> $line" -ForegroundColor Black -BackgroundColor Gray
            }
            else {
                Write-Host "  $line"
            }
        }
        if ($Selected -lt $Details.Count -and $Details[$Selected]) {
            Write-Host ""
            Write-Host $Details[$Selected] -ForegroundColor DarkGray
        }
        Write-Host ""
        Write-Host $Hint -ForegroundColor DarkGray

        $key = & $ReadKey
        switch ($key.Key) {
            "UpArrow" { $Selected = ($Selected + $Lines.Count - 1) % $Lines.Count }
            "DownArrow" { $Selected = ($Selected + 1) % $Lines.Count }
            "Home" { $Selected = 0 }
            "End" { $Selected = $Lines.Count - 1 }
            "Escape" { return $null }
            "Enter" { return @{ Index = $Selected; Key = "Enter" } }
            "Spacebar" { return @{ Index = $Selected; Key = "Spacebar" } }
        }
    }
}


function Select-CommandOption {
    <#
    Let the user tick a command's options, then start it from the Run line. Space or Enter
    ticks an option; one that takes a value (-w PATH) asks for it when ticked.

    Parameters:
        Mandatory:
            - Command (pscustomobject): One command from Get-McpCommand.
        Optional:
            - ReadKey (scriptblock): Returns the next key as a ConsoleKeyInfo.
        Default:
            - ReadKey: [Console]::ReadKey($true)
    Returns:
        string[]: The command and its chosen options, e.g. "decompile", "-w", "C:\mc";
        nothing on Esc.
    #>
    param(
        [pscustomobject] $Command,

        [scriptblock] $ReadKey = { [Console]::ReadKey($true) }
    )

    $options = @($Command.options)
    $labels = @()
    $labelWidth = 0
    foreach ($eachOption in $options) {
        $label = $eachOption.names
        if ($eachOption.metavar) {
            $label += " " + $eachOption.metavar
        }
        $labels += $label
        $labelWidth = [Math]::Max($labelWidth, $label.Length)
    }
    $details = @($Command.description)
    foreach ($eachOption in $options) {
        $details += $eachOption.help
    }

    # flag -> $true, or the value typed for it; ordered so the command line keeps tick order.
    $chosen = [ordered]@{}
    $selected = 0
    while ($true) {
        $arguments = @($Command.name)
        foreach ($eachFlag in $chosen.Keys) {
            $arguments += $eachFlag
            if ($chosen[$eachFlag] -is [string]) {
                $arguments += $chosen[$eachFlag]
            }
        }
        $lines = @("Run   .\mcp.ps1 $(Format-CommandLine $arguments)")
        for ($index = 0; $index -lt $options.Count; $index++) {
            $mark = "[ ]"
            if ($chosen.Contains($options[$index].flag)) {
                $mark = "[x]"
            }
            $lines += "{0} {1}  {2}" -f $mark, $labels[$index].PadRight($labelWidth), $options[$index].help
        }

        $pick = Select-MenuItem -Title "$($Command.name): $($Command.summary)" -Lines $lines `
            -Details $details -Hint "Up/Down move   Space tick   Enter on Run: start   Esc back" `
            -Selected $selected -ReadKey $ReadKey
        if (-not $pick) {
            return
        }
        $selected = $pick.Index
        if ($selected -eq 0) {
            if ($pick.Key -eq "Enter") {
                return $arguments
            }
            continue
        }

        $option = $options[$selected - 1]
        if ($chosen.Contains($option.flag)) {
            $chosen.Remove($option.flag)
        }
        elseif ($option.metavar) {
            $value = (Read-Host "$($option.metavar) for $($option.flag)").Trim().Trim('"')
            if ($value) {
                $chosen[$option.flag] = $value
            }
        }
        else {
            $chosen[$option.flag] = $true
        }
    }
}


function Format-CommandLine {
    <#
    Join arguments into the command line they would be typed as, quoting those with spaces.

    Parameters:
        Mandatory:
            - Arguments (string[]): e.g. "decompile", "-w", "C:\My Games\.minecraft".
    Returns:
        string: e.g. decompile -w "C:\My Games\.minecraft".
    #>
    param(
        [string[]] $Arguments
    )

    $quoted = @()
    foreach ($eachArgument in $Arguments) {
        if ($eachArgument -match '\s') {
            $quoted += '"' + $eachArgument + '"'
        }
        else {
            $quoted += $eachArgument
        }
    }

    return $quoted -join " "
}


# A command, or anything for Python such as -h, runs directly. With nothing given in a
# console, the menu opens; with input redirected there is no one to press keys, so Python
# answers as before (usage and exit code 2).
if (-not $Command -and $args.Count -eq 0 -and -not [Console]::IsInputRedirected) {
    exit (Show-McpMenu)
}

# PowerShell ignores case, Python does not.
$arguments = @($args)
if ($Command) {
    $arguments = @($Command.ToLowerInvariant()) + $args
}

& python $MAIN_SCRIPT @arguments
exit $LASTEXITCODE
