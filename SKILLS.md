# MCP-919 技能手冊

MCP 9.19（Minecraft Coder Pack）的重寫版，用來把 Minecraft 1.8.9 反編譯成可修改的 Java 原始碼，修改後再編譯、混淆回遊戲可用的 class。

- 執行環境：Windows、PowerShell、Python 3.14 或以上（實測 3.15.2）、JDK 25 或以上（實測 OpenJDK 25.0.5）。
- 輸出的 class 一律是 Java 8 格式（class version 52），與原版遊戲相同。
- 反編譯器：Vineflower 1.12.0（取代原版的 2015 年 Fernflower）。

---

## 1. 環境需求

| 項目 | 要求 | 說明 |
|---|---|---|
| Python | 3.14 或以上 | 用到 `concurrent.futures.InterpreterPoolExecutor`。版本太舊時 `runtime/main.py` 會直接提示 |
| JDK | 25 或以上，須有 `javac` 和 `lib/ct.sym` | 先找 `JAVA_HOME`，再找 PATH 上的 `javac`。版本從 JDK 的 `release` 檔讀取 |
| Minecraft 1.8.9 | 官方 client jar、`1.8.9.json`、`libraries`；server jar 可選 | 來自正版 launcher 的 `.minecraft`，或任何結構相同的資料夾（用 `-w` 指定） |
| 第三方套件 | 不需要 | 只用 Python 標準庫；所有工具都在 `runtime/bin` |

server jar 放在 `jars/minecraft_server.1.8.9.jar` 或 `jars/minecraft_server.jar`。

---

## 2. 快速開始

```powershell
.\mcp.ps1 decompile -w "C:\Users\Shing8981\Documents\PortableMinecraft-1.8.9\Minecraft"
```

完成後：
- client 原始碼在 `src/minecraft`，server 原始碼在 `src/minecraft_server`。
- 已經編譯好一次，結果在 `bin/`，並記下每個 class 的 MD5 作為「未修改」基準。

所有指令也可以用 `python runtime\main.py <指令>` 執行。在 PowerShell 打 `.\mcp.ps1 ` 後按 Tab 可補全指令名，任何指令加 `-h` 會列出選項。

---

## 3. 指令一覽

| 指令 | 作用 | 選項 |
|---|---|---|
| `decompile` | 由 jar 產生 `src`：改名 → 加 exception/參數名 → 反編譯 → 修正 → 打 patch → 整理 → 排版 → javadoc 與 MCP 名稱 → 第一次編譯 | `-w <路徑>` 指定 `.minecraft`（預設 `%APPDATA%\.minecraft`）<br>`--nocopy` 不從 launcher 複製<br>`-r` 不編譯<br>`-d` 不加 javadoc<br>`-a` 不整理、不排版<br>`-n` 保留 srg 名（也不加 javadoc）<br>`-g` 刪除泛型資訊；`-l` 刪除區域變數表（要配合 `-g`）<br>`-o` 只打 patch 和去註解 |
| `recompile` | 把 `src` 編譯到 `bin` | |
| `startclient` | 用 `bin` 啟動遊戲 client（工作資料夾是 `jars/`，世界存檔在 `jars/saves`） | |
| `startserver` | 用 `bin` 啟動 server，console 可輸入 `stop` 等指令 | |
| `reobfuscate` | 找出改過的 class，轉回混淆名，輸出到 `reobf/` | `-a` 連未改過的也輸出<br>`--srgnames` 輸出 srg 名（給 Forge） |
| `getchangedsrc` | 把改過的原始碼複製到 `modsrc/` | |
| `updatemd5` | 重新編譯，並把目前所有 class 當作新的「未修改」基準 | `-f` 不詢問 |
| `updatenames` | 改了 `conf/*.csv` 之後，重新套用名稱和 javadoc | `-f` 不詢問 |
| `reformat` | 重新整理和排版 `src` | |
| `cleanup` | 刪除 MCP 產生的資料夾（`temp`、`src`、`bin`、`reobf`、`logs`、遊戲寫入 `jars` 的 `stats` 等），保留 `jars` 內的 Minecraft 副本，之後 `decompile` 不用再加 `-w` | `-f` 不詢問<br>`-d` 還原到剛 clone 的狀態：連整個 `jars`（Minecraft 副本、server jar、世界存檔）、`lib`、`modsrc` 和 `__pycache__` 都刪，只剩 git 內的檔案 |

除 `startclient`、`startserver`、`cleanup` 外，所有指令都可加 `--client` 或 `--server`，只處理一邊。

---

## 4. 日常流程

1. `decompile`：每個工作區只做一次。
2. 修改 `src/minecraft` 或 `src/minecraft_server` 的代碼。
3. `recompile`：編譯。
4. `startclient` 或 `startserver`：測試。
5. `reobfuscate`：輸出改過的 class（混淆名）到 `reobf/`，用來放入遊戲 jar。
   - **注意**：`reobfuscate` 只讀已編譯的 `bin`，所以要先 `recompile`。
   - 被改動的 class 的 inner class（例如 `b$1.class`）也會一併輸出，這是正常的。
6. `getchangedsrc`：需要時把改過的原始碼抽出到 `modsrc/`。
7. 發佈一版之後，可用 `updatemd5` 把目前狀態當作新基準。

想重新反編譯：先 `cleanup -f`，再 `decompile`（已反編譯過的一邊會被跳過）。

---

## 5. `decompile` 的每一步

| 步驟 | 工具 | 產物 |
|---|---|---|
| 1. 複製 Minecraft | Python | `jars/versions/1.8.9/`、`jars/libraries/`、natives、`jars/assets/`（assets 盡量用 hard link，不佔額外空間） |
| 2. 檢查 jar 的 MD5 | Python | 只會警告，不會停止（見第 11 節） |
| 3. 混淆名 → srg 名 | SpecialSource | `temp/<side>_rg.jar` |
| 4. 加 exception、參數名、區域變數表 | MCInjector + `conf/joined.exc` | `temp/<side>_exc.jar`、`temp/<side>_meta.log` |
| 5. 反編譯 | Vineflower（上下文：Java 8 API、client libraries、jar 內附的 library） | `temp/<side>_vf/` |
| 6. 寫出並修正 | Python（`vineflowerfix`） | `src/<side>`：抽象方法參數 `varN` 改成 `p_<編號>_<N>_`、去行尾空白、壓縮空行 |
| 7. 打 patch | applydiff（GNU patch 2.5.4）+ `conf/patches/*_vf` | 失敗的 hunk 會報告，並在檔案旁存 reject |
| 8. 去註解、整理、GL 常數 | Python（多個子直譯器並行） | |
| 9. 排版 | astyle 2.02.1 + `conf/astyle.cfg`（每批 64 檔，並行） | |
| 10. javadoc 與改名 | Python + `conf/methods.csv`、`fields.csv`、`params.csv` | `func_xxx` → MCP 名 |
| 11. 第一次編譯與 MD5 | javac `--release 8` | `bin/`、`temp/<side>.md5` |

client 和 server 兩邊同時進行；Vineflower 同一時間只跑一個（每次用盡所有 CPU 核心，兩個同時跑可能令 8 GB RAM 的電腦用到 swap）。

---

## 6. 檔案與資料夾

### Repo 內容（要保留）

| 路徑 | 內容 |
|---|---|
| `mcp.ps1` | 唯一入口，呼叫 `python runtime\main.py` |
| `runtime/main.py` | 檢查 Python 版本，然後執行 `mcp.cli` |
| `runtime/mcp/` | MCP 本身，41 個 Python 檔（見下表） |
| `runtime/bin/` | `vineflower.jar`、`specialsource.jar`、`mcinjector.jar`、`applydiff.exe`、`astyle.exe` |
| `conf/joined.srg`、`joined.exc` | 名稱對照表、exception 與參數資料 |
| `conf/methods.csv`、`fields.csv`、`params.csv` | MCP 名稱與 javadoc |
| `conf/astyle.cfg` | 排版設定（astyle 2.02.1 格式） |
| `conf/patches/minecraft_vf/`（11 個）、`minecraft_server_vf/`（4 個） | 令 Vineflower 輸出可以編譯的 patch |
| `conf/patches/Start.java` | `startclient` 用的啟動類別 |
| `CLAUDE.md` | 給 Claude 的專案規則 |

### `runtime/mcp/` 模組

| 位置 | 內容 |
|---|---|
| `cli.py` | 指令與選項定義 |
| `settings.py` | 版本、資料夾、共用常數 |
| `sides.py` | client / server 各自的路徑（`Side`） |
| `md5s.py`、`srg.py` | class MD5 比對；reobfuscate 用的 srg 對照 |
| `console.py`、`errors.py`、`files.py` | log、錯誤類型、刪除資料夾 |
| `commands/` | 每個指令一個檔 |
| `tools/` | 每個外部工具一個檔：`vineflower`、`specialsource`、`mcinjector`、`applydiff`、`astyle`、`javac`、`jdk`、`process` |
| `text/` | 每種文字修正一個檔：`vineflowerfix`、`comments`、`cleanup`、`opengl` + `glconstants`、`javadoc`、`names`、`whitespace`，以及並行執行的 `passes` |
| `minecraft/` | 從 launcher 複製 jar、libraries、assets |

### MCP 產生的資料夾

| 路徑 | 內容 | 可否刪除 |
|---|---|---|
| `src/` | 你的原始碼 | 不可（`cleanup` 會刪） |
| `bin/` | 編譯結果 | 可，`recompile` 會重建 |
| `jars/` | Minecraft 副本、世界存檔 | 不可，編譯和啟動遊戲都要用 |
| `temp/<side>.md5`、`*_ro_cls.srg`、`*_meta.log` 等 | 判斷哪些 class 改過、reobfuscate 用的對照 | 不可 |
| `temp/*_rg.jar`、`*_exc.jar`、`*_vf_in.jar`、`*_vf_extra.jar`、`*_vf/`、`java8_api.jar` | 只有 `decompile` 用的中間檔 | 可 |
| `logs/` | `mcp.log`（會一直變大）、編譯 log | 可 |
| `reobf/`、`modsrc/` | `reobfuscate`、`getchangedsrc` 的輸出 | 用完可刪 |
| `lib/` | 自己加的 library，會加入編譯和執行的 classpath | 按需要 |

**不要把 `jars/`、`src/`、`bin/`、`temp/`、`logs/`、`reobf/`、`modsrc/` 或 Minecraft 檔案 commit 到 git**：裏面是 Minecraft 的代碼，Mojang EULA 不准公開發佈。repo 的 `.gitignore` 已經忽略這些資料夾、`lib/` 和 `__pycache__/`（`/bin/` 只指根目錄，不影響 `runtime/bin`）。

---

## 7. 工具版本

| 工具 | 版本 | 備註 |
|---|---|---|
| Vineflower | 1.12.0（Maven Central `org.vineflower:vineflower`） | SHA-256 `1dfcfe974395734fa467ce620661c7623d05ba83670de0529b1fbd63ff548b9d`。選項與原版 MCP 相同：`-din=1 -rbr=1 -dgs=1 -asc=1 -rsy=1 -iec=1 -jvn=1 -log=WARN` |
| SpecialSource | 1.7.4-SNAPSHOT（2015） | 新版 1.11.6 未測試；這一步本身很快 |
| MCInjector | 2015 年版（jar 內沒有版本號） | 新版 3.8.0 不讀 `joined.exc`，指令也不同，換版要轉換資料 |
| applydiff | GNU patch 2.5.4 | 檔名避開 "patch"，否則 Windows 會要求管理員權限 |
| astyle | 2.02.1 | 3.x 已更改 `astyle.cfg` 用到的選項名（3.2 起不再接受），而且排版結果可能不同 |
| javac | JDK 25，`--release 8` | |

---

## 8. 性能（實測）

測試機：Intel i5-9300H（4 核 8 線程）、7.8 GB RAM、Windows 11、Python 3.15.2、OpenJDK 25.0.5。

| 項目 | 舊 | 新 | 測試條件 |
|---|---|---|---|
| 完整 `decompile`（client + server，含第一次編譯） | 158.2 秒（Fernflower） | **99.4 秒**（Vineflower） | 真 1.8.9，各量一次 |
| 反編譯器單獨：client | 49.1 秒（Fernflower） | 36.5 秒（Vineflower，全部核心） | 真 1.8.9；Vineflower 單核是 53.6 秒 |
| 反編譯器單獨：server | 32.5 秒 | 28.2 秒 | 真 1.8.9 |
| Python 文字修正 | 103–105 秒（Python 2.7） | 3.5–3.8 秒 | 1,716 個檔的測試資料，約快 28 倍 |
| astyle 排版 | 10.0–11.3 秒（單一程序） | 4.2–4.9 秒（並行） | 1,716 個檔的測試資料，輸出逐 byte 相同 |
| 打 patch | 約 3.1 秒 | 約 0.5 秒 | 舊 88 個 Fernflower patch |
| `recompile`（兩邊） | — | 約 21 秒 | 真 1.8.9 |
| `reobfuscate`（兩邊） | — | 約 7 秒 | 真 1.8.9 |

另外：直接在已開啟的 PowerShell 執行 `.\mcp.ps1` 幾乎沒有額外時間（0.27 秒對 `python` 直接執行的 0.26 秒）；如果另開一個新的 `powershell.exe`，每次多約 0.2 秒。

---

## 9. 與原版 MCP 9.19 的分別

- **入口**：11 個 `.bat` 換成一個 `mcp.ps1`。`reobfuscate_srg.bat` 變成 `reobfuscate --srgnames`。
- **Python**：Python 2.7 換成 3.14+；單一的大檔案拆成 41 個小模組；文字修正改為多核心並行。
- **JDK 25 支援**：
  - 反編譯器需要 JDK 的 class 作上下文。JDK 9 起沒有 `rt.jar` / `sun.boot.class.path`，所以 MCP 會從 JDK 的 `lib/ct.sym` 抽出 Java 8 API，寫成 `temp/java8_api.jar` 傳給反編譯器。舊 Fernflower 沒有這一步時，真 1.8.9 出現 client 9 個、server 7 個編譯錯誤和 1 個 patch 失敗。現在的 Vineflower patch 也是在有這個上下文的條件下製作的。
  - 遊戲啟動加上 `--enable-native-access=ALL-UNNAMED` 和 `--sun-misc-unsafe-memory-access=allow`。
  - 已移除 JDK 25 不再支援的 `-Xincgc`；原版的 `startclient` 在 JDK 25 上會因此失敗。
- **反編譯器**：Fernflower（2015）換成 Vineflower 1.12.0：
  - patch 由 88 個減到 15 個，大多只是補型別 cast 或 import；`ChunkProviderGenerate` 把兩個未使用、被寫成 `int flag = false` 的變數改為 `= 0`。
  - 編譯出來的 class 與 Fernflower 版本結構完全相同（client 2,496 個、server 1,652 個 class 的欄位和方法簽名一致）；11 個 constructor 的存取權限與原版遊戲一致，Fernflower 版反而不一致。
  - 原始碼寫法與原版 MCP 不同（例如 `@Override`、`<>`、`for (`），網上基於 MCP 9.19 的教學代碼行數和寫法會對不上。
- **已移除**：Mac / Linux 支援、`updateids`、`updatemcp`（舊的網上更新服務）、`startclient` 兩個原本已失效的選項。

---

## 10. 維護：換 Vineflower 版本或重新製作 patch

patch 是針對「Vineflower 輸出經 `vineflowerfix` 處理後」的文字製作的（第 5 節步驟 6 之後、步驟 7 之前）。

1. 把新的 `vineflower.jar` 放入 `runtime/bin`，備份並清空 `conf/patches/minecraft_vf` 和 `minecraft_server_vf`。
2. `.\mcp.ps1 cleanup -f`，然後 `.\mcp.ps1 decompile -o`（只打 patch，不整理、不改名、不編譯）。
3. 由 `temp/<side>_vf` 產生「修改前」的文字（在 repo 根目錄執行）：

   ```python
   import sys
   from pathlib import Path
   sys.path.insert(0, "runtime")
   from mcp.text.passes import readSource, writeSource
   from mcp.text.vineflowerfix import fixVineflower

   for side in ("client", "server"):
       source = Path("temp") / f"{side}_vf"
       for eachFile in source.rglob("*.java"):
           target = Path("prepatch") / side / eachFile.relative_to(source)
           target.parent.mkdir(parents = True, exist_ok = True)
           writeSource(target, fixVineflower(readSource(eachFile)))
   ```

4. `.\mcp.ps1 recompile`，按錯誤在 `src` 裏修正（此時仍是 srg 名，例如 `func_179319_b`），直到編譯成功。可以參考別的版本在同一位置怎樣寫才能編譯。
5. 每個改過的檔產生一個 patch，放入 `conf/patches/<folder>_vf/`：
   - 檔名：`net.minecraft.util.Cartesian.java.patch`（路徑的 `/` 換成 `.`）。
   - 內容是 `prepatch` 對比 `src` 的 unified diff，3 行上下文，Windows 換行（CRLF），開頭三行：

     ```
     diff -r -U 3 minecraft\net\minecraft\util\Cartesian.java minecraft_patched\net\minecraft\util\Cartesian.java
     --- minecraft\net\minecraft\util\Cartesian.java
     +++ minecraft_patched\net\minecraft\util\Cartesian.java
     ```

     server 用 `minecraft_server\...` 和 `minecraft_server_patched\...`。Python 的 `difflib.unified_diff(original.split("\n"), fixed.split("\n"), n = 3, lineterm = "")` 去掉頭兩行後，接在這三行後面即可。
6. `cleanup -f` 再完整 `decompile`，確認沒有 `Patch failed`，而且兩邊都編譯成功。

---

## 11. 驗證狀態

**已用真 Minecraft 1.8.9 驗證**
- `decompile`：所有 patch 都打得進，client 和 server 都編譯成功。
- `recompile`、`reobfuscate`：修改 `CrashReport` 後，正確輸出 `b.class` 和它的 inner class，Java 8 格式。
- `cleanup -f`：保留 `jars/` 內的 Minecraft 副本。
- `cleanup -f -d`：只剩 git 內的檔案（用測試資料夾驗證，包括 `__pycache__`）；不答 Yes 時甚麼都不刪。
- Vineflower 版與 Fernflower 版的 class 結構比對（見第 9 節）。

**只用測試資料驗證過**
- `getchangedsrc`、`updatemd5`、`updatenames`、`reformat`、各種錯誤情況（不答 Yes、沒有 JDK 25、`-w` 路徑錯誤等）。
- `startclient`、`startserver` 的啟動流程（用了假的 LWJGL）。

**未驗證**
- `startclient` 能否在 JDK 25 上真正開啟遊戲（LWJGL 2）。
- 反編譯後的代碼在遊戲中的行為是否與原版完全一致（目前只確認能編譯、結構一致）。
- Python 3.14（只測過 3.15.2）。

---

## 12. 已知問題與注意事項

- **"Modified jar detected" 警告**：MCP 9.19 記錄的 MD5 與現在 Mojang 官方的 jar 不同，但 jar 的 SHA1 與官方記錄一致，patch 也全部打得進。這只是警告。
- **`lvt_` 變數名**：Vineflower 留下 17 個 `lvt_5_1_` 之類的變數名，不影響編譯。
- **`reobfuscate` 前要 `recompile`**：它只看 `bin`。
- **重新反編譯前要 `cleanup`**：已反編譯的一邊會被跳過。
- **世界存檔**：在 `jars/saves`；`cleanup -d` 會連同整個 `jars` 刪除，包括你自己放入的 server jar。
- **Minecraft 檔案不可公開**：見第 6 節。

---

## 13. 修改 `runtime/` 時的代碼規範

- 允許 Python 的一行寫法（條件運算式、comprehension），見 `CLAUDE.md`。
- 函式和變數用 camelCase，class 用 PascalCase，常數用 UPPER_SNAKE；迴圈項目命名為 `eachX`；不用 `i`、`tmp` 之類的名稱。
- 每個函式都有 docstring：一行說明，然後 `Parameters`（`Mandatory` / `Optional` / `Default`）、`Returns`、`Raises`。
- 函式簽名先列必填參數，空一行，再列有預設值的參數；呼叫時寫 `name = value`。
- 常數放在檔案頂部，註解說明為甚麼是這個值；每行約 92 字元以內。
- 每個外部程式呼叫都有 timeout；失敗要拋出清楚的錯誤，不可吞掉。
