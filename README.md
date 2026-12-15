<div align="center">

# MCP-919

Minecraft Coder Pack 9.19, rewritten for Python 3.14+ and JDK 25. It decompiles Minecraft 1.8.9 into Java
sources you can change, compiles them again, and turns the classes you changed back into Minecraft's
obfuscated names.

**English** · [繁體中文](README_zh_Hant.md)

[![Minecraft 1.8.9](https://img.shields.io/badge/Minecraft%201.8.9-7BE0B0?style=for-the-badge)](#requirements)
[![Python 3.14+](https://img.shields.io/badge/Python%203.14%2B-7CC4FF?style=for-the-badge)](#requirements)
[![JDK 25+](https://img.shields.io/badge/JDK%2025%2B-FF8FC4?style=for-the-badge)](#requirements)
[![GPL-3.0 License](https://img.shields.io/badge/GPL--3.0%20License-FFD166?style=for-the-badge)](LICENSE)

[Quick start](#quick-start) · [Commands](#commands) · [Workflow](#workflow) · [Support](#support)

</div>

## Features

- **The whole MCP workflow for 1.8.9.** Decompile, change the sources, recompile, run the client or the server,
  and reobfuscate the classes you changed, to Minecraft's obfuscated names or to srg names for Forge.
- **Current tools.** Vineflower 1.12.0 decompiles; SpecialSource 1.11.6, MCInjector 3.8.0 and astyle 3.6.29 do
  the rest. They are all in `runtime/bin`. Vineflower's output needs only 15 patches to compile, where MCP 9.19
  needed 88 for Fernflower.
- **Runs on JDK 25.** MCP hands the decompiler the Java 8 API from the JDK's own `lib/ct.sym` and compiles with
  `--release 25`, so the sources can use current Java and current libraries such as LWJGL 3.
- **Fast.** Client and server are processed side by side and the text fixes run in parallel Python
  subinterpreters. A full decompile of both sides, first compile included, takes about 100–120 seconds on an
  Intel i5-9300H.
- **One entry point.** `mcp.ps1` runs every command, Tab completes the command names, and `-h` prints every
  command with all of its options.
- **Nothing to install** besides Python and a JDK: MCP uses only Python's standard library.
- **Clean.** `cleanup -d` puts the folder back the way `git clone` left it, and `.gitignore` keeps Minecraft's
  files out of git.
- **Open source**, licensed under GPL-3.0.

## Requirements

| Requirement | Why |
| --- | --- |
| Windows, PowerShell 5.1 or later | `mcp.ps1` is the entry point, and `applydiff.exe` and `astyle.exe` in `runtime/bin` are Windows builds. |
| Python 3.14 or later | The text fixes run in `concurrent.futures.InterpreterPoolExecutor`, new in Python 3.14. Tested with 3.15.2. |
| JDK 25 or later | Runs Vineflower, SpecialSource and MCInjector, and compiles with `--release 25`. It must be a full JDK with `javac` and `lib/ct.sym`. MCP uses `JAVA_HOME` first, then the `javac` on `PATH`. |
| Your own copy of Minecraft 1.8.9 | The client jar, its `1.8.9.json` and its libraries, from a `.minecraft` folder. The server jar is optional. |

JDK 27 works too, but Vineflower ran 20–50% slower on it in tests, so JDK 25 is the better choice.

> [!NOTE]
> This repository contains no Minecraft code or files. MCP copies them from your own Minecraft installation.

## Getting started

```powershell
git clone https://github.com/ShingWong08/MCP-919.git
cd MCP-919
```

**Minecraft's client files.** `decompile` copies them into `jars/` from a `.minecraft` folder:

| File | Needed |
| --- | --- |
| `versions/1.8.9/1.8.9.jar` and `versions/1.8.9/1.8.9.json` | Yes |
| every library under `libraries/` that `1.8.9.json` lists | Yes |
| `assets/` | No; without it the game has no sounds or translations |

By default it copies from `%APPDATA%\.minecraft`, which the official launcher fills once you have started 1.8.9
there. Any folder laid out the same way works with `-w`.

**The server jar (optional).** Put it at `jars\minecraft_server.1.8.9.jar` or `jars\minecraft_server.jar`. Without
it, `decompile` warns once and carries on with the client.

**If PowerShell refuses to run the script**, allow local scripts for your account:

```powershell
Set-ExecutionPolicy -Scope CurrentUser RemoteSigned
```

## Quick start

```powershell
.\mcp.ps1 decompile -w "C:\Users\you\AppData\Roaming\.minecraft"
.\mcp.ps1 recompile
.\mcp.ps1 startclient
.\mcp.ps1 reobfuscate
```

`decompile` writes the client's sources to `src/minecraft` and the server's to `src/minecraft_server`, and
compiles them once. After you change them, `recompile` compiles them again, `startclient` runs the game, and
`reobfuscate` writes the classes you changed, under their obfuscated names, to `reobf/`.

## Commands

```powershell
.\mcp.ps1 <command> [options]
python runtime\main.py <command> [options]
```

Both lines do the same thing. Command names are not case sensitive, and typing `.\mcp.ps1 ` and pressing Tab
completes them. `.\mcp.ps1 -h` prints every command with all of its options and some examples;
`.\mcp.ps1 <command> -h` prints one command.

| Command | What it does | `--client` / `--server` | Other options |
| --- | --- | --- | --- |
| [`decompile`](#decompile) | Decompiles, patches, renames and compiles Minecraft once | Yes | `-w` `--nocopy` `-r` `-d` `-a` `-n` `-g` `-l` `-o` |
| [`recompile`](#recompile) | Compiles `src` into `bin` | Yes | |
| [`reobfuscate`](#reobfuscate) | Writes the changed classes, obfuscated, into `reobf` | Yes | `-a` `--srgnames` |
| [`startclient`](#startclient) | Runs the compiled client | No | |
| [`startserver`](#startserver) | Runs the compiled server | No | |
| [`getchangedsrc`](#getchangedsrc) | Copies the changed sources into `modsrc` | Yes | |
| [`reformat`](#reformat) | Cleans up and reformats `src` again | Yes | |
| [`updatemd5`](#updatemd5) | Recompiles and counts every class as unchanged | Yes | `-f` |
| [`updatenames`](#updatenames) | Applies the CSV names and javadoc again | Yes | `-f` |
| [`cleanup`](#cleanup) | Deletes what MCP made | No | `-f` `-d` |

**Options every command shares**

| Option | Where | What it does |
| --- | --- | --- |
| `-h`, `--help` | Before or after a command | Before: every command and option. After: that command only. |
| `--version` | Before a command only | Prints `MCP 9.19 (Minecraft 1.8.9)`. |
| `--client` | Commands with "Yes" above | Only the client. |
| `--server` | Commands with "Yes" above | Only the server. |

With neither `--client` nor `--server`, or with both, a command does both sides at the same time.

### decompile

Turns the Minecraft jars into Java sources in `src/` and compiles them once.

```powershell
.\mcp.ps1 decompile [--client | --server] [-w PATH] [--nocopy] [-r] [-d] [-a] [-n] [-g [-l]] [-o]
```

| Option | Long form | What it does |
| --- | --- | --- |
| `-w PATH` | `--workDir PATH` | The `.minecraft` folder to copy Minecraft from. Default: `%APPDATA%\.minecraft`. Only files missing from `jars/` are copied. |
| | `--nocopy` | Copies nothing; uses what `jars/` already holds. |
| `-r` | `--norecompile` | Skips the compile at the end. Run [`updatemd5`](#updatemd5) before `reobfuscate` or `getchangedsrc`. |
| `-d` | `--nocomments` | Adds no javadoc. |
| `-a` | `--noreformat` | No cleanup and no astyle. Comments are still stripped. |
| `-n` | `--norenamer` | Keeps srg names such as `func_71410_x` and adds no javadoc. |
| `-g` | `--kill_generics` | Erases generic signatures. |
| `-l` | `--kill_lvt` | Erases local variable tables. Works only together with `-g`, because generics need them. |
| `-o` | `--onlypatch` | Only decompiles, patches and strips comments: the same as `-d -a -n -r`. |

What it runs, per side: copy Minecraft → SpecialSource (obfuscated names to srg names) → MCInjector (exceptions,
parameter names) → Vineflower → fixes → patches → cleanup → astyle → MCP names and javadoc → compile. The compile
also records every class's MD5, which `reobfuscate` and `getchangedsrc` later compare against.

- A side that is already decompiled is skipped with a warning: run `cleanup` first.
- `Modified jar detected` is only a warning. The MD5 that MCP 9.19 recorded differs from the jar Mojang serves
  today; the result is not affected.
- If the first compile fails, fix the sources and run `updatemd5`.

```powershell
.\mcp.ps1 decompile --client -w "D:\PortableMinecraft-1.8.9\Minecraft"
.\mcp.ps1 decompile --server --nocopy
.\mcp.ps1 decompile -o
```

### recompile

Compiles `src/` into `bin/` as Java 25 classes. Old classes in `bin/` are deleted first, and javac's output goes
to `logs/client_compile.log` and `logs/server_compile.log`.

```powershell
.\mcp.ps1 recompile [--client | --server]
```

### reobfuscate

Writes the classes changed since `decompile` (or since the last `updatemd5`) into `reobf/minecraft` and
`reobf/minecraft_server`, renamed back to Minecraft's obfuscated names, ready to go into the game's jar.

```powershell
.\mcp.ps1 reobfuscate [--client | --server] [-a] [--srgnames]
```

| Option | Long form | What it does |
| --- | --- | --- |
| `-a` | `--all` | Writes unchanged classes too. |
| | `--srgnames` | Renames to srg names instead of obfuscated ones, for Forge. |

- It reads `bin/`, so **run `recompile` first**.
- When a class changes, its inner classes (such as `b$1.class`) are written too. That is expected.
- A class whose name is reserved on Windows (`CON`, `PRN`, `AUX`, `NUL`, `COM1`–`COM9`, `LPT1`–`LPT9`) is written
  with a `_` in front of its file name.

### startclient

Runs the compiled client from `bin/` until the game closes. It has no options.

```powershell
.\mcp.ps1 startclient
```

The game folder is `jars/`, so worlds go to `jars/saves`. The client does not log in to a Mojang account.

### startserver

Runs the compiled server from `bin/` in the same window; type `stop` to end it. It has no options.

```powershell
.\mcp.ps1 startserver
```

The server's folder is `jars/`. On its first start, Minecraft's server writes `jars/eula.txt` and stops; set
`eula=true` in it to accept Mojang's EULA.

### getchangedsrc

Copies the sources of the classes changed since `decompile` into `modsrc/minecraft` and
`modsrc/minecraft_server`. It decides what changed from `bin/`, so run `recompile` first.

```powershell
.\mcp.ps1 getchangedsrc [--client | --server]
```

### reformat

Runs the cleanup fixes (imports, blank lines, GL constants) and astyle over `src/` again.

```powershell
.\mcp.ps1 reformat [--client | --server]
```

### updatemd5

Recompiles, then records every class as unchanged: `reobfuscate` and `getchangedsrc` only see changes made after
this. When such a record already exists, it asks first and goes on only if you type `Yes`.

```powershell
.\mcp.ps1 updatemd5 [--client | --server] [-f]
```

| Option | Long form | What it does |
| --- | --- | --- |
| `-f` | `--force` | Does not ask. |

Use it after `decompile -r`, or after fixing sources whose first compile failed.

### updatenames

After you edit `conf/methods.csv`, `fields.csv` or `params.csv`, applies the names and javadoc to `src/` again,
and to the mappings `reobfuscate` uses. It asks first and goes on only if you type `Yes`; MCP 9.19 marked it as
not recommended.

```powershell
.\mcp.ps1 updatenames [--client | --server] [-f]
```

| Option | Long form | What it does |
| --- | --- | --- |
| `-f` | `--force` | Does not ask. |

### cleanup

Deletes what MCP made. It asks first and goes on only if you type `Yes`.

```powershell
.\mcp.ps1 cleanup [-f] [-d]
```

| Option | Long form | What it does |
| --- | --- | --- |
| `-f` | `--force` | Does not ask. |
| `-d` | `--distclean` | Deletes everything that is not in git, as on a fresh clone. |

| | `cleanup` | `cleanup -d` |
| --- | --- | --- |
| `src/`, `bin/`, `temp/`, `reobf/`, `logs/` | Deleted | Deleted |
| What the game wrote into `jars/` (`stats/`, `texturepacks/`, `*.txt`, `server.log`) | Deleted | Deleted |
| The Minecraft copy, the server jar and the worlds in `jars/` | **Kept**, so `decompile` needs no `-w` | Deleted |
| `lib/`, `modsrc/`, `__pycache__/` | Kept | Deleted |

> [!WARNING]
> Both delete `src/`, including every change you made there. Save your work first, with `getchangedsrc` or git.

## Workflow

**Once, to start**

```powershell
.\mcp.ps1 decompile -w "C:\Users\you\AppData\Roaming\.minecraft"
```

**After every change**

```powershell
.\mcp.ps1 recompile
.\mcp.ps1 startclient
.\mcp.ps1 reobfuscate
```

**Only one side.** Add `--client` or `--server` to `decompile`, `recompile` and `reobfuscate`. The client alone
takes about a minute to decompile.

**To decompile again**

```powershell
.\mcp.ps1 cleanup -f
.\mcp.ps1 decompile
```

## Folders

| Path | Contents | In git |
| --- | --- | --- |
| `mcp.ps1` | The entry point | Yes |
| `runtime/mcp/` | MCP itself, in Python | Yes |
| `runtime/bin/` | Vineflower, SpecialSource, MCInjector, applydiff, astyle | Yes |
| `conf/` | Mappings, CSV names, MCInjector data, astyle settings, patches | Yes |
| `jars/` | The Minecraft copy, the server jar, worlds | No |
| `src/` | The decompiled sources | No |
| `bin/` | The compiled classes | No |
| `reobf/` | What `reobfuscate` writes | No |
| `modsrc/` | What `getchangedsrc` writes | No |
| `lib/` | Jars you add; they join the compile and run classpath | No |
| `temp/` | Intermediate files and the record of unchanged classes | No |
| `logs/` | `mcp.log` (everything), `mcperr.log` (warnings and errors), compiler output | No |

## Exit codes

| Code | Meaning |
| --- | --- |
| `0` | Done. Some problems are only warnings, such as no sources found or a side already decompiled. |
| `1` | Failed: no JDK 25, a tool failed, the compile failed, or `Yes` was not typed when asked. |
| `2` | A wrong command or option, such as `unrecognized arguments`. |
| `130` | Stopped with Ctrl+C. |

## Things to know

> [!WARNING]
> The decompiled sources and Minecraft's files belong to Mojang and fall under its EULA. Do not push them to a
> public repository. `.gitignore` already leaves out `jars/`, `src/`, `bin/`, `temp/`, `logs/`, `reobf/`,
> `modsrc/` and `lib/`.

- **Run `recompile` before `reobfuscate` and `getchangedsrc`**: both read `bin/`.
- **Run `cleanup` before decompiling again**: a side that is already decompiled is skipped.
- **The sources look different from MCP 9.19's.** Vineflower writes code its own way, so tutorials based on MCP
  9.19 will not match line for line.
- **The classes are Java 25** (class version 69). What `reobfuscate` writes runs only on Java 25 or later, not on
  the Java 8 that the official launcher uses for 1.8.9.
- **Not yet verified**: whether an unchanged 1.8.9 client (LWJGL 2) starts on JDK 25. A client ported to LWJGL
  3.4 and current libraries starts and plays a singleplayer world.

## Support

Bugs and feature requests go to [GitHub Issues](https://github.com/ShingWong08/MCP-919/issues). For a failed
command, attach `logs/mcperr.log` and the end of `logs/mcp.log`.

<a href="https://star-history.com/#ShingWong08/MCP-919&Date">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=ShingWong08/MCP-919&type=Date&theme=dark">
    <img alt="Star history" src="https://api.star-history.com/svg?repos=ShingWong08/MCP-919&type=Date" width="640">
  </picture>
</a>

## License

MCP-919 is released under the [GNU General Public License v3.0](LICENSE). Minecraft belongs to Mojang Studios;
this repository contains none of its code or files. The tools in `runtime/bin` are third-party programs under
their own licenses.
