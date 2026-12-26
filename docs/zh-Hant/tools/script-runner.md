<!-- en: cb639ffce9 -->
# 腳本執行器（onion）

`onion` 命令直接在記憶體中編譯並執行 Onion 原始檔，不會建立 `.class` 檔案。

<!-- en: 8129b272ec -->
## 用法

```bash
onion [options] source_file [program arguments]
```

<!-- en: d3ad6f781e -->
## 選項

<!-- en: 6825b00600 -->
### `-classpath <classpath>`

設定編譯與執行的 classpath。

```bash
onion -classpath lib/mylib.jar MyScript.on
```

<!-- en: e6054f2b3f -->
### `-encoding <encoding>`

指定原始檔的字元編碼。預設為 UTF-8。

```bash
onion -encoding UTF-8 MyScript.on
```

<!-- en: 44d2ab6d1c -->
### `-maxErrorReport <count>`

限制回報的編譯錯誤數量。

```bash
onion -maxErrorReport 10 MyScript.on
```

<!-- en: af606d3650 -->
### `-super <super class>`

指定頂層腳本所合成的類別要擴充的類別。只有在原始碼沒有明確的類別宣告時才有意義。

```bash
onion -super java.lang.Object MyScript.on
```

<!-- en: a4fef9621a -->
### `--verbose`

在腳本執行前，顯示每個編譯階段（剖析、改寫、型別檢查、產生程式碼）的時間。

```bash
onion --verbose MyScript.on
```

<!-- en: 54431641ab -->
### `--dump-ast`

執行腳本前，將剖析後的 AST 印到 stderr。

```bash
onion --dump-ast MyScript.on
```

<!-- en: a28a04f91c -->
### `--dump-typed-ast`

執行腳本前，將具型別 AST 的摘要（類別、欄位、方法）印到 stderr。

```bash
onion --dump-typed-ast MyScript.on
```

<!-- en: 91664f11f1 -->
### `--profile-compile`

在執行腳本前輸出編譯效能剖析。

```bash
onion --profile-compile MyScript.on
```

<!-- en: fba10e21f5 -->
### `--profile-format <text|json>`

選擇文字或 JSON 的效能剖析輸出。

```bash
onion --profile-compile --profile-format json MyScript.on
```

<!-- en: 059a245730 -->
### `--profile-output <target>`

將編譯效能剖析寫到 `stderr`、`stdout` 或檔案路徑。

```bash
onion --profile-compile --profile-format json \
      --profile-output target/script-profile.json \
      MyScript.on
```

<!-- en: 64fc08097a -->
### `--warn <off|on|error>`

控制警告的回報。`error` 會將警告視為編譯錯誤。

```bash
onion --warn error MyScript.on
```

<!-- en: 5c09e574d1 -->
### `--Wno <codes>`

依代碼或名稱抑制特定的警告類別。

```bash
onion --Wno W0001,unused-parameter MyScript.on
```

<!-- en: 54583c1024 -->
### `--contract-seed <n>` / `--contract-samples <n>`

控制帶有參數的述詞（陳述 `ensures result` 的 `static def`）如何取樣。失敗的樣本會回報產生它的設定，因此可以完全重現該次執行；提高樣本數會擴大搜尋範圍。

```bash
onion --contract-samples 500 MyScript.on
```

<!-- en: 6b57343456 -->
### `--contracts <off|check|runtime>`

接受契約子句（方法上的 `requires` 與 `ensures`、類別中的 `invariant` 與 `history`）並靜態檢查。這是預覽功能（RFC #2557）。預設為 `check`。使用 `--contracts off` 時，子句是會指出此旗標的錯誤，因此契約絕不會被默默忽略。

`check` 會檢查子句的型別並執行靜態檢查。**程式執行時不會強制執行任何東西。**`runtime` 除了相同的檢查，還會為每個 `requires` 子句保留防護：當子句為假時，方法會在主體執行前擲出 `onion.ContractViolation`（一種 `AssertionError`），訊息中包含子句與方法。`ensures`、`invariant` 與 `history` 的防護尚未建置。`verify`（證明）是保留名稱：在它能檢查些什麼之前，命令列會拒絕它。

```bash
onion --contracts check MyScript.on
```

<!-- en: 11520ca541 -->
### `--effects`

將每個已編譯方法推斷出的效果集合（`read write net exec env clock rand console unknown`；空的表示純粹）印到 stderr。

```bash
onion --effects MyScript.on
```

<!-- en: 97bd1080ae -->
### `--stacktrace`

對未捕捉的執行時期錯誤印出原始的 JVM 追蹤，而不是呈現後的診斷報告。

```bash
onion --stacktrace MyScript.on
```

<!-- en: b66d7dacbc -->
### `--watch`

執行腳本，之後每當檔案變更就自動重新執行。編譯錯誤與執行時期例外會印出而不停止監看迴圈；按 Ctrl-C 停止。

```bash
onion --watch MyScript.on
```

<!-- en: f8f8c53976 -->
## 相依項目（`//> using dep`）

腳本在自己的標頭中以 scala-cli 的語法宣告所需的 Maven 函式庫，而不是從 `-classpath` 取得：

```onion
//> using dep "org.apache.poi:poi-ooxml:5.5.1"

import { org.apache.poi.xssf.usermodel.XSSFWorkbook }

tool book(dst: String): Int requires { write(dst), unknown } {
  val wb = new XSSFWorkbook()
  wb.createSheet("report").createRow(0).createCell(0).setCellValue("hello")
  val bytes = new java.io.ByteArrayOutputStream()
  wb.write(bytes)
  wb.close()
  Files::writeBytes(dst, bytes.toByteArray())   // the `write(dst)` the tool declares
  return 0
}
```

```bash
onion book.on report.xlsx --plan
```

不在 Maven Central 上的函式庫還需要其儲存庫：

```onion
//> using repository "https://nexus.example.com/repository/maven-public"   // optional
//> using dep "com.example.internal:ledger:2.3.0"
```

- `using dep` 接受一個或多個 `"group:artifact:version"` 座標，`using repository` 則接受一個或多個絕對的 `http`、`https` 或 `file` URL。值可以加引號或不加，並允許結尾的 `// comment`。也接受複數寫法 `deps` 與 `repositories`。
- 儲存庫會在 Maven Central **之前**依書寫順序搜尋，與專案的 `[[repositories]]` 完全相同。解析使用與專案相同的 Apache Ivy 解析器。
- 解析出的 jar（包含遞移相依項目）在編譯與執行時都在 classpath 中，使用 `--effects`、tool 的 `--plan`/`--help`、`--watch` 與 `ONION_DAEMON=1`（daemon 以相同的 jar 編譯）時也一樣。
- 指示詞只從**開頭的註解區塊**讀取：可有可無的 `#!` 行，接著是任何程式碼之前的空行與註解。該處的 `//>` 行必須是格式正確的指示詞，而程式碼之後的 `//> using` 行是錯誤，不是被忽略的註解。格式錯誤的指示詞會指出腳本、行與欄，並在編譯前停止執行。
- 版本必須明確：範圍（`[1.0,2.0)`）、`latest.*`、`LATEST`、`RELEASE` 或 `1.+` 都會被拒絕，同一模組有兩個版本時也是如此。這與 `onion.toml` 的 `[dependencies]` 所套用的規則相同，出自相同的程式碼，因此專案接受的座標，腳本也接受。不支援 Scala 的 `group::artifact` 形式；請寫出完整的 artifact 名稱。
- 下載進度會印到 stderr。
- `onionc` 會以相同的剖析器與快取，從所編譯的檔案讀取相同的指示詞（請參閱[編譯器](compiler.md)），而 `onionc --print-classpath` 會印出它們解析出的 classpath。
- 語言伺服器也會讀取它們：獨立的腳本會以其指示詞解析出的 jar 進行驗證（請參閱[語言伺服器](language-server.md)）。

**腳本沒有鎖定檔。**指示詞會固定每個直接相依項目，但遞移相依項目的版本取決於當時的解析結果，因此兩台機器可能以不同的遞移 jar 執行相同的腳本。若這很重要，請改為[專案](project-cli.md)：在 `onion.toml` 中寫 `[dependencies]`，並提交 `onion.lock`。

為了避免重複解析相依項目，Onion 會依每組指示詞（排序後的相依項目與依序的儲存庫的雜湊）將 classpath 快取於 Onion 快取目錄下的 `script-deps/`，只要其中列出的每個 jar 都還存在就會重複使用。快取目錄在有設定時是 `$ONION_CACHE_DIR`（或 `-Donion.cache.dir`），否則在 Windows 上是 `%LOCALAPPDATA%\onion\cache`，在 macOS 上是 `~/Library/Caches/onion`，在其他系統上是 `$XDG_CACHE_HOME/onion`（`~/.cache/onion`）。隨時刪除它都是安全的；下次執行會重新解析。

<!-- en: 634634929b -->
## 程式引數

原始檔之後的引數會傳給您的程式：

```bash
onion MyScript.on arg1 arg2 arg3
```

在程式碼中取得它們：

```onion
class MyScript {
  public:
    static def main(args: String[]): void {
      foreach arg: String in args {
        println("Argument: " + arg)
      }
    }
}
```

<!-- en: a6d93a28d8 -->
## 進入點

腳本執行器會自動決定進入點：

<!-- en: 0fee08590f -->
### 1. 明確的 main 方法

如果類別有 `main` 方法，就以它作為進入點：

```onion
class MyProgram {
  public:
    static def main(args: String[]): void {
      println("Hello from main method")
    }
}
```

<!-- en: b2b4fb5fbc -->
### 2. 第一個具有 main 的類別

如果多個類別都有 `main` 方法，則使用第一個：

```onion
class First {
  public:
    static def main(args: String[]): void {
      println("This will run")
    }
}

class Second {
  public:
    static def main(args: String[]): void {
      println("This won't run")
    }
}
```

<!-- en: 22b76fffc3 -->
### 3. 頂層的宣告與運算式

如果沒有明確的 `main` 方法，第一個頂層宣告或運算式就是進入點：

```onion
println("Hello, World!")

val x: Int = 10
println("x = " + x)

// These block elements execute immediately
```

<!-- en: 0d19ab4631 -->
## 範例

<!-- en: 7625fa73c2 -->
### 簡單的腳本

**hello.on：**
```onion
println("Hello, World!")
```

執行：
```bash
$ onion hello.on
Hello, World!
```

<!-- en: a9d9a864ee -->
### 使用引數

**greet.on：**
```onion
class Greeter {
  public:
    static def main(args: String[]): void {
      if args.length > 0 {
        println("Hello, " + args[0] + "!")
      } else {
        println("Hello, stranger!")
      }
    }
}
```

執行：
```bash
$ onion greet.on Alice
Hello, Alice!

$ onion greet.on
Hello, stranger!
```

<!-- en: 76b5802a43 -->
### 快速計算

**calc.on：**
```onion
val a: Int = 10
val b: Int = 20
println("Sum: " + (a + b))
println("Product: " + (a * b))
```

執行：
```bash
$ onion calc.on
Sum: 30
Product: 200
```

<!-- en: dbf454e581 -->
### 檔案處理

**count_lines.on：**
```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

class LineCounter {
  public:
    static def main(args: String[]): void {
      if args.length == 0 {
        println("Usage: onion count_lines.on <filename>")
        return
      }

      val filename: String = args[0]
      val reader: BufferedReader = new BufferedReader(
        new FileReader(filename)
      )

      var count: Int = 0
      var line: String? = null
      while (line = reader.readLine()) != null {
        count = count + 1
      }

      reader.close()
      println("Lines: " + count)
    }
}
```

執行：
```bash
$ onion count_lines.on data.txt
Lines: 42
```

<!-- en: 1a2005bf4e -->
## 在記憶體中編譯

`onion` 命令：

1. 將原始檔編譯為位元組碼
2. 將類別載入記憶體
3. 執行進入點
4. 不會建立 `.class` 檔案

這很適合：
- 快速的腳本
- 測試程式碼片段
- 自動化工作
- 一次性的程式

<!-- en: 18d4e59b02 -->
### 第二次執行不會編譯

`onion` 將腳本編譯後的類別保存在 [Onion 快取目錄](#dependencies-using-dep)下的 `scripts/` 中。未變更的腳本會從它們啟動，約只需一半的時間。

- 當腳本的文字、選項、Onion、JDK，或它使用的 jar 或類別檔有變更時，就會重新編譯。
- 不論是否編譯，每次執行都會印出警告。
- 契約（例如陳述 `ensures result` 的 `static def`）是在編譯腳本時檢查的，因此重複使用類別的執行不會檢查。
- `--verbose` 以及會印出編譯相關資訊的選項一定會編譯。
- `ONION_SCRIPT_CACHE=off` 可關閉此功能。隨時刪除該目錄都是安全的。

<!-- en: 607dcb0e59 -->
## 多個原始檔

`onion` 執行一個檔案；其後的內容會傳給程式。請先編譯其他檔案，並將它們的類別放入 classpath：

```bash
onionc -d classes Utils.on Helper.on
onion -classpath classes Main.on
```

若超過幾個檔案，請建立[專案](project-cli.md)：`onion run` 會將它們一起編譯。

<!-- en: 660ef21289 -->
## 錯誤處理

<!-- en: 1e391359c0 -->
### 編譯錯誤

```text
$ onion bad_syntax.on
bad_syntax.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "a"
    |              ~~~
1 error to fix.
```

<!-- en: fde959d9ec -->
### 執行時期錯誤

```text
$ onion runtime_error.on
runtime_error.on:1: error: division by zero
  1 | def f(n: Int): Int = 10 / n
  (run with --stacktrace for the full JVM trace)
```

[`onion debug`](../guide/debugging.md) 會執行腳本，並顯示失敗處的變數。

<!-- en: 7ef9265f9f -->
## 以中斷點除錯

編輯器可以替您完成：請參閱[除錯](language-server.md#debugging)。本節使用 `jdb`。

任何 JVM 除錯器都能停住腳本、逐步執行並顯示其變數。請讓腳本啟動後在連接埠 5005 等待除錯器：

```bash
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005" \
  onion script.on
```

然後從另一個終端機附加。`jdb` 隨 JDK 提供：

```text
$ jdb -attach 127.0.0.1:5005
main[1] stop at scriptMain:5
main[1] run
Breakpoint hit: "thread=main", scriptMain.total(), line=5 bci=56
main[1] locals
xs = instance of java.util.ArrayList(id=1438)
sum = 0.0
part = 1.5
main[1] next
```

- 類別是檔案名稱加上 `Main`：`script.on` 會成為 `scriptMain`。
- lambda 的程式碼在自己的類別中，例如 `scriptMain$Closure1`。
- 除錯時請不要設定 `ONION_DAEMON`。

<!-- en: 8887b6ee99 -->
## 與 onionc 比較

| 功能 | onion | onionc |
|---------|-------|--------|
| 建立 .class 檔案 | 否 | 是 |
| 執行 | 立即 | 需要 `java` 命令 |
| 使用情境 | 腳本、測試 | 正式環境、函式庫 |
| 速度 | 小型程式很快 | 第一次執行後相同 |
| 發布 | 需要原始碼 | 可以發布 .class/.jar |

<!-- en: f36216fd38 -->
## 撰寫腳本的最佳做法

<!-- en: 10122aff01 -->
### Shebang 行（類 Unix 系統）

讓腳本可以執行：

**hello.on：**
```onion
#!/usr/bin/env onion
println("Hello from script!")
```

設為可執行：
```bash
chmod +x hello.on
./hello.on
```

<!-- en: 10c1c14871 -->
### 錯誤訊息

提供有幫助的錯誤訊息：

```onion
class Script {
  public:
    static def main(args: String[]): void {
      if args.length < 2 {
        println("Error: Missing arguments")
        println("Usage: onion script.on <input> <output>")
        return
      }

      // Process arguments...
    }
}
```

<!-- en: cb32a268aa -->
### 結束代碼

回傳適當的結束代碼：

```onion
class Script {
  public:
    static def main(args: String[]): void {
      if args.length == 0 {
        System::exit(1)  // Error
      }

      // Success
      System::exit(0)
    }
}
```

<!-- en: 53810067c8 -->
## 下一步

- [編譯器（onionc）](compiler.md) - 編譯為類別檔
- [REPL](repl.md) - 互動式程式設計
- [範例](../examples/basic.md) - 範例腳本
