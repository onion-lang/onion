<!-- en: 5688e59e83 -->
# 從原始碼建置

您需要 Git 和 17 或更新版本的 JDK。除此之外不必安裝任何東西。

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
./build.on build
target/standalone/dist/bin/onion run/Hello.on
```

建置腳本是 `build.on`，一個 Onion 腳本。它由簽入儲存庫的種子編譯器 `bootstrap/seed/onion-seed.jar` 執行。

在 Windows 上，透過 Java 啟動：

```powershell
java -jar bootstrap/seed/onion-seed.jar build.on build
target\standalone\dist\bin\onion.bat run\Hello.on
```

<!-- en: bd7e1c7cac -->
## 任務

在儲存庫的根目錄執行 `./build.on <task>`。

| 任務 | 作用 | `target/standalone/` 中的結果 |
|---|---|---|
| `build` | 建置編譯器、函式庫和工具 | `dist/onion.jar`, `dist/lib/`, `dist/bin/` |
| `test` | 執行 `test-onion`、`test-llm` 和 `test-scripts` | `onion-tests.xml`, `llm-tests.xml` |
| `test-onion` | 測試編譯器、函式庫和工具 | `onion-tests.xml` |
| `test-bootstrap` | 只檢查編譯器能否逐位元組重現自己。`test-onion` 已包含此項 |  |
| `test-llm` | 建置並測試 [LLM 擴充函式庫](../batteries/llm.md) | `onion-llm.jar`, `llm-tests.xml` |
| `test-scripts` | 測試儲存庫自己的腳本，並建置本網站 |  |
| `assembly` | 把編譯器及其相依套件打包成一個 JAR | `onion-assembly.jar` |
| `dist` | 打包發行版 | `onion-dist.zip` |
| `maven` | 排好要發布到 Maven Central 的檔案 | `maven/` |
| `release` | 一併執行 `test`、`assembly` 和 `dist` | 除 `maven/` 以外的以上全部 |
| `update-seed` | 用剛建置的編譯器取代種子 | `bootstrap/seed/onion-seed.jar` |

一次建置約需 15 秒。完整的測試在 4 核心上約需 8 分鐘。

| 選項 | 意義 |
|---|---|
| `--language en` 或 `--language ja` | 執行測試時的地區設定。預設使用本機的設定 |
| `--offline` | 缺少相依套件時回報錯誤，而不是下載 |
| `--with-maven` | 與 `test` 一起使用時，也執行 `maven` 的工作 |
| `--version X.Y.Z` | `maven` 寫入的版本，預設為 `0.0.0-local` |

第一次建置會從 Maven Central 下載相依套件。`project/dependencies.lock` 以總和檢查碼固定每一個套件。

每次建置都從原始碼開始，所以沒有需要清理的東西。刪除 `target` 即可移除所有輸出，包括下載的相依套件。

<!-- en: c7fed0a915 -->
## 建置的過程

1. 種子編譯 `src/main/onion`。
2. 種子參照這些類別編譯 `src/main/onion-late`。
3. 新的編譯器重新編譯兩棵原始碼樹。最終結果只包含這些類別。

兩棵 Onion 原始碼樹都只能使用種子能理解的語法。[`src/main/onion/README.md`](https://github.com/onion-lang/onion/blob/main/src/main/onion/README.md) 說明了這個順序。

<!-- en: df42b71eff -->
## 使用建置結果

`target/standalone/dist` 是一套完整的安裝：

```bash
export PATH="$PWD/target/standalone/dist/bin:$PATH"
onion run/Hello.on           # run a script
onionc -d /tmp run/Hello.on  # compile to class files
onion repl                   # start the REPL
```

`onion-assembly.jar` 可以單獨執行。`java -jar` 會啟動編譯器 `onionc`。若要執行腳本，請指定進入點：

```bash
./build.on assembly
java -jar target/standalone/onion-assembly.jar -d /tmp run/Hello.on
java -cp target/standalone/onion-assembly.jar onion.tools.OnionCli run/Hello.on
```

<!-- en: fc4b6fa5ef -->
## 執行單一測試套件 {#one-suite}

請先建置。接著把共用的測試輔助程式碼編譯一次，就能把任何測試檔案當作腳本執行：

```bash
./build.on build
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/HelloWorld_test.on
```

- 請在 `src/test/onion` 中執行；測試會以此為起點尋找儲存庫。
- 修改編譯器之後，請回到根目錄再次執行 `./build.on build`。
- 若要使用日語地區設定，請設定 `ONION_JAVA_OPTS=-Duser.language=ja`。
- `Db_test.on` 還需要 H2 資料庫驅動程式。請把 `CLASSPATH` 設為 `target/standalone/dependencies` 中的 `h2-*.jar`，它由 `./build.on test-onion` 下載。

<!-- en: 6e1d173384 -->
## 效能測試

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner
```

報告會寫入 `target/readiness/benchmark-v3.json`。若只想快速確認效能測試能執行，請使用最小的設定：

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner --warmups 0 --iterations 1
```

測量的項目如下：

- 在暖機過的 JVM 中編譯 `run/Hello.on`、`run/TodoManager.on` 和 `run/StatsApp.on`；
- 一個全新的 `onion run/Hello.on` 行程，包括 JVM 的啟動與結束；
- 對一個不斷變大的 REPL 工作階段輸入程式碼；
- 一起編譯 `benchmarks/fixtures/automation-project/` 底下的 20 個檔案。

每一項測量 25 次，逾時為 30 秒。全新行程暖機 3 次，其餘暖機 8 次；`--warmups N` 會改變所有項目的次數。報告會保留原始時間、中位數和 p95，以及測量時的設定與機器資訊。

以下上限是第一個實用里程碑：

| 測量項目 | 中位數 | p95 |
|---|---:|---:|
| 全新的 `onion Hello.on` 行程 | 1.5 s | 2.5 s |
| 編譯 `Hello.on`（已暖機） | 150 ms | 300 ms |
| 編譯 `StatsApp.on`（已暖機） | 750 ms | 1.2 s |
| REPL 的下一次輸入 | 100 ms | 250 ms |
| 20 個檔案、約 2,000 行的專案 | 2.0 s | 3.0 s |

這些上限只在基準機器上強制執行：Ubuntu 24.04 x86-64、Eclipse Adoptium Temurin JDK 21、兩個處理器、4 GiB 記憶體、2 GiB 最大堆積和 G1。在那裡，結果超過上限就算測試失敗。在其他機器上，報告會顯示 `informational`。

若要查看一次編譯的時間花在哪裡，請使用 `--profile-compile`：

```bash
target/standalone/dist/bin/onionc -d /tmp --profile-compile run/Hello.on
```

`benchmarks/runtime/Idioms.on` 測量的則是產生的程式碼。它把自然的寫法與手寫迴圈相比；比值接近 1 表示自然的寫法沒有額外成本：

```bash
target/standalone/dist/bin/onion benchmarks/runtime/Idioms.on
```

網頁伺服器有自己的腳本，用來與 nginx 比較速度，以及測試長達數小時的負載：請參閱 [benchmarks/server](https://github.com/onion-lang/onion/blob/main/benchmarks/server/README.md)。

[benchmarks/languages](https://github.com/onion-lang/onion/blob/main/benchmarks/languages/README.md) 把一些小程式與 Go 和 Rust 的相同程式作比較。

<!-- en: b0d46fb087 -->
## 疑難排解

| 訊息 | 解決方法 |
|---|---|
| `run this from the root of the checkout` | 用 `cd` 進入 `build.on` 所在的目錄 |
| `Missing offline dependency` | 不加 `--offline` 執行一次 |
| `HTTP 429 fetching ...` | Maven Central 正在限制您的位址；請稍後再試 |
| `Unexpected contents: ...` | 刪除訊息指出的檔案，然後重新建置 |
| `UnsupportedClassVersionError` | `java -version` 顯示的 JDK 低於 17；在 macOS 上請執行 `export JAVA_HOME=$(/usr/libexec/java_home -v 17)` |

<!-- en: ec0a5212cc -->
## 下一步

- [開發指南](development.md) - 為 Onion 做出貢獻
- [編譯器架構](../reference/compiler-architecture.md) - 內部結構
- [測試](development.md#testing-strategy) - 撰寫測試
