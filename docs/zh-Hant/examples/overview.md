<!-- en: 69d107ead3 -->
# 範例總覽

本節提供實用的 Onion 程式範例，展示各種語言功能與程式設計模式。

<!-- en: 2a2ceffcb7 -->
## 範例程式

所有範例都在 Onion 儲存庫的 `run/` 目錄中。

<!-- en: 19d2911712 -->
### 基本程式

- [Hello World](basic.md#hello-world) - 簡單的輸出
- [陣列](basic.md#arrays) - 操作陣列
- [使用者輸入](basic.md#user-input) - 讀取輸入

<!-- en: 08d4ee40f5 -->
### 物件導向範例

- [類別與物件](oop.md#classes-and-objects) - 基本的物件導向
- [繼承](oop.md#inheritance) - 擴充類別
- [介面](oop.md#interfaces) - 實作介面

<!-- en: 84f18d4ab0 -->
### 函數式程式設計

- [Lambda 運算式](functional.md#lambda-expressions) - 匿名函式
- [閉包](functional.md#closures) - 捕捉變數
- [遞迴](functional.md#recursion) - 遞迴演算法

<!-- en: 27c761c8b3 -->
### 實際應用

- [腳本與 CLI](scripting.md) - 命令列參數、執行行程、檔案 I/O
- [JSON 與 HTTP](json-http.md) - 剖析 JSON/YAML、HTTP 用戶端基礎
- [非同步與並行](async.md) - Future、非同步組合、do 記法
- [錯誤處理](error-handling.md) - Option、Result、驗證模式

<!-- en: cc749e2e5d -->
## 執行範例

<!-- en: 428f5d09ae -->
### 使用腳本執行器

```bash
cd run
onion Hello.on
```

<!-- en: 17daae6b3b -->
### 編譯後執行

```bash
onionc Hello.on
java -cp "/path/to/onion.jar:." HelloMain
```

`Hello.on` 的陳述式會成為類別 `HelloMain`。`onion.jar` 位於安裝 Onion 的目錄中。在 Windows 上請用 `;` 代替 `:`。

<!-- en: 1a6edeabfd -->
## 範例索引

| 檔案 | 說明 | 涵蓋主題 |
|------|-------------|----------------|
| `Hello.on` | Hello World | 基本 I/O |
| `Array.on` | 陣列操作 | 陣列、迴圈 |
| `StringCat.on` | 字串串接 | 字串、陣列 |
| `ReadLine.on` | 使用者輸入 | I/O、字串 |
| `List.on` | 動態清單 | ArrayList、`<<` 運算子 |
| `Foreach.on` | foreach 迴圈 | 迭代、集合 |
| `Match.on` | 模式比對 | `match` 運算式 |
| `LineFilter.on` | 以 lambda 過濾 | Lambda、閉包 |
| `LineCounter.on` | 檔案處理 | 遞迴、I/O |
| `Factorial.on` | 遞迴 | 遞迴函式 |
| `Primes.on` | 埃拉托斯特尼篩法與質因數分解 | 布林陣列、for/while 迴圈 |
| `Delegation.on` | 委派模式 | 介面、forward |
| `Calculator.on` | GUI 計算機 | Swing、事件處理 |
| `Bean.on` | JavaBean 模式 | 序列化、getter/setter |
| `OrderReport.on` | 較大的資料管線 | 記錄、enum、集合管線 |
| `DeptReport.on` | CSV 分組與彙總管線 | Csv、記錄、`groupBy`、Stats |
| `ExprEval.on` | 運算式求值器 | 介面、多型 |
| `AdtExpr.on` | 以 ADT enum 撰寫的運算式求值器 | `enum` 的 `case`、`match`、窮盡性 |
| `StatsApp.on` | 統計處理 | 泛型、擴充方法 |
| `TodoManager.on` | 工作管理員 | 記錄、enum、擴充方法 |
| `ShapeProcessor.on` | 幾何圖形 | 繼承、擴充方法 |
| `TextAnalyzer.on` | 文字統計 | String/List 擴充方法 |
| `WordStats.on` | 詞頻文字統計 | 字串、`countBy`、記錄 |
| `LogSummary.on` | 以 shape 為先的日誌分析 | `record ... from re"..."`, `countBy` |
| `ConfigApp.on` | CLI 與設定檔 | Args、YAML、`derive!(Yaml)` |
| `JsonApiClient.on` | JSON 與 HTTP 用戶端 | Http、Json、記錄 |
| `AsyncDownloader.on` | 並行的 Future | Future、do 記法 |
| `ShellPipeline.on` | Shell 行程管線 | Proc、檔案 I/O |
| `ResultValidation.on` | 帶有錯誤的驗證 | Option、Result |
| `StaticImports.on` | 靜態方法匯入 | `import { Class::method }` |
| `UnitConverter.on` | CLI 單位轉換器 | 擴充方法、Args |
| `SetOperations.on` | 集合運算 | `Set` 方法（聯集、交集、差集） |
| `PrimitivePredicate.on` | 以基本型別的述詞過濾 | `java.util.function.Predicate[Int]`, `removeIf` |
| `PrimitiveFunctionalInterfaces.on` | 使用基本型別的 Java 函數式介面 | 型別引數為基本型別的 `Predicate`、`Supplier`、`Function` |
| `SortWithPrimitiveComparator.on` | 以基本型別的比較器排序 | `java.util.Comparator[Int]`、基本型別 lambda 的橋接 |
| `CollectionUtilities.on` | Map/清單工具 | `Map` 方法（`mapValues`）、自訂排序 |
| `FizzBuzz.on` | 經典的 FizzBuzz | 迴圈、取餘數、條件判斷 |
| `Fibonacci.on` | 遞迴與迭代的費波那契數列 | 遞迴、迴圈、`Timing` |
| `DataClass.on` | 記錄的 `equals`/`hashCode`/`copy` 示範 | 記錄、`toString`、`copy` |
| `Bidirectional.on` | 一個記錄，各個方向 | `from re"..."`, `derive!(Json, Yaml)`, `ensures result` |
| `CsvProcessor.on` | 剖析 CSV 標頭並彙總 | `Csv::parseWithHeader` |
| `CliArgsDemo.on` | 手動剖析 CLI 參數 | `onion.Args` |
| `FileWordCounter.on` | 計算檔案中的單字 | 檔案 I/O、`BufferedReader` |
| `Generics.on` | 泛型的盒子類別 | 泛型類別、型別參數 |
| `PairSample.on` | 泛型的配對類別 | 泛型類別、多個型別參數 |
| `Extension.on` | 內建型別的擴充方法 | `extension` 區塊 |
| `NullSafety.on` | 可為 null 的型別與安全導覽 | `T?`、`?.` 安全呼叫運算子 |
| `ValVarInference.on` | `val`/`var` 的型別推斷 | 區域型別推斷、可變與不可變 |
| `PrimitivePrint.on` | 印出基本型別 | `IO::println`/`IO::print` |
| `FunctionTypesSample.on` | 函式型別的參數 | 函式型別、lambda |
| `JavaCollectionsSample.on` | 與 Java 集合互通 | `java.util.ArrayList`, `Collections` |
| `JavaGenerics.on` | 與 Java 泛型互通 | `java.util.ArrayList[String]` |
| `GuessNumber.on` | 猜數字遊戲 | `BufferedReader`、控制流程 |
| `TodoApp.on` | 互動式 CLI 待辦清單 | `ArrayList`、主控台 I/O |
| `HttpJsonClient.on` | HTTP 與 JSON 用戶端 | `onion.Http` |
| `RegexLogParser.on` | 剖析日誌行 | `re"..."` 正規表示式比對模式 |
| `RecordLaws.on` | 編譯時檢查的記錄規則 | `static def` 上的 `ensures result` |
| `SchemePrefix.on` | 可自行定義的前綴字面值 | `prefix"..."` 原始字串字面值 |
| `ShapeFirst.on` | 以 shape 為先的腳本導覽 | `re"..."`、管線、do 記法、自動 CLI |
| `FixedWidthDemo.on` | 使用者撰寫的 `Shape` 實例 | `onion.Shape`、Outcome/Defect、`printable` |
| `JsonYamlShapeDemo.on` | 記錄上具名的 JSON/YAML shape | `shape name = json`/`yaml` |
| `ConfigEditDemo.on` | 無損的設定編輯 | Lens、`Residue`、保留註解與順序 |
| `BrokenLogDemo.on` | 可部分失敗的日誌剖析 | `onion.Shape`, `Outcome::values`/`defects` |
| `ToolDemo.on` | 由 `tool` 宣告衍生的 CLI | `tool`、能力、`--help`/`--contract`/`--plan` |
| `ArchiveDemo.on` | zip 壓縮、解壓縮與 gzip 來回轉換 | `onion.Archive` |

<!-- en: 64374b13fb -->
## 學習路徑

<!-- en: 352073fab0 -->
### 初學

1. 從 `Hello.on` 開始 - 基本語法
2. 試試 `Array.on` - 資料結構
3. 探索 `Foreach.on` - 迭代

<!-- en: 339f59edb9 -->
### 中級

1. 研讀 `Factorial.on` - 遞迴
2. 學習 `LineFilter.on` - Lambda
3. 閱讀 `Bean.on` - 物件導向模式
4. 試試 `UnitConverter.on` - 擴充方法與 CLI 參數

<!-- en: 750008ab2d -->
### 進階

1. 分析 `Calculator.on` - GUI 程式設計
2. 理解 `Delegation.on` - 設計模式
3. 檢視 `LineCounter.on` - 檔案處理

<!-- en: 5c60492c7e -->
### 實務

1. `ConfigApp.on` - 建立由 CLI 驅動的設定載入器
2. `JsonApiClient.on` - 剖析 JSON 並呼叫 HTTP API
3. `AsyncDownloader.on` - 並行執行工作
4. `ShellPipeline.on` - 編排 shell 命令
5. `ResultValidation.on` - 以函數式風格處理錯誤

<!-- en: f428f63719 -->
## 下一步

- [基本範例](basic.md) - 簡單的程式
- [物件導向範例](oop.md) - 物件導向程式碼
- [函數式範例](functional.md) - 函數式程式設計
- [腳本範例](scripting.md) - CLI 與行程自動化
- [JSON 與 HTTP 範例](json-http.md) - 網路與資料格式
- [非同步範例](async.md) - 並行程式設計
- [錯誤處理範例](error-handling.md) - 驗證與錯誤
