# MCP-919 技能手冊

MCP 9.19（Minecraft Coder Pack）的重寫版，用來把 Minecraft 1.8.9 反編譯成可修改的 Java 原始碼，修改後再編譯、混淆回遊戲可用的 class。

- 執行環境：Windows、PowerShell、Python 3.14 或以上（實測 3.15.2）、JDK 25 或以上（實測 OpenJDK 25.0.5）。
- 輸出的 class 目標版本已由 Java 8 改為 Java 25（`--release 25`），以配合升級至 2026 年最新版的 client 依賴（Authlib 10.0.77、LWJGL 3.4.3 等）。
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

所有指令也可以用 `python runtime\main.py <指令>` 執行。在 PowerShell 打 `.\mcp.ps1 ` 後按 Tab 可補全指令名。`.\mcp.ps1 -h` 會列出全部指令、每個指令的說明、所有選項和例子；`.\mcp.ps1 <指令> -h` 只列出該指令。

**選單**：在 PowerShell 視窗直接執行 `.\mcp.ps1`（不帶任何指令），會打開用方向鍵操作的選單。

- 第一頁列出全部指令：`↑` `↓`（或 `Home` / `End`）選擇，下方顯示該指令的完整說明；`Enter` 進入；`Esc` 離開。
- 第二頁列出該指令的選項：`Space` 勾選或取消；要輸入值的選項（`-w PATH`）勾選時會問你。最上一行「Run」顯示完整的指令，在它上面按 `Enter` 執行。沒有選項的指令（`startclient`、`startserver`）會直接執行。
- 指令完成後顯示 exit code，按任意鍵回到選單，`Esc` 離開。
- 選單的指令和選項來自 `runtime\main.py --describe`（隱藏選項，輸出 JSON），所以永遠和 `cli.py` 一致，不用在 `mcp.ps1` 另外維護。
- 帶了任何參數（指令、`-h`、`--version`），或者輸入被重新導向（例如在腳本中執行）時，不會打開選單，行為和以前一樣。

---

## 3. 指令一覽

| 指令 | 作用 | 選項 |
|---|---|---|
| `decompile` | 由 jar 產生 `src`：改名 → 加 exception/參數名 → 反編譯 → 修正 → 打 patch → 整理 → 排版 → javadoc 與 MCP 名稱 → 區域變數改名 → 第一次編譯 | `-w <路徑>` 指定 `.minecraft`（預設 `%APPDATA%\.minecraft`）<br>`--nocopy` 不從 launcher 複製<br>`-r` 不編譯<br>`-d` 不加 javadoc<br>`-a` 不整理、不排版<br>`-n` 保留 srg 名和 Vineflower 的 `i`、`d0`、`itemstack`（也不加 javadoc）<br>`-g` 刪除泛型資訊；`-l` 刪除區域變數表（要配合 `-g`）<br>`-o` 只打 patch 和去註解 |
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
| 1. 複製 Minecraft | Python | `jars/versions/1.8.9/`、`jars/libraries/`、natives、`jars/assets/objects/`（依索引轉成有意義路徑並盡量用 hard link，不佔額外空間，略過已移除的 `realms/`、重複的頂層 `icons/` 及 `.icns`） |
| 2. 檢查 jar 的 MD5 | Python | 只會警告，不會停止（見第 11 節） |
| 3. 混淆名 → srg 名 | SpecialSource 1.11.6 | `temp/<side>_rg.jar` |
| 4. 加 exception、參數名、存取權限 | MCInjector 3.8.0 + `conf/exceptions.txt`、`constructors.txt`、`access.txt` | `temp/<side>_exc.jar` |
| 4b. 列出 access$ 方法 | Python（`mcp.accessors`，讀 class 檔） | `temp/<side>_meta.log`，之後 reobfuscate 用來對照 |
| 5. 反編譯 | Vineflower（上下文：Java 8 API、client libraries、jar 內附的 library） | `temp/<side>_vf/` |
| 6. 寫出並修正 | Python（`vineflowerfix`） | `src/<side>`：抽象方法參數 `varN` 改成 `p_<編號>_<N>_`、去行尾空白、壓縮空行 |
| 7. 打 patch | applydiff（GNU patch 2.5.4）+ `conf/patches/*_vf` | 失敗的 hunk 會報告，並在檔案旁存 reject |
| 8. 去註解、整理、GL 常數 | Python（多個子直譯器並行） | |
| 9. 排版 | astyle 3.6.29 + `conf/astyle.cfg`（每批 64 檔，並行） | |
| 10. javadoc 與改名 | Python + `conf/methods.csv`、`fields.csv`、`params.csv` | `func_xxx` → MCP 名 |
| 10b. 區域變數改名 | `RenameLocals.java`（JDK 內建的 javac API） | `i`、`d0`、`flag`、`itemstack`、`p_xxx_1_` → 有意思的名字（見下） |
| 11. 第一次編譯與 MD5 | javac `--release 25` | `bin/`、`temp/<side>.md5` |

client 和 server 兩邊同時進行；Vineflower 同一時間只跑一個（每次用盡所有 CPU 核心，兩個同時跑可能令 8 GB RAM 的電腦用到 swap）。

**區域變數改名（10b）**：javac 先讀入並分析整個原始碼樹，每個變數和它的每個引用都由 javac 判定，不靠文字比對。

- 只改 Vineflower 自動起的名字：`i`、`j`、`d0`、`f1`、`s`、`flag`、`itemstack`、`aint`，以及沒有名字的參數 `p_xxx_1_` 和 `lvt_`。CSV 給了名字的參數不變。
- 新名字按以下次序取第一個可用的：
  1. for 迴圈計數器：`index`。
  2. 初始值：`getCurrentItem()` → `currentItem`、`this.posX` → `posX`、`list.size()` → `size`；`isWet()` 給 boolean 變數 `isWet`。getter 名在 With、Within、Without、From、For、By、Excluding、Including 前截斷：`getEntitiesWithinAABBExcludingEntity` → `entities`。
  3. 用途，只用於基本型別和 String：第一次傳給哪個參數，例如 `setPosition(d0, d1, d2)` → `x`、`y`、`z`，或者賦值給哪個 field，例如 `this.motionX = d3` → `motionX`。`MathHelper` 和 `java.*` 的參數名不用，因為 `abs_max(x, y)` 這類名字只表示位置。
  4. 型別：`IBlockState` → `blockState`、`EnumFacing` → `facing`、`NBTTagCompound` → `nbtTagCompound`、`ItemStack[]` → `itemStacks`。
- 參數只用型別，基本型別參數則用用途。
- 新名字不可以和同一個方法內出現過的任何名字相同，包括巢狀和匿名類別的所有 field（連繼承的）。撞名時加 `2`、`3`。
- 推斷不到的保留原名，例如 `double d5 = this.posX - this.chasingPosX`。
- 不會從 `field_`、`func_`、`p_` 這類 srg 名推導名字；否則 `this.field_175092_e` 會令區域變數叫 `field_175092_e2`。
- 原始碼必須能編譯，否則甚麼都不改，並列出 javac 錯誤。

**人手名字表 `conf/variables.csv`**：讀代碼後起的參數和區域變數名，由改名器優先套用。

- 格式：`variable,name`。`variable` 有兩種寫法：
  - 參數：它的 srg 名，例如 `p_180633_1_`。全遊戲唯一。
  - 區域變數：`class 方法名(descriptor) Vineflower原名#序號`，例如 `net/minecraft/entity/Entity moveEntity(DDD)V d5#1`。初始化區塊寫 `<clinit>` 或 `<init>{}`，field 的初始值寫 `=field名`。
- 內容：讀代碼後起的 8,577 個名字（見第 9 節）。
- 表內的名字先套用並預留，自動命名不會搶先佔用。如果名字不合法，或者和方法內其他名字撞車，就改用自動命名，並在 `logs/mcp.log` 留一行 `warning:`（現在 0 個）。
- 同一個方法內，多個參數用同一個 srg 名時（例如一個 field 初始值內兩個匿名類別 override 同一個方法），它們本來就同名，所以可以用同一個新名字。
- javac 為匿名類別自動產生的建構子參數不在原始碼內，一律跳過。
- 每次 `decompile` 都會把所有候選變數寫到 `temp/<side>_variables.tsv`：檔案、行號、key、種類、原名、新名、來源。要人手命名時，在這裏找 key。
- 方法本身改了名（`methods.csv`）的話，key 裏的方法名也要跟着改。

---

## 6. 檔案與資料夾

### Repo 內容（要保留）

| 路徑 | 內容 |
|---|---|
| `mcp.ps1` | 唯一入口，呼叫 `python runtime\main.py`；不帶指令時打開選單（見第 2 節）。只用 ASCII 字元，Windows PowerShell 5.1 和 PowerShell 7 都能讀 |
| `runtime/main.py` | 檢查 Python 版本，然後執行 `mcp.cli` |
| `runtime/mcp/` | MCP 本身，43 個 Python 檔和 1 個 Java 檔（見下表） |
| `runtime/bin/` | `vineflower.jar`、`specialsource.jar`、`mcinjector.jar`、`applydiff.exe`、`astyle.exe` |
| `conf/joined.srg` | 名稱對照表（混淆名 ↔ srg 名） |
| `conf/exceptions.txt`、`constructors.txt`、`access.txt` | MCInjector 3.8 的資料：方法要宣告的 exception（895 條）、constructor 參數編號（1,946 個）、改為 public 的方法（2 個）。由 MCP 9.19 的 `joined.exc` 轉換而來 |
| `conf/methods.csv`、`fields.csv`、`params.csv` | MCP 名稱與 javadoc。原本是 MCP 9.19 的名稱；另外從較新的 MCP snapshot 補上 1.8.9 沒有名字的 field 650 個、method 537 個、參數 1,573 個；再讀代碼補上 field 225 個、method 312 個，附一句說明作 javadoc。新增的行 `side` 欄都是 `2`（見第 9 節） |
| `conf/variables.csv` | 讀代碼後起的參數和區域變數名，8,577 個，由 `RenameLocals` 套用（見第 5 節） |
| `conf/astyle.cfg` | 排版設定（astyle 3.x 的選項名） |
| `conf/patches/minecraft_vf/`（11 個）、`minecraft_server_vf/`（4 個） | 令 Vineflower 輸出可以編譯的 patch |
| `conf/patches/Start.java` | `startclient` 用的啟動類別 |
| `CLAUDE.md` | 給 Claude 的專案規則 |

### `runtime/mcp/` 模組

| 位置 | 內容 |
|---|---|
| `cli.py` | 指令與選項定義；隱藏選項 `--describe` 把它們輸出成 JSON，給 `mcp.ps1` 的選單用 |
| `settings.py` | 版本、資料夾、共用常數 |
| `sides.py` | client / server 各自的路徑（`Side`） |
| `md5s.py`、`srg.py` | class MD5 比對；reobfuscate 用的 srg 對照 |
| `accessors.py` | 讀 class 檔，列出 access$ 方法（MCInjector 3.8 已不再記錄），給 reobfuscate 對照 |
| `console.py` | 所有螢幕輸出。其他模組只呼叫 `title`、`heading`、`step`、`done`、`skip`、`warn`、`fail`、`detail`，不自己決定外觀；console 顯示顏色和圖示（遇到 `NO_COLOR`、輸出被導向或舊 console 時自動變回純文字），`logs/` 內是純文字 `時間  等級  [side] 訊息`。訊息要說清楚發生什麼，需要處理時用 `hint` 說下一步 |
| `errors.py`、`files.py` | 錯誤類型、刪除資料夾 |
| `commands/` | 每個指令一個檔 |
| `tools/` | 每個外部工具一個檔：`vineflower`、`specialsource`、`mcinjector`、`applydiff`、`astyle`、`javac`、`jdk`、`process`、`renamelocals`。`RenameLocals.java` 是區域變數改名器，用 `java RenameLocals.java` 直接執行（JDK 的 source launcher，不用先編譯） |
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
| SpecialSource | 1.11.6（Maven Central `net.md-5:SpecialSource`，shaded 版） | 最新版。SHA-1 `00fc68255c887ea9232ad872d59a4504e5d94181` |
| MCInjector | 3.8.0（Forge Maven `de.oceanlabs.mcp:mcinjector`，fatjar） | 最新版。SHA-1 `dcb4b1f854a09670fbb9b01f99bc0578be4fcddc`。不再讀 `joined.exc`（已拆成 `conf` 的三個檔），也不再記錄 access$ 方法（改由 `mcp.accessors` 讀 class 檔） |
| applydiff | GNU patch 2.5.4 | 刻意保留。檔名避開 "patch"，否則 Windows 會要求管理員權限 |
| astyle | 3.6.29（SourceForge，Windows x64） | 最新版。MD5 `3bd85b5a5deb31aadb70095fddfd231e`。`astyle.cfg` 已改用 3.x 的選項名（`add-braces`、`break-closing-braces`、`max-continuation-indent`） |
| javac | JDK 25，`--release 25` | 配合 2026 年最新版 client 依賴（Authlib 10.0.77、LWJGL 3.4.3 等）。JDK 27 也可以用（MCP 接受 25 或以上），但實測令 Vineflower 慢 20–50%，見第 8 節 |
| RenameLocals | 本 repo 的 `runtime/mcp/tools/RenameLocals.java` | 用 JDK 內建的 javac API（`com.sun.source`）。要加 `--add-exports jdk.compiler/com.sun.tools.javac.tree=ALL-UNNAMED`，因為變數名在原始碼中的位置只有 javac 內部的 tree class 有 |

---

## 8. 性能（實測）

測試機：Intel i5-9300H（4 核 8 線程）、7.8 GB RAM、Windows 11、Python 3.15.2、OpenJDK 25.0.5。

| 項目 | 舊 | 新 | 測試條件 |
|---|---|---|---|
| 完整 `decompile`（client + server，含第一次編譯） | 158.2 秒（Fernflower） | 145.0–151.6 秒（含區域變數改名，量了 2 次）；不改區域變數名時 **99.4 秒**（server 先用 Vineflower）／114.0–119.6 秒（client 先用，量了 4 次） | 真 1.8.9。兩邊輪流用 Vineflower，誰先輪到由前面的步驟誰先做完決定。client 先的話，它的 javac 和改名器會和 server 的 Vineflower 爭 CPU（client 編譯由約 13 秒變 44 秒）。改名器單獨跑每邊約 10 秒，但因為爭 CPU，同一部電腦同一天比較，整體多了 31–38 秒（114.0 → 145.0–151.6 秒） |
| 反編譯器單獨：client | 49.1 秒（Fernflower） | 36.5 秒（Vineflower，全部核心） | 真 1.8.9；Vineflower 單核是 53.6 秒 |
| 反編譯器單獨：server | 32.5 秒 | 28.2 秒 | 真 1.8.9 |
| Python 文字修正 | 103–105 秒（Python 2.7） | 3.5–3.8 秒 | 1,716 個檔的測試資料，約快 28 倍 |
| astyle 排版 | 10.0–11.3 秒（單一程序） | 4.2–4.9 秒（並行） | 1,716 個檔的測試資料，輸出逐 byte 相同 |
| 打 patch | 約 3.1 秒 | 約 0.5 秒 | 舊 88 個 Fernflower patch |
| `recompile`（兩邊） | — | 約 21 秒 | 真 1.8.9 |
| `reobfuscate`（兩邊） | — | 約 7 秒 | 真 1.8.9 |

**每一步的時間**（真 1.8.9，兩邊逐一執行，不互相爭 CPU；同一測試前後可相差 15–30%）

| 步驟 | client | server | 換最新版的影響 |
|---|---|---|---|
| SpecialSource | 4.0–5.0 秒 | 5.2–5.3 秒 | 1.11.6：4.5 / 5.1 秒，沒有分別；最後的 source 和 class 與 1.7.4 相同 |
| MCInjector | 3.5–3.6 秒 | 3.1 秒 | 3.8.0：3.5 / 3.5 秒，沒有分別；之後的輸出有變，但 patch 全部打得進 |
| Vineflower | 31.6–32.4 秒 | 22.9–23.9 秒 | — |
| 寫出、整理、改名 | 1.8–2.3 秒 | 1.4–1.7 秒 | — |
| 打 patch | 0.04 秒 | 0.04 秒 | Python 版 0.01 秒，結果相同（未採用，保留 applydiff） |
| astyle | 1.1 秒 | 0.8 秒 | 3.6.29：1.6 / 1.0 秒，排版有變 |
| 區域變數改名（RenameLocals） | 9.7 秒 | 10.9 秒 | 新步驟。與另一邊的 Vineflower 同時跑時 21–38 秒 |
| javac | 13.0–13.5 秒 | 10.1–11.2 秒 | — |

**JDK 27**（Temurin 27.0.1.1）：輸出完全相同，但 Vineflower 明顯變慢（client 45.4–47.2 秒、server 28.1–36.0 秒），javac 慢約 8%，所以繼續用 JDK 25。

另外：直接在已開啟的 PowerShell 執行 `.\mcp.ps1` 幾乎沒有額外時間（0.27 秒對 `python` 直接執行的 0.26 秒）；如果另開一個新的 `powershell.exe`，每次多約 0.2 秒。

---

## 9. 與原版 MCP 9.19 的分別

- **入口**：11 個 `.bat` 換成一個 `mcp.ps1`。`reobfuscate_srg.bat` 變成 `reobfuscate --srgnames`。
- **Python**：Python 2.7 換成 3.14+；單一的大檔案拆成 43 個小模組；文字修正改為多核心並行。
- **工具全部換最新版**（applydiff 除外）：SpecialSource 1.11.6、MCInjector 3.8.0、astyle 3.6.29、Vineflower 1.12.0。
  - MCInjector 3.8 不再記錄 access$ 方法，改由 `mcp.accessors` 直接讀 class 檔。用舊工具的結果對比，四個 jar 的清單逐條相同（client 274 + 267 條、server 120 + 120 條）。
  - reobfuscate 配對 access$ 方法改為一對一：做同一件事的方法按編號逐個配對，每個原版方法最多用一次，結果不受清單次序影響。原版的做法同一類只會配一個，後面的會覆蓋前面的。真 1.8.9 client 正確連結由 259 個增至 262 個，兩種做法都沒有連錯；server 兩者都是 120 個全對。
- **JDK 25 支援**：
  - 反編譯器需要 JDK 的 class 作上下文。JDK 9 起沒有 `rt.jar` / `sun.boot.class.path`，所以 MCP 會從 JDK 的 `lib/ct.sym` 抽出 Java 8 API，寫成 `temp/java8_api.jar` 傳給反編譯器。舊 Fernflower 沒有這一步時，真 1.8.9 出現 client 9 個、server 7 個編譯錯誤和 1 個 patch 失敗。現在的 Vineflower patch 也是在有這個上下文的條件下製作的。
  - 遊戲啟動加上 `--enable-native-access=ALL-UNNAMED` 和 `--sun-misc-unsafe-memory-access=allow`。
  - `startclient` 同時傳遞 `-Djava.library.path` 與 `-Dorg.lwjgl.librarypath`，都指向 `jars/versions/1.8.9/1.8.9-natives/`。這個資料夾現在是空的：LWJGL 3 的 DLL 在 classpath 上的 `natives-windows` jar 內，由 LWJGL 自己解壓載入。原版 LWJGL 2 的 DLL 備份在 `1.8.9-natives.vanilla/`。
  - `libraries.py` 支援 4 段式 Maven classifier（`group:artifact:version:classifier`，例如 LWJGL 3 的 `natives-windows`），並以 `(group, artifact, classifier)` 去重。
  - 已移除 JDK 25 不再支援的 `-Xincgc`；原版的 `startclient` 在 JDK 25 上會因此失敗。
- **反編譯器**：Fernflower（2015）換成 Vineflower 1.12.0：
  - patch 由 88 個減到 15 個，大多只是補型別 cast 或 import；`ChunkProviderGenerate` 把兩個未使用、被寫成 `int flag = false` 的變數改為 `= 0`。
  - 編譯出來的 class 與 Fernflower 版本結構完全相同（client 2,496 個、server 1,652 個 class 的欄位和方法簽名一致）；11 個 constructor 的存取權限與原版遊戲一致，Fernflower 版反而不一致。
  - 原始碼寫法與原版 MCP 不同（例如 `@Override`、`<>`、`for (`），網上基於 MCP 9.19 的教學代碼行數和寫法會對不上。
- **名稱**：
  - **補名字**：從 Forge Maven 的 MCP snapshot 補上 1.8.9 沒有名字的成員，先用 `mcp_snapshot-20180814-1.12`，其次 `mcp_snapshot-20210309-1.16.5`。
    - 原理：srg 編號跨版本不變，同一個 `func_` 編號就是同一個方法。
    - 只補缺少的名字，現有名字不變，所以 `thePlayer` 不會變成 1.12 的 `player`。
    - 1.8.9 最後的 snapshot（20160301）和現有 CSV 完全相同，補不到東西。
  - **不借用的情況**：
    - 名字已被同一繼承鏈的其他成員使用：field 1 個、method 19 個。繼承鏈指所有父類、子類和子類的父類，包括 JDK 和 library。撞名可能令 `this.x` 指向另一個 field，或者無意中 override 另一個方法。
    - 匿名類別的成員：13 個。重新編譯後匿名類別的編號可能和原版不同（例如 `Bootstrap$3` 變成 `Bootstrap$11`），reobfuscate 無法對照。它們最後改由讀代碼命名，並逐個檢查編號（見下）。
    - 參數所屬方法的參數位置已改變：122 個。
  - **參數名的可靠程度**：1.8.9 和 1.12 都有名字的參數中，97% 相同（7,180 個中 6,948 個）。如果參數型別改了而位置不變，名字仍可能不準。
  - **區域變數**：由 `RenameLocals` 改名，見第 5 節步驟 10b。
  - **讀代碼起名**：自動推斷之後仍然沒有意思的名字，逐個讀代碼起名。
    - 範圍：874 個檔，分 37 批，每批由一個 Claude subagent 讀完整個檔案，按用途起名。
    - 結果：field 212 個、method 310 個（各附一句說明）、參數和區域變數 8,313 個。例如 `double d5 = this.posX - this.chasingPosX` → `chaseDeltaX`、`d2 = 10.0` → `maxChaseDistance`。
    - 第二輪：再處理 264 個名字，只讀變數所在的方法。
      - 帶數字尾的名字，例如 `block1` 到 `block8`。它們是 Vineflower 以型別起的名字；因為 `Block` 本身已是一個字，改名器保留了它們。
      - server 獨有代碼裏的 `flag`。兩邊都有的檔案，第一輪只按 client 版本派工作，所以漏了這部分。
    - 合併規則與借用名字相同：field、method 名不可和繼承鏈上其他成員相同。
    - 匿名類別的成員：最後一步才命名，共 13 個 field、2 個 method。
      - `OldServerPinger$1`、`SoundHandler$2`、`RealmsServerStatusPinger$1`、`PreYggdrasilConverter$6`：重新編譯後編號和原版相同，reobfuscate 能正確對照。
      - `Bootstrap` 的 8 個發射器行為：重新編譯後編號錯開，例如原版 `Bootstrap$3` 變成 `Bootstrap$11`，所以 reobfuscate 對不上它們的 field。這 8 個 field 命名為 `defaultBehavior`、`isSuccessful`，都是匿名類別內部自用的 private field。
    - 分歧：同一個方法或參數在不同批次得到不同名字時，保留第一個。`GuiSlot` 一族的參數則統一為 `slotLeft`、`slotTop`、`slotInnerHeight`。
    - 這些名字是由代碼推斷的，不是 Mojang 的原名。少數從未使用的變數或 field 只能起中性的名字，例如 `unusedFlag`、`firstUnused`。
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

**已用真 Minecraft 1.8.9 驗證**（用現在的工具：Vineflower 1.12.0、SpecialSource 1.11.6、MCInjector 3.8.0、astyle 3.6.29）
- `decompile`：所有 patch 都打得進，client 和 server 都編譯成功。
- `recompile`、`reobfuscate`：沒有修改時輸出 0 個 class；修改 `CrashReport` 後，正確輸出 `b.class` 和它的 7 個 inner class，Java 8 格式，大小與舊工具的結果相同；`--srgnames` 也正常。
- access$ 方法：`mcp.accessors` 的清單與 MCInjector 3.4 的記錄逐條相同；reobfuscate 的對照沒有連錯（見第 9 節）。
- 補名字和區域變數改名（第 9 節、第 5 節 10b）：
  - 方法：用 `-g:source,lines` 編譯（class 檔不含區域變數名），再用 reobfuscate 的對照表轉回 srg 名，與改名前的版本比對。
  - 結果：client 2,495 個、server 1,652 個 class 中，不同的只有兩種：
    - 行號：補到的名字附帶 javadoc，多了註解行。
    - 匿名類別保存被捕獲變數的 synthetic field `val$<變數名>`。
  - 指令、欄位和方法的引用全部相同。名字撞車原本會令一個引用指向另一個成員，這個比對可以發現這種情況。
  - 沒有修改時，`reobfuscate` 輸出 0 個 class。
- 讀代碼起名（第 9 節）：用同一方法，和完全未改名的版本比對。
  - client 292 個 class 不同：66 個只是 `val$` 名字，226 個只是行號。
  - server 134 個 class 不同：38 個只是 `val$` 名字，96 個只是行號。
  - 沒有其他分別；兩邊都編譯成功；`reobfuscate` 輸出 0 個 class。
  - 第二輪合併後再比對一次，結果相同。
  - 匿名類別成員命名後再比對：多了 `Bootstrap` 8 個匿名類別有分別，而且只是那 8 個 field 的名字（見第 12 節）；其他 class 仍然只是行號或 `val$`。`reobfuscate` 輸出 0 個 class。
- `cleanup -f`：保留 `jars/` 內的 Minecraft 副本。
- `cleanup -f -d`：只剩 git 內的檔案（用測試資料夾驗證，包括 `__pycache__`）；不答 Yes 時甚麼都不刪。
- Vineflower 版與 Fernflower 版的 class 結構比對（見第 9 節）。
- 升級依賴後的 client（見第 14 節）：`recompile --client` 0 個錯誤（約 14 秒）。`startclient` 在 OpenJDK 25.0.5 上：
  - 開出 LWJGL 3.4.3 視窗，載入資源，建立 512x512 材質圖集，OpenAL Soft 音效引擎啟動。
  - 建立新世界並進入（integrated server 經 Netty 4.2 的 local channel 連線，用 `NIL_UUID` 登入）。
  - 遊戲內：聊天、指令 Tab 補全、`/gamemode`、背包和成就、暫停時存檔。
  - log 唯一的錯誤：讀 `MC|Brand` 自訂封包的字串時 `UnsupportedOperationException: direct buffer`（遊戲沒有停）。已在 `36158b9` 修正：小測試用 direct buffer 經 `PacketBuffer` 讀回中英文字串，結果正確。`ac42992` 之後在遊戲內再進入單人世界：沒有再出現這個錯誤，指令的 Tab 補全、聊天訊息、切換遊戲模式和存檔都正常。log 只有進入世界時一次 `GL ERROR 1281: invalid value @ Post render`。之後用 debug context 加 `GL_DEBUG_OUTPUT_SYNCHRONOUS` callback（出錯時印 Java stack trace），自動開新世界，再試最大化、還原、最小化、全螢幕、細視窗同 F3，都冇重現到（NVIDIA GTX 1650 Ti，driver 516.40）。之後用戶手動玩再出現一次：開遊戲、留喺主選單一陣、經 Singleplayer 入已有世界，一秒後出錯；同一個 session 刪世界再開新世界就冇出。即係似乎只喺每次開遊戲後第一次入世界先出，而自動測試係一開主選單即刻入世界。改為喺主選單等 20 秒、開 Singleplayer 畫面、再入已有世界嘅副本，就重現到：driver 指出係 `GlStateManager.perspective` 嘅 `glFrustum`（`EntityRenderer` 第一格畫面）。原因係 `fovModifierHand` 初始值係 0，入世界第一個 tick 之前畫嘅畫面 FOV 係 0，frustum 變扁。LWJGL 2 嘅 `gluPerspective` 遇到 `sin(fov) == 0`、`aspect == 0` 或 `zNear == zFar` 就乜都唔做，移植時嘅替代品冇照做。`94de79a` 補返呢個檢查；同一個情況再試，log 顯示略過咗 3 次 `fov=0.0`，冇再出 GL 錯誤。
  - `8b3c1c0` 之前，`Keyboard.onKey` 冇將按鍵放開放入 queue，所以 WASD、Space、Shift 放手後仍然當按住，要開關 GUI 先會停。已修正，小測試確認按下同放開次序正確；未在遊戲內實際測試。

**只用測試資料驗證過**
- `getchangedsrc`、`updatemd5`、`updatenames`、`reformat`、各種錯誤情況（不答 Yes、沒有 JDK 25、`-w` 路徑錯誤等）。
- `mcp.ps1` 的選單：
  - 用模擬按鍵測試了移動、循環、勾選和取消、`Esc` 返回，以及經選單真正執行一次 `reobfuscate --client`，共 10 項全部通過。
  - 只在 Windows PowerShell 5.1 測試過。
  - 未在真正的 console 用鍵盤操作過。
- `startclient`、`startserver` 的啟動流程（用了假的 LWJGL）。

**未驗證**
- 未升級依賴的 LWJGL 2 client 能否在 JDK 25 上開啟遊戲（升級後的 LWJGL 3.4.3 client 已實測，見上）。
- 升級後的 client：多人伺服器列表和連線、正版登入（online-mode）、skin 和披風下載、音樂串流、全螢幕切換。
- 反編譯後的代碼在遊戲中的行為是否與原版完全一致（目前只確認能編譯、結構一致，以及能玩單人世界）。
- Python 3.14（只測過 3.15.2）。

---

## 12. 已知問題與注意事項

- **"Modified jar detected" 警告**：MCP 9.19 記錄的 MD5 與現在 Mojang 官方的 jar 不同，但 jar 的 SHA1 與官方記錄一致，patch 也全部打得進。這只是警告。
- **仍未有名字的**：
  - 下表是改名前（MCP 9.19 名稱、Vineflower 變數名）和現在的對比。field、method、參數以不同的名字計；區域變數以宣告計。

    | | client 改名前 | client 現在 | server 改名前 | server 現在 |
    |---|---|---|---|---|
    | `field_` | 869 | 0 | 396 | 0 |
    | `func_` | 844 | 0 | 412 | 0 |
    | `p_` | 3,776 | 0 | 2,122 | 0 |
    | `lvt_` | 17 處 | 0 | 0 | 0 |
    | 反編譯器起的 `i`、`d0`、`flag` | 10,643 | 0 | 6,461 | 0 |
    | 帶數字尾的名字（`block1`、`entity2`） | — | 0 | — | 0 |
    | 物件的 `itemstack` 式名字 | 7,015 | 1,914 | 4,854 | 1,232 |

  - 原始碼中仍有約 90 個單字母名字（client 74、server 17），例如材質座標 `u`、`v`，矩陣元素 `m00`。它們是 MCP 名稱表本身起的，改名器不會改。
  - 剩下的 `itemstack` 式名字是 `list`、`object`、`entity` 這類：型別名本身已經是名字，所以保留。
- **`reobfuscate --srgnames` 對 `Bootstrap` 8 個匿名類別 field 輸出可讀名字**：例如 `defaultBehavior`，而不是 `field_150840_b`。原因是這些匿名類別重新編譯後編號錯開，對照表對不上（見第 9 節）。它們是匿名類別內部自用的 private field，class 仍可正常運作。
- **讀代碼起的名字可能不準**：它們由代碼推斷，少數地方可能理解錯。要改的話直接改 `conf/*.csv` 或 `conf/variables.csv`，然後 `cleanup -f` 再 `decompile`。
- **借用的名字來自 1.12 和 1.16.5**：風格可能和 1.8.9 不同，同一個概念在不同 class 可能有兩種名字（例如 1.8.9 的 `thePlayer` 和 1.12 的 `player`）。
- **區域變數名和網上教學不同**：基於 MCP 9.19 的教學代碼用 `i`、`d0`、`itemstack`，這裏已經改名。
- **`updatenames` 不會改區域變數**：改名器只在 `decompile` 時跑。被它按型別或用途改名的 `p_` 參數，之後就算 CSV 加了名字，`updatenames` 也套不上。
- **`reobfuscate` 前要 `recompile`**：它只看 `bin`。
- **重新反編譯前要 `cleanup`**：已反編譯的一邊會被跳過。
- **世界存檔**：在 `jars/saves`；`cleanup -d` 會連同整個 `jars` 刪除，包括你自己放入的 server jar。
- **Minecraft 檔案不可公開**：見第 6 節。
- **class 是 Java 25 格式**（class version 69）：`reobfuscate` 的輸出只能在 Java 25 或以上執行，不能放回官方 launcher 用 Java 8 跑的 1.8.9。
- **升級後幾乎每個 class 都算「改過」**：`reobfuscate` 和 `getchangedsrc` 會輸出大部分 class。想只看之後的改動，可以先 `updatemd5`。
- **Claude Code 的 sandbox 開不到遊戲**：sandbox 內 Java 的 `Selector.open()` 會失敗（"Unable to establish loopback connection"），Netty 因此無法啟動。要在一般 terminal 執行 `.\mcp.ps1 startclient`。

---

## 13. 修改 `runtime/` 時的代碼規範

- 允許 Python 的一行寫法（條件運算式、comprehension），見 `CLAUDE.md`。
- 函式和變數用 camelCase，class 用 PascalCase，常數用 UPPER_SNAKE；迴圈項目命名為 `eachX`；不用 `i`、`tmp` 之類的名稱。
- 每個函式都有 docstring：一行說明，然後 `Parameters`（`Mandatory` / `Optional` / `Default`）、`Returns`、`Raises`。
- 函式簽名先列必填參數，空一行，再列有預設值的參數；呼叫時寫 `name = value`。
- 常數放在檔案頂部，註解說明為甚麼是這個值；每行約 92 字元以內。
- 每個外部程式呼叫都有 timeout；失敗要拋出清楚的錯誤，不可吞掉。
- Java（`RenameLocals.java` 與 `src/minecraft` 新寫的類別）用同一格式的 docstring，寫在 `/** */` 內。`CLAUDE.md` 已允許 Java 使用一行寫法（`?:` 和 stream 串接）。

---

## 14. Client 升級：Java 25、LWJGL 3.4 與最新依賴

`src/minecraft` 已由原版 1.8.9 改成在 Java 25 上用 2026 年最新的 library 執行。共改 157 個檔（+2,847 / −10,425 行）。

### 依賴（`jars/versions/1.8.9/1.8.9.json`）

| Library | 版本 | 取代 |
|---|---|---|
| LWJGL（core、GLFW、OpenGL、OpenAL、STB，連 `natives-windows`） | 3.4.3 | LWJGL 2.9.4-nightly、jinput 2.0.5、jutils、paulscode SoundSystem 和它的 codec |
| JOML | 1.10.9 | `org.lwjgl.util.vector` 和 `net.minecraft.util.Matrix4f` |
| Authlib | 10.0.77 | 1.5.21 |
| Netty | 4.2.21 | 4.0.23 |
| Guava | 33.8.0 | 17.0 |
| Gson | 2.15.0 | 2.2.4 |
| Log4j（api、core、slf4j2-impl）、SLF4J | 2.26.1、2.0.17 | 2.0-beta9 |
| commons-io、commons-lang3 | 2.22.0、3.22.0 | 2.4、3.3.2 |
| OSHI、JNA | 7.8.1、5.19.1 | oshi-core 1.1、JNA 3.4.0。crash report 的 CPU 名稱由 OSHI 提供 |
| ICU4J、jopt-simple | 79.1、5.0.4 | icu4j-core-mojang 51.2、4.6 |

刪掉、沒有替代的：Realms 1.7.59、Twitch 6.5、`com.mojang:netty` 1.8.8（Mojang 封鎖伺服器清單的 patch）、httpclient、httpcore、commons-codec、commons-compress、commons-logging。新加的 failureaccess 和 jspecify 是 Guava 和 Authlib 的依賴。

原版的 `1.8.9.json` 和 natives 備份為 `1.8.9.vanilla.json` 和 `1.8.9-natives.vanilla/`。

### 主要改動

- **LWJGL 3**：新的 `net.minecraft.client.platform`（`Display`、`Keyboard`、`Mouse`）用 GLFW 實作，提供原本 LWJGL 2 的介面，其他代碼照用。
- **音效**：`SoundManager` 重寫，直接用 OpenAL 和 STB Vorbis，不再經 paulscode。音樂由 "Sound Streamer" thread 分段串流（4 個 buffer，每個 0.5 秒）。不衰減的聲音（音樂、按鈕）在聽者中央播放。建立 OpenAL context 時顯式關閉 `ALC_HRTF_SOFT`（並開 `ALC_OUTPUT_LIMITER_SOFT`，與 26.3 預設一致），避免 OpenAL Soft 1.25 在耳機裝置上自動套用 HRTF 令腳步和敲方塊聲發悶。
- **Authlib 10**：`GameProfile` 是 record，id 和 name 不可以是 null。只知道名字時用 `Util.NIL_UUID`（全 0 的 UUID），不知道名字時用 `""`。Session service 和 profile repository 由 `MinecraftServicesDiscoveryService` 建立。
- **Netty 4.2**：event loop 改用 `MultiThreadIoEventLoopGroup` 加 NIO、epoll 或 local 的 IoHandler，integrated server 的 local endpoint 用 local group。`PacketBuffer` 補上 ByteBuf 新增的抽象方法。buffer 可能是 direct（沒有 `array()`），字串改用 `readCharSequence` 讀。
- **Log4j 2.26**：`src/minecraft/log4j2.xml` 取代 vanilla jar 內的設定，去掉 authlib 已刪除的 `Queue` appender。classpath 上 `src/minecraft` 排在 vanilla jar 前面，所以會先讀到它。
- **具名資源檔**：`jars/assets/objects/` 改為直接以資源路徑命名（如 `minecraft/sounds/...`、`minecraft/lang/...`、`pack.mcmeta`），並略過 `realms/`、重複的頂層 `icons/` 與 `.icns`。Client 直接按名稱讀：`DefaultResourcePack` 把 `minecraft:sounds/random/click.ogg` 對應到 `objects/minecraft/sounds/random/click.ogg`，不再有 hash 和 index。`ResourceIndex`、`--assetIndex` 和 `FolderInformation.assetIndex` 都已刪除（`Start.java` 不再傳 `--assetIndex`；舊 launcher 傳來也只會被略過）。資源包和伺服器可以自訂名稱，所以走出 `objects/` 的名稱（`..`、絕對路徑）或不合法的檔名當作不存在。官方 launcher 的 hash 格式 `objects/ab/abcdef…` 不再支援。
- **主選單 FPS**：原版冇世界、開住任何畫面時鎖 30 FPS（`Minecraft.getLimitFramerate`）；而家跟「Max Framerate」設定，揀 Unlimited 就完全唔限。
- **自訂背景圖片**：Options 加入「Background Picture...」（`GuiBackgroundPicture`），可透過系統檔案選擇器選取靜態圖片（PNG/JPG/BMP/GIF）取代旋轉全景圖，或重設回預設全景圖；路徑存於 `options.txt` 的 `backgroundPicture`，`GuiScreen.drawPanorama` 按視窗比例置中裁切（cover）繪製。
- **設定數值輸入**：所有設定拉桿（`GuiOptionSlider`、`GuiScreenOptionsSounds.Button`、`GuiSlider`）改為繼承 `GuiNumericField`，點擊直接輸入數字（`Enter`/`Tab`/點外部套用並存檔、`Esc` 取消、上下鍵微調、`Shift`+上下鍵 10 倍步進），其中 Max Framerate 可直接輸入精確 FPS（如 `144`，`260` 為 Unlimited）。

### 已移除

- Realms（`net.minecraft.realms` 和 GUI 的 proxy）、Twitch 直播（`net.minecraft.client.stream`、`GuiIngestServers` 等）、Super Secret Settings。選項畫面和主選單的按鈕重新排位，不留空位。
- Snooper 回報的 OpenGL extension 旗標。

### 順便修正的原版 bug

- `GameSettings.setSoundLevel` 先通知音效再寫入新值，令音量慢一步；現在先寫入。
- `NetHandlerLoginServer` 驗證失敗時寫 log 用了已是 null 的 profile，會 NullPointerException。
- 灰階 PNG（color type 0 / 4）顯示得太白：ImageIO 把它們解碼到線性灰階色彩空間，`getRGB` 再轉做 sRGB，例如石頭的 143 變成 197。26.3 的石頭、基岩、平滑石（半磚）、`misc/unknown_server.png`（世界清單圖示）等七十幾張材質都是灰階。`TextureUtil.readBufferedImage` 而家逐個 sample 讀出灰階圖，當作 sRGB 值轉成 ARGB；`Minecraft` 的開機 logo 和 `ThreadDownloadImageData` 的 skin 快取原本直接用 `ImageIO.read`，已改經這個方法。

### Checkpoint

`src/minecraft` 內有獨立的 git repo。內容屬 Mojang，**不要 push 到任何網上的 remote**。

| Commit | 內容 |
|---|---|
| `bd31f4b` | 原版 1.8.9 反編譯結果 |
| `8d0cd15` | Java 25、LWJGL 3.4 和最新 library |
| `36158b9` | Netty 4.2 event loop 和 direct buffer |
| `ac42992` | assets 按名稱讀取，不再用 hash index |
| `8b3c1c0` | 按鍵放開都入 queue（修正 WASD、Space、Shift 放手後仍然當按住） |
| `6a2da9f` | 主選單唔再鎖 30 FPS，跟「Max Framerate」設定 |
| `94de79a` | `GlStateManager.perspective` 好似 gluPerspective 咁略過扁平投影（修正 GL ERROR 1281） |

要看某個檔改了甚麼：`git -C src\minecraft diff bd31f4b -- <檔案>`。

**備份**：`cleanup` 會連 `src` 一起刪，所以 repo 另有一份在 MCP-919 外面的本機 bare repo `C:\Users\Shing8981\Documents\MCP-919-port.git`（remote 名 `backup`）。每次 commit 之後：`git -C src\minecraft push backup main`。`cleanup` 之後還原：刪除 `src\minecraft`，再 `git clone C:\Users\Shing8981\Documents\MCP-919-port.git src\minecraft`，然後 `recompile`。`jars` 內的新版 library 和 `1.8.9.json` 不在備份內，`cleanup -d` 之後要重新下載。

2026-12-04 曾經整個 `src` 被刪，當時是重新反編譯，再按這個 session 的記錄逐步重做；重做後每一步的編譯錯誤數目和最後的 diff（157 個檔，+2,847 / −10,425）都和原本相同。
