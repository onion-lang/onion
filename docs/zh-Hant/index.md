<!-- en: ad4656d842 -->
# Onion 程式語言

**從腳本長成真正的程式。** Onion 是靜態型別語言，在 JVM 上執行，可以直接呼叫 Java。

- **從一個檔案開始。** `onion hello.on` 會檢查型別並執行它。帶有型別的 `main` 本身就是附有 `--help` 的命令列程式。
- **讓它長成專案。** `onion init` 會加上專案設定檔和測試，`onion add` 會引入 Maven 函式庫。語言還是同一個。
- **交付出去。** [`onion package`](tools/project-cli.md#onion-package) 會產生一個 jar，只要有 Java 就能執行。

<!-- en: 31c2a15e2b -->
## 主要特色

- **靜態型別** - 在編譯時找出錯誤，並有區域型別推論
- **Null 安全** - 可為 null 的型別（`T?`）、安全呼叫（`?.`）與安全索引（`?[]`）、Elvis（`?:`）、非 null 斷言（`!!`）、智慧轉型，以及能區分 null 的泛型
- **資料型別** - 記錄（可為泛型、可解構）、帶資料的 enum，以及對密封階層做窮舉檢查的模式比對
- **雙向記錄** - 一個 `record ... from re"..." derive!(Json, Yaml)` 宣告，就能得到*雙向*的剖析與格式化，以及 JSON/YAML 的讀寫
- **編譯時規格** - 編譯器在建置時執行 `ensures result` 述詞，因此 `parse∘format == id` 這類不變條件由機器檢查
- **精簡的類別** - 主要建構子：`class Point(val x: Int, val y: Int)`
- **型別類別** - `trait` / `instance`，以字典傳遞實現受限泛型（`sum[T: Numeric]`）
- **物件導向** - 類別、繼承、介面與方法多載
- **函數式元素** - Lambda 運算式、閉包與一級函式
- **單子組合** - 用於 Option、Result 與 Future 型別的 do 記法
- **非同步程式設計** - 內建 Future 型別與函數式組合子
- **Java 互通** - 直接使用 Java 的函式庫與框架
- **以 JVM 為目標** - 編譯成高效率的 JVM 位元組碼
- **簡潔的語法** - 清楚易讀的程式碼，支援尾隨 lambda

<!-- en: a82f5f74c7 -->
## 簡單範例

```onion
// Hello World
println("Hello, World!")

// Class definition with inheritance
class Calculator extends JFrame conforms ActionListener {
  var result: Long

  public:
    def this {
      // Constructor logic
      this.result = 0L;
    }

    def calculate(x: Long, y: Long): Long {
      return x + y;
    }
}

// Lambda expressions
val filter: String -> Boolean = (line: String) -> {
  return line.startsWith("ERROR");
}

// Pattern matching with match
val value = 3
value match {
  case 0 | 1 | 2 =>
    println("Low")
  case 3 | 4 | 5 =>
    println("Medium")
  case _ =>
    println("High")
}

// Do notation for monadic composition
val result: Option[Int] = do[Option] {
  x <- parseNumber("42")
  y <- parseNumber("10")
  yield x + y
}

// Async programming with Future
val future: Future[String] = Future::async { fetchData() }
future.map { data -> processData(data) }
      .onSuccess { result -> println(result) }

// Null safety with safe call operator
val name: String? = getUserName()  // Nullable type
val upper: Object? = name?.toUpperCase()  // Safe call - returns null if name is null
val display: String = name ?: "unknown"  // Elvis operator for default value
```

<!-- en: 8db648a689 -->
## 開始使用

- [安裝指南](getting-started/installation.md) - 在您的系統上設定 Onion
- [Hello World 教學](getting-started/hello-world.md) - 您的第一個 Onion 程式
- [快速入門](getting-started/quick-start.md) - 基本的語言功能
- 來自 [Java](guide/from-java.md)、[Kotlin](guide/from-kotlin.md) 或 [Python](guide/from-python.md) - 哪些寫法不同

<!-- en: 19d98fe2b1 -->
## 語言指南

- [總覽](guide/overview.md) - 語言的理念與設計
- [基本語法](guide/basic-syntax.md) - 變數、運算子與運算式
- [變數與型別](guide/variables-and-types.md) - 型別系統與型別標註
- [Null 安全](guide/null-safety.md) - 可為 null 的型別（`T?`）與安全呼叫運算子（`?.`）
- [流程控制](guide/control-flow.md) - if、while、for、foreach、match 與 do 記法
- [函式](guide/functions.md) - 函式定義與 lambda 運算式
- [Lambda 運算式](guide/lambda-expressions.md) - 閉包與尾隨 lambda 語法
- [類別與物件](guide/classes-and-objects.md) - 物件導向程式設計
- [繼承](guide/inheritance.md) - 建立子類別與實作介面
- [集合](guide/collections.md) - List、Map 與內建的管線
- [型別類別](guide/type-classes.md) - `trait`、`instance` 與受限泛型
- [Java 互通](guide/java-interop.md) - 使用 Java 函式庫
- [Shape](guide/shapes.md) - 有名稱的邊界：剖析、輸出，以及讀取失敗的每個原因
- [腳本撰寫](guide/scripting.md) - re""/file"" 字面值、derive!、建置時檢查、管線、自動命令列

<!-- en: 88af174a84 -->
## 用 Onion 工作

- [測試](guide/testing.md) - 測試、替身、伺服器，以及建置時檢查的規則
- [除錯](guide/debugging.md) - 錯誤報告、中斷點，以及停住不動的程式
- [資料庫](guide/database.md) - 從 SQL 取得記錄、交易、連線池與測試
- [在正式環境執行](guide/production.md) - Docker、設定、日誌、指標、健康檢查與正常停止
- [風格指南](guide/style.md) - 命名、排版，以及該選哪種寫法

<!-- en: 43798aeac5 -->
## 範例

- [總覽](examples/overview.md) - 範例程式集
- [基本程式](examples/basic.md) - Hello World、陣列、迴圈、輸入輸出
- [物件導向範例](examples/oop.md) - 類別、繼承、介面、委派
- [函數式程式設計](examples/functional.md) - Lambda、閉包、遞迴、do 記法、Future
- [腳本與命令列](examples/scripting.md) - 命令列引數、執行外部程式、檔案輸入輸出
- [JSON 與 HTTP](examples/json-http.md) - 剖析 JSON/YAML、HTTP 用戶端基礎
- [非同步與並行](examples/async.md) - Future、非同步組合、do 記法
- [錯誤處理](examples/error-handling.md) - Option、Result、驗證模式

<!-- en: e584aa913b -->
## 工具

- [編譯器 (onionc)](tools/compiler.md) - 把 Onion 原始檔編譯成 .class 檔
- [腳本執行器 (onion)](tools/script-runner.md) - 直接執行 Onion 腳本（編譯並執行）
- [專案命令列 (onion new/build/run/test/clean)](tools/project-cli.md) - 慣例優於設定的多檔案專案
- [REPL](tools/repl.md) - 用來試驗的互動式 REPL
- [持續整合](tools/github-actions.md) - 在 GitHub Actions 安裝 Onion，檢查每次推送

<!-- en: 7fb9521d8b -->
## 參考資料

- [語言規格](reference/specification.md) - 完整的 Onion 語言規格
- [標準函式庫](reference/stdlib.md) - IO、Option、Result、Future 等
- [編譯器架構](reference/compiler-architecture.md) - 編譯器如何運作
- [錯誤代碼](reference/error-codes.md) - 常見的編譯錯誤與修正方式
- [效果](reference/effects.md) - 效果的詞彙、效果表與 `--effects`
- [編譯器內部](compiler/tail-call-optimization.md) - 尾端呼叫最佳化

<!-- en: f6a55f6c84 -->
## 參與貢獻

- [開發指南](contributing/development.md) - 如何為 Onion 做出貢獻
- [從原始碼建置](contributing/building.md) - 從原始碼建置編譯器
- [發行](RELEASING.md) - 發行流程

<!-- en: bc9b663c75 -->
## 設計筆記

- [型別類別](design/type-classes.md) - `trait`/`instance`、一致性與字典傳遞
- [泛型設計](GENERICS_DESIGN.md) - 以型別抹除為基礎的泛型設計
- [品質標準](quality-bar.md) - 可量測的實用品質指標

<!-- en: 8aff2b2923 -->
## 專案歷史

Onion 於 2005 年以 Java 起步。如今編譯器、工具、測試與建置都以 Onion 撰寫，編譯器也能編譯自己的原始碼。執行期函式庫同樣是 Onion。

1. **剖析** - 手寫的 Onion 剖析器產生無型別 AST。
2. **改寫** - AST 的正規化與轉換
3. **型別檢查** - 型別推論、名稱解析、多載解析，以及建構有型別的 AST
4. **尾端呼叫最佳化** - 把自我遞迴轉成迴圈
5. **相互遞迴最佳化** - 把 `@TailRecursive` 群組轉成狀態機
6. **產生程式碼** - 透過 ASM 由有型別的 AST 直接產生位元組碼
7. **契約檢查** - 對產生的類別執行檢查，例如以樣本值測試述詞

<!-- en: dbec3506a8 -->
## 社群

- [GitHub 儲存庫](https://github.com/onion-lang/onion)
- [問題追蹤](https://github.com/onion-lang/onion/issues)
- [貢獻指南](contributing/development.md)

<!-- en: 37b54a9e16 -->
## 授權

Onion 是開放原始碼軟體。詳情請見 [LICENSE](https://github.com/onion-lang/onion/blob/main/LICENSE)。

本軟體包含由 [Apache Software Foundation](http://www.apache.org/) 開發的軟體。
