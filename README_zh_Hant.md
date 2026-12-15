<div align="center">

# MCP-919

為 Python 3.14+ 和 JDK 25 重寫的 Minecraft Coder Pack 9.19。它把 Minecraft 1.8.9 反編譯成可以修改的 Java 原始碼，再重新編譯，並把你改過的 class 轉回 Minecraft 的混淆名稱。

[English](README.md) · **繁體中文**

[![Minecraft 1.8.9](https://img.shields.io/badge/Minecraft%201.8.9-7BE0B0?style=for-the-badge)](#系統需求)
[![Python 3.14+](https://img.shields.io/badge/Python%203.14%2B-7CC4FF?style=for-the-badge)](#系統需求)
[![JDK 25+](https://img.shields.io/badge/JDK%2025%2B-FF8FC4?style=for-the-badge)](#系統需求)
[![GPL-3.0 License](https://img.shields.io/badge/GPL--3.0%20License-FFD166?style=for-the-badge)](LICENSE)

[快速開始](#快速開始) · [指令](#指令) · [工作流程](#工作流程) · [支援](#支援)

</div>

## 功能

- **1.8.9 的完整 MCP 流程。** 反編譯、修改原始碼、重新編譯、執行客戶端或伺服器，再把改過的 class 重新混淆成 Minecraft 的混淆名稱，或者給 Forge 用的 srg 名稱。
- **新版工具。** 反編譯用 Vineflower 1.12.0，其餘由 SpecialSource 1.11.6、MCInjector 3.8.0 和 astyle 3.6.29 負責，全部放在 `runtime/bin`。Vineflower 的輸出只需要 15 個 patch 就能編譯，MCP 9.19 配 Fernflower 則要 88 個。
- **在 JDK 25 上執行。** MCP 從 JDK 本身的 `lib/ct.sym` 取得 Java 8 API 交給反編譯器，並以 `--release 25` 編譯，所以原始碼可以用新版 Java 和新版函式庫，例如 LWJGL 3。
- **快。** 客戶端和伺服器同時處理，文字修正在多個 Python 子直譯器中並行執行。在 Intel i5-9300H 上，兩邊完整反編譯連第一次編譯大約 100–120 秒。
- **單一入口。** `mcp.ps1` 執行所有指令，按 Tab 會補全指令名稱，`-h` 列出每個指令及其所有選項。
- **除了 Python 和 JDK 之外不用安裝任何東西**：MCP 只用 Python 標準函式庫。
- **乾淨。** `cleanup -d` 把資料夾還原成剛 `git clone` 的樣子，`.gitignore` 讓 Minecraft 的檔案不會進入 git。
- **開放原始碼**，採用 GPL-3.0 授權。

## 系統需求

| 需要 | 原因 |
| --- | --- |
| Windows，PowerShell 5.1 或以上 | 入口是 `mcp.ps1`，而 `runtime/bin` 內的 `applydiff.exe` 和 `astyle.exe` 是 Windows 版。 |
| Python 3.14 或以上 | 文字修正在 Python 3.14 新增的 `concurrent.futures.InterpreterPoolExecutor` 中執行。已用 3.15.2 測試。 |
| JDK 25 或以上 | 用來執行 Vineflower、SpecialSource 和 MCInjector，並以 `--release 25` 編譯。必須是有 `javac` 和 `lib/ct.sym` 的完整 JDK。MCP 先用 `JAVA_HOME`，其次用 `PATH` 上的 `javac`。 |
| 你自己的 Minecraft 1.8.9 | `.minecraft` 資料夾內的客戶端 jar、`1.8.9.json` 及其函式庫。伺服器 jar 可有可無。 |

JDK 27 亦可以用，但測試時 Vineflower 在上面慢了 20–50%，所以 JDK 25 較好。

> [!NOTE]
> 這個 repo 不包含任何 Minecraft 的程式碼或檔案。MCP 會從你自己安裝的 Minecraft 複製。

## 準備

```powershell
git clone https://github.com/ShingWong08/MCP-919.git
cd MCP-919
```

**Minecraft 客戶端檔案。** `decompile` 會從 `.minecraft` 資料夾把它們複製到 `jars/`：

| 檔案 | 是否必需 |
| --- | --- |
| `versions/1.8.9/1.8.9.jar` 和 `versions/1.8.9/1.8.9.json` | 是 |
| `1.8.9.json` 列出的、`libraries/` 下的每個函式庫 | 是 |
| `assets/` | 否；沒有的話遊戲沒有聲音和翻譯 |

預設從 `%APPDATA%\.minecraft` 複製；在官方啟動器啟動過一次 1.8.9，這個資料夾就會有齊檔案。任何結構相同的資料夾都可以用 `-w` 指定。

**伺服器 jar（可選）。** 放在 `jars\minecraft_server.1.8.9.jar` 或 `jars\minecraft_server.jar`。沒有的話，`decompile` 會警告一次，然後只處理客戶端。

**如果 PowerShell 拒絕執行腳本**，為你的帳戶允許本機腳本：

```powershell
Set-ExecutionPolicy -Scope CurrentUser RemoteSigned
```

## 快速開始

```powershell
.\mcp.ps1 decompile -w "C:\Users\you\AppData\Roaming\.minecraft"
.\mcp.ps1 recompile
.\mcp.ps1 startclient
.\mcp.ps1 reobfuscate
```

`decompile` 把客戶端的原始碼寫到 `src/minecraft`，伺服器的寫到 `src/minecraft_server`，並編譯一次。修改之後，`recompile` 重新編譯，`startclient` 執行遊戲，`reobfuscate` 把你改過的 class 以混淆名稱寫到 `reobf/`。

## 指令

```powershell
.\mcp.ps1 <command> [options]
python runtime\main.py <command> [options]
```

兩行作用相同。指令名稱不分大小寫，輸入 `.\mcp.ps1 ` 再按 Tab 就會補全。`.\mcp.ps1 -h` 列出每個指令、所有選項和一些例子；`.\mcp.ps1 <command> -h` 只列出一個指令。

| 指令 | 作用 | `--client` / `--server` | 其他選項 |
| --- | --- | --- | --- |
| [`decompile`](#decompile) | 反編譯、套用 patch、改名，並編譯一次 Minecraft | 有 | `-w` `--nocopy` `-r` `-d` `-a` `-n` `-g` `-l` `-o` |
| [`recompile`](#recompile) | 把 `src` 編譯到 `bin` | 有 | |
| [`reobfuscate`](#reobfuscate) | 把改過的 class 混淆後寫入 `reobf` | 有 | `-a` `--srgnames` |
| [`startclient`](#startclient) | 執行編譯好的客戶端 | 沒有 | |
| [`startserver`](#startserver) | 執行編譯好的伺服器 | 沒有 | |
| [`getchangedsrc`](#getchangedsrc) | 把改過的原始碼複製到 `modsrc` | 有 | |
| [`reformat`](#reformat) | 重新整理及格式化 `src` | 有 | |
| [`updatemd5`](#updatemd5) | 重新編譯，並把每個 class 當作未改動 | 有 | `-f` |
| [`updatenames`](#updatenames) | 重新套用 CSV 名稱和 javadoc | 有 | `-f` |
| [`cleanup`](#cleanup) | 刪除 MCP 產生的東西 | 沒有 | `-f` `-d` |

**所有指令共用的選項**

| 選項 | 位置 | 作用 |
| --- | --- | --- |
| `-h`、`--help` | 指令之前或之後 | 放在前面：列出所有指令和選項。放在後面：只列出該指令。 |
| `--version` | 只可放在指令之前 | 印出 `MCP 9.19 (Minecraft 1.8.9)`。 |
| `--client` | 上表標明「有」的指令 | 只處理客戶端。 |
| `--server` | 上表標明「有」的指令 | 只處理伺服器。 |

兩個都不加或兩個都加，指令會同時處理兩邊。

### decompile

把 Minecraft 的 jar 轉成 `src/` 內的 Java 原始碼，並編譯一次。

```powershell
.\mcp.ps1 decompile [--client | --server] [-w PATH] [--nocopy] [-r] [-d] [-a] [-n] [-g [-l]] [-o]
```

| 選項 | 完整寫法 | 作用 |
| --- | --- | --- |
| `-w PATH` | `--workDir PATH` | 從哪個 `.minecraft` 資料夾複製 Minecraft。預設：`%APPDATA%\.minecraft`。只會複製 `jars/` 缺少的檔案。 |
| | `--nocopy` | 不複製任何東西，只用 `jars/` 現有的檔案。 |
| `-r` | `--norecompile` | 略過最後的編譯。之後在 `reobfuscate` 或 `getchangedsrc` 之前要先執行 [`updatemd5`](#updatemd5)。 |
| `-d` | `--nocomments` | 不加 javadoc。 |
| `-a` | `--noreformat` | 不整理、不用 astyle。註解仍然會被移除。 |
| `-n` | `--norenamer` | 保留 `func_71410_x` 這類 srg 名稱，亦不加 javadoc。 |
| `-g` | `--kill_generics` | 移除泛型簽名。 |
| `-l` | `--kill_lvt` | 移除區域變數表。只能和 `-g` 一起用，因為泛型需要它。 |
| `-o` | `--onlypatch` | 只反編譯、套用 patch 和移除註解，等同 `-d -a -n -r`。 |

每一邊的執行步驟：複製 Minecraft → SpecialSource（混淆名稱轉成 srg 名稱）→ MCInjector（例外、參數名稱）→ Vineflower → 修正 → patch → 整理 → astyle → MCP 名稱及 javadoc → 編譯。編譯時亦會記錄每個 class 的 MD5，`reobfuscate` 和 `getchangedsrc` 之後會拿來比較。

- 已經反編譯過的一邊會被略過並警告：請先執行 `cleanup`。
- `Modified jar detected` 只是警告。MCP 9.19 記錄的 MD5 和 Mojang 現在提供的 jar 不同，不影響結果。
- 如果第一次編譯失敗，修正原始碼後執行 `updatemd5`。

```powershell
.\mcp.ps1 decompile --client -w "D:\PortableMinecraft-1.8.9\Minecraft"
.\mcp.ps1 decompile --server --nocopy
.\mcp.ps1 decompile -o
```

### recompile

把 `src/` 編譯成 `bin/` 內的 Java 25 class。會先刪除 `bin/` 內的舊 class，javac 的輸出寫到 `logs/client_compile.log` 和 `logs/server_compile.log`。

```powershell
.\mcp.ps1 recompile [--client | --server]
```

### reobfuscate

把 `decompile`（或上一次 `updatemd5`）之後改過的 class 改回 Minecraft 的混淆名稱，寫入 `reobf/minecraft` 和 `reobf/minecraft_server`，可以直接放進遊戲的 jar。

```powershell
.\mcp.ps1 reobfuscate [--client | --server] [-a] [--srgnames]
```

| 選項 | 完整寫法 | 作用 |
| --- | --- | --- |
| `-a` | `--all` | 連未改動的 class 也寫出。 |
| | `--srgnames` | 改成 srg 名稱而不是混淆名稱，給 Forge 用。 |

- 它讀取 `bin/`，所以**先執行 `recompile`**。
- 一個 class 改動了，它的內部 class（例如 `b$1.class`）亦會一併寫出，這是正常的。
- 名稱是 Windows 保留字（`CON`、`PRN`、`AUX`、`NUL`、`COM1`–`COM9`、`LPT1`–`LPT9`）的 class，檔名前面會加一個 `_`。

### startclient

從 `bin/` 執行編譯好的客戶端，直到遊戲關閉。沒有選項。

```powershell
.\mcp.ps1 startclient
```

遊戲資料夾是 `jars/`，所以世界存檔在 `jars/saves`。客戶端不會登入 Mojang 帳戶。

### startserver

在同一個視窗從 `bin/` 執行編譯好的伺服器；輸入 `stop` 結束。沒有選項。

```powershell
.\mcp.ps1 startserver
```

伺服器資料夾是 `jars/`。第一次啟動時，Minecraft 伺服器會寫出 `jars/eula.txt` 然後停止；在檔案內設定 `eula=true` 即表示接受 Mojang 的 EULA。

### getchangedsrc

把 `decompile` 之後改過的 class 的原始碼複製到 `modsrc/minecraft` 和 `modsrc/minecraft_server`。它根據 `bin/` 判斷哪些有改動，所以先執行 `recompile`。

```powershell
.\mcp.ps1 getchangedsrc [--client | --server]
```

### reformat

對 `src/` 重新執行整理修正（import、空行、GL 常數）和 astyle。

```powershell
.\mcp.ps1 reformat [--client | --server]
```

### updatemd5

重新編譯，然後把每個 class 記錄為未改動：`reobfuscate` 和 `getchangedsrc` 只會看到之後的改動。如果已經有這樣的紀錄，會先詢問，要輸入 `Yes` 才會繼續。

```powershell
.\mcp.ps1 updatemd5 [--client | --server] [-f]
```

| 選項 | 完整寫法 | 作用 |
| --- | --- | --- |
| `-f` | `--force` | 不詢問。 |

在 `decompile -r` 之後，或者修正了第一次編譯失敗的原始碼之後使用。

### updatenames

修改 `conf/methods.csv`、`fields.csv` 或 `params.csv` 之後，把名稱和 javadoc 重新套用到 `src/`，以及 `reobfuscate` 用的對照表。會先詢問，要輸入 `Yes` 才會繼續；MCP 9.19 把它標為不建議使用。

```powershell
.\mcp.ps1 updatenames [--client | --server] [-f]
```

| 選項 | 完整寫法 | 作用 |
| --- | --- | --- |
| `-f` | `--force` | 不詢問。 |

### cleanup

刪除 MCP 產生的東西。會先詢問，要輸入 `Yes` 才會繼續。

```powershell
.\mcp.ps1 cleanup [-f] [-d]
```

| 選項 | 完整寫法 | 作用 |
| --- | --- | --- |
| `-f` | `--force` | 不詢問。 |
| `-d` | `--distclean` | 刪除所有不在 git 內的東西，回到剛 clone 的狀態。 |

| | `cleanup` | `cleanup -d` |
| --- | --- | --- |
| `src/`、`bin/`、`temp/`、`reobf/`、`logs/` | 刪除 | 刪除 |
| 遊戲寫入 `jars/` 的東西（`stats/`、`texturepacks/`、`*.txt`、`server.log`） | 刪除 | 刪除 |
| `jars/` 內的 Minecraft 副本、伺服器 jar 和世界存檔 | **保留**，所以 `decompile` 不用加 `-w` | 刪除 |
| `lib/`、`modsrc/`、`__pycache__/` | 保留 | 刪除 |

> [!WARNING]
> 兩者都會刪除 `src/`，包括你在裏面的所有改動。請先用 `getchangedsrc` 或 git 保存。

## 工作流程

**開始時做一次**

```powershell
.\mcp.ps1 decompile -w "C:\Users\you\AppData\Roaming\.minecraft"
```

**每次修改之後**

```powershell
.\mcp.ps1 recompile
.\mcp.ps1 startclient
.\mcp.ps1 reobfuscate
```

**只處理一邊。** 在 `decompile`、`recompile` 和 `reobfuscate` 加上 `--client` 或 `--server`。只反編譯客戶端大約一分鐘。

**重新反編譯**

```powershell
.\mcp.ps1 cleanup -f
.\mcp.ps1 decompile
```

## 資料夾

| 路徑 | 內容 | 在 git 內 |
| --- | --- | --- |
| `mcp.ps1` | 入口 | 是 |
| `runtime/mcp/` | MCP 本身（Python） | 是 |
| `runtime/bin/` | Vineflower、SpecialSource、MCInjector、applydiff、astyle | 是 |
| `conf/` | 對照表、CSV 名稱、MCInjector 資料、astyle 設定、patch | 是 |
| `jars/` | Minecraft 副本、伺服器 jar、世界存檔 | 否 |
| `src/` | 反編譯出來的原始碼 | 否 |
| `bin/` | 編譯好的 class | 否 |
| `reobf/` | `reobfuscate` 的輸出 | 否 |
| `modsrc/` | `getchangedsrc` 的輸出 | 否 |
| `lib/` | 你加入的 jar；會加入編譯和執行的 classpath | 否 |
| `temp/` | 中間檔案及未改動 class 的紀錄 | 否 |
| `logs/` | `mcp.log`（全部）、`mcperr.log`（警告和錯誤）、編譯器輸出 | 否 |

## 結束代碼

| 代碼 | 意思 |
| --- | --- |
| `0` | 完成。有些問題只是警告，例如找不到原始碼或某一邊已經反編譯過。 |
| `1` | 失敗：沒有 JDK 25、工具出錯、編譯失敗，或者詢問時沒有輸入 `Yes`。 |
| `2` | 指令或選項錯誤，例如 `unrecognized arguments`。 |
| `130` | 被 Ctrl+C 停止。 |

## 注意事項

> [!WARNING]
> 反編譯出來的原始碼和 Minecraft 的檔案屬於 Mojang，受其 EULA 約束，不要推送到公開 repo。`.gitignore` 已經排除 `jars/`、`src/`、`bin/`、`temp/`、`logs/`、`reobf/`、`modsrc/` 和 `lib/`。

- **`reobfuscate` 和 `getchangedsrc` 之前先執行 `recompile`**：兩者都讀取 `bin/`。
- **重新反編譯之前先執行 `cleanup`**：已經反編譯過的一邊會被略過。
- **原始碼的樣子和 MCP 9.19 不同。** Vineflower 有自己的寫法，所以基於 MCP 9.19 的教學不會逐行對得上。
- **class 是 Java 25**（class 版本 69）。`reobfuscate` 的輸出只能在 Java 25 或以上執行，不能在官方啟動器為 1.8.9 使用的 Java 8 上執行。
- **尚未驗證**：未經修改的 1.8.9 客戶端（LWJGL 2）能否在 JDK 25 上啟動。移植到 LWJGL 3.4 和新版函式庫的客戶端可以啟動並玩單人世界。

## 支援

Bug 和功能建議請提交到 [GitHub Issues](https://github.com/ShingWong08/MCP-919/issues)。指令失敗時，請附上 `logs/mcperr.log` 和 `logs/mcp.log` 的最後部分。

<a href="https://star-history.com/#ShingWong08/MCP-919&Date">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=ShingWong08/MCP-919&type=Date&theme=dark">
    <img alt="Star history" src="https://api.star-history.com/svg?repos=ShingWong08/MCP-919&type=Date" width="640">
  </picture>
</a>

## 授權

MCP-919 以 [GNU General Public License v3.0](LICENSE) 發佈。Minecraft 屬於 Mojang Studios，這個 repo 不包含它的任何程式碼或檔案。`runtime/bin` 內的工具是第三方程式，各有自己的授權。
