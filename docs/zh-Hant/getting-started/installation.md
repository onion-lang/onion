<!-- en: 046cef0142 -->
# 安裝

本指南協助您在系統上安裝並設定 Onion 程式語言。

<!-- en: baa24277b8 -->
## 安裝

只要一個指令。不需要 Java，也不需要管理員權限，在全新的電腦上就能使用。

**Linux 與 macOS**

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh
```

**Windows**（PowerShell）

```powershell
irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1 | iex
```

開啟新的終端機，試試看：

```bash
onion repl          # type Onion, see the result
onion new hello     # start a project
```

安裝程式會做的事：

- **Onion：** 下載最新版本，並以該版本的檢查碼驗證。您會得到 `onion`、`onionc`、`onion-repl`，以及供編輯器使用的 `onion-lsp`。
- **Java：** 使用您的 JDK 17 或更新版本。如果沒有，就下載只供 Onion 使用的 JDK（[Eclipse Temurin](https://adoptium.net/)）。您自己的 Java 維持原樣。
- **PATH：** 在 shell 的啟動檔或 Windows 的使用者設定中，把這些指令加入 `PATH`。

|  | Linux 與 macOS | Windows |
|---|---|---|
| 安裝位置 | `~/.local` | `%LOCALAPPDATA%\Onion` |
| 更新 | 再執行一次同樣的指令 | 再執行一次同樣的指令 |
| 其他位置 | `ONION_INSTALL_DIR` | `ONION_INSTALL_DIR` |
| 指定版本 | `--version=0.170.0` | `-Version 0.170.0` |
| 不下載 JDK | `--no-jdk` | `-NoJdk` |
| 加裝 VS Code 擴充功能 | `--vscode` | `-VSCode` |
| 不更動 `PATH` | `--no-modify-path` | `-NoModifyPath` |
| 移除 Onion | `--uninstall` | `-Uninstall` |

選項寫在最後面：

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --uninstall
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -Uninstall
```

<!-- en: 87d4071324 -->
## 其他安裝方式

<!-- en: 8dae5e9d9c -->
### 下載 ZIP

需要 JDK 17 或更新版本。

1. 從[發行頁面](https://github.com/onion-lang/onion/releases)下載 `onion-dist-<version>.zip`。
2. 解壓縮：
   ```bash
   unzip onion-dist-*.zip -d onion-dist
   chmod +x onion-dist/bin/*    # Linux and macOS
   ```
3. 把其中的 `bin` 目錄加入 `PATH`。

<!-- en: d096ce56f4 -->
### 從原始碼建置

需要 JDK 17 或更新版本，其他都不需要。

1. 複製儲存庫：
   ```bash
   git clone https://github.com/onion-lang/onion.git
   cd onion
   ```

2. 建置發行套件。第一次執行會下載版本固定的相依套件。
   ```bash
   ./build.on dist
   ```

   在 Windows 上，請改為執行 `java -jar bootstrap/seed/onion-seed.jar build.on dist`。

   壓縮檔是 `target/standalone/onion-dist.zip`。您也可以直接把 `target/standalone/dist/bin` 加入 PATH。

3. 若要把編譯器與相依套件包成單一 JAR，請執行
   ```bash
   ./build.on assembly
   java -jar target/standalone/onion-assembly.jar --help
   ```

4. 如果想在 `~/.local/bin` 取得 shell 指令，請執行本機安裝程式：
   ```bash
   ./install.sh --from-source
   ```

<!-- en: cce4f303a1 -->
## 確認安裝

檢查 Onion 是否正確安裝：

```bash
# If using the distribution
onionc --help
onion repl
onion-repl

# If using the JAR directly
java -jar onion.jar --help
```

<!-- en: ee2d96d297 -->
## 啟動時間與 JVM 旗標

Onion 每次執行都會啟動 JVM，其中很多時間花在載入編譯器。Onion 把這些類別存在啟動封存檔中（[類別資料共享](https://docs.oracle.com/en/java/javase/21/vm/class-data-sharing.html)），使執行 `run/Hello.on` 的時間從約 0.32 秒降到 0.15 秒（JDK 21）。

您不需要為此做任何事：

- 第一次執行時會在背景建立封存檔，大約需要兩秒。
- 升級 Onion 或 JDK 之後，下一次執行會建立新的。
- 它是 `onion.jar` 旁邊的 `lib/onion.jsa`（約 20 MB）。如果您無法寫入該處，就會放到 Onion 的快取目錄（`$ONION_CACHE_DIR`，在 Linux 上則是 `~/.cache/onion`）。

`ONION_CDS_ARCHIVE=<path>` 可把封存檔放到別處，`ONION_CDS_ARCHIVE=off` 則會停用它。

額外的 JVM 旗標寫在 `ONION_JAVA_OPTS`：

```bash
ONION_JAVA_OPTS="-Xmx4g" onion big-job.on
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005" onion script.on
```

`ONION_DEBUG_STARTUP=1` 會讓啟動程式不再隱藏 JVM 的類別共享訊息。想知道封存檔為什麼被忽略時，可以使用它。

<!-- en: 994d935ab4 -->
### 主控台編碼（Windows）

在 Windows 上，當輸出對象不是 Windows 主控台時，`onion`、`onionc`、`onion repl` 與專案指令會以 UTF-8 寫出輸出與診斷訊息：例如管線、檔案，或 Git Bash（mintty）這類終端機。真正的主控台（cmd.exe、PowerShell、Windows Terminal、VS Code 終端機）會保留自己的字碼頁，因為它本來就能正確顯示。stdout 與 stderr 分別判斷，所以 `onion script.on > out.txt` 會以 UTF-8 寫入檔案，而主控台上的診斷訊息仍可閱讀。在其他平台上，只有缺少地區設定時才有影響：在容器中或 cron 下，Java 會把輸出、引數與檔名中的每個 `é` 都變成 `?`。Onion 在那裡使用 UTF-8。原始檔以 UTF-8 讀取，除非 `-encoding` 另有指定。

標準輸入遵循相同的規則：`IO::readLine` 與其他 `IO` 讀取函式會以 UTF-8 解碼管線或檔案（`echo 日本語 | onion script.on`），對 Windows 主控台則使用它自己的字碼頁，在 JDK 17 與 JDK 18+ 上都一樣。其他平台以 UTF-8 讀取 stdin，與 JDK 18+ 原本的行為相同。`onion.Files` 與 `file"…"` 不論平台字元集為何，一律以 UTF-8 讀寫文字；需要其他編碼時，`Files::readText`/`writeText` 可接受 `java.nio.charset.Charset`。

`ONION_CONSOLE_ENCODING` 可以改變這個選擇：

```bash
ONION_CONSOLE_ENCODING=utf-8 onion script.on   # always UTF-8, consoles included (any OS)
ONION_CONSOLE_ENCODING=native onion script.on  # leave it to the JVM, as before
```

未設定或設為 `auto` 時，就是上述行為。若要固定使用其他編碼，請把 `native` 與 `ONION_JAVA_OPTS` 中 JVM 自己的旗標一起使用：JDK 19+ 用 `-Dstdout.encoding=...` 與 `-Dstderr.encoding=...`，JDK 17 與 18 用 `-Dsun.stdout.encoding=...` 與 `-Dsun.stderr.encoding=...`。標準輸入以 `-Donion.stdin.encoding=...` 固定，啟動程式會原樣保留；使用 `native` 時，stdin 與以往一樣以 JVM 的預設字元集解碼。

<!-- en: ba97e5b705 -->
### 編譯常駐程式

每次執行 `onionc` 都要先啟動 JVM、載入編譯器並即時編譯它，然後才輪到您的檔案。設定 `ONION_DAEMON=1` 後，`onionc` 會改為把命令列交給常駐的編譯器行程，並轉送它的輸出與結束代碼。該行程在第一次使用時啟動，每個使用者、JDK 與 Onion 安裝各有一個。常駐程式會在兩次執行之間保留已暖機的編譯器，因此編譯一般的單一檔案只需要原本的一小部分時間：

```bash
export ONION_DAEMON=1
onionc Hello.on            # starts the daemon the first time, then reuses it
```

常駐程式閒置 30 分鐘後會自行停止；也可以用 `java -cp onion.jar onion.tools.daemon.DaemonClient stop`（或 `status`）手動控制。它在只有您能讀取的目錄中監聽 Unix 網域通訊端（`$XDG_RUNTIME_DIR` 或暫存目錄；可用 `ONION_DAEMON_SOCKET` 改變），因此需要 Java 16 或更新版本。無法連上或無法啟動時，`onionc` 就和以前一樣在自己的行程中編譯。`ONION_DAEMON_JAVA_OPTS` 可為常駐程式本身加上 JVM 旗標。`onion script.on` 也會使用它：常駐程式負責編譯並交回類別，而程式本身一如往常在您自己的行程中執行。

<!-- en: 663008ccfa -->
## 設定 IDE

<!-- en: 0ea7605785 -->
### Visual Studio Code

在擴充功能檢視中搜尋「Onion Language」，或開啟[它的 Marketplace 頁面](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang)。VSCodium、Cursor 與 Windsurf 可在 [Open VSX](https://open-vsx.org/extension/onion-lang/onion-lang) 上找到它。開啟 `.on` 檔案時，擴充功能也會詢問是否要安裝 Onion。

在終端機中，`--vscode` 會讓安裝程式一併加入擴充功能，上述任何編輯器都適用。

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --vscode
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -VSCode
```

開啟 `.on` 檔案，點選行號左側設定中斷點，再按 F5。您會得到錯誤提示、自動完成、參考查詢與除錯器（[語言伺服器](../tools/language-server.md)）。

- **如果 Onion 在其他位置，** 請把 `ONION_HOME` 設為包含 `bin` 的目錄，或在 VS Code 中把 `onion.serverPath` 設為 `onion-lsp` 的路徑。
- **若要手動加裝擴充功能，** 請從發行套件取出 `editors/onion-lang.vsix`，然後執行 `code --install-extension onion-lang.vsix`。從 0.171.0 起的版本都附有它。

<!-- en: 2d5c74c8b5 -->
### 其他編輯器

任何支援 Language Server Protocol 的編輯器都能啟動 `onion-lsp`。它透過標準輸入與輸出通訊。請見[語言伺服器](../tools/language-server.md)。

<!-- en: f37e3c5e46 -->
### IntelliJ IDEA

若要開發 Onion 編譯器本身：

開啟儲存庫的根目錄並設定 JDK。在終端機執行 `./build.on test`，即可取得相依套件、建置並執行 Onion 測試。

<!-- en: 455dc78d44 -->
## 下一步

- [Hello World 教學](hello-world.md) - 撰寫您的第一個 Onion 程式
- [快速入門指南](quick-start.md) - 學習基本功能
- 來自 [Java](../guide/from-java.md)、[Kotlin](../guide/from-kotlin.md) 或 [Python](../guide/from-python.md)
