<!-- en: 2c45f0b593 -->
# 編譯器（onionc）

`onionc` 命令把 Onion 原始檔編譯成 JVM 類別檔。

<!-- en: 27f0dd6101 -->
## 用法

```bash
onionc [options] source files...
```

<!-- en: d3ad6f781e -->
## 選項

<!-- en: 9c709abea3 -->
### `-classpath <classpath>`

設定編譯時的類別路徑。程式碼參照外部的 Java 函式庫或其他已編譯的 Onion 類別時使用。

```bash
onionc -classpath lib/mylib.jar:lib/other.jar MyProgram.on
```

<!-- en: fd3f230e4a -->
### `-encoding <encoding>`

指定原始檔的字元編碼。在所有平台和 JDK 上，預設都是 UTF-8（JDK 17 也一樣，它在日文 Windows 地區設定下的平台預設是 MS932）。

```bash
onionc -encoding UTF-8 MyProgram.on
```

<!-- en: 807e35d023 -->
### `-d <output directory>`

設定所產生類別檔的輸出目錄。沒有指定時，類別會寫到目前的目錄。

```bash
onionc -d build/classes MyProgram.on
```

類別檔依模組名稱整理：
- 類 Unix 系統：`org/onion_lang/MyClass.class`
- Windows：`org\onion_lang\MyClass.class`

<!-- en: d78d211caf -->
### `-maxErrorReport <count>`

限制回報的編譯錯誤數量。適合有許多錯誤的大型專案。

```bash
onionc -maxErrorReport 10 MyProgram.on
```

<!-- en: f3aebf03d5 -->
### `-super <super class>`

指定頂層腳本所合成的類別要擴充的類別。只有原始檔沒有明確宣告類別時才有意義。

```bash
onionc -super java.lang.Object MyScript.on
```

<!-- en: 5c30ebce3c -->
### `--verbose`

執行時顯示每個編譯階段（剖析、改寫、型別檢查、產生程式碼）所花的時間。

```bash
onionc --verbose MyProgram.on
```

<!-- en: 90b350455c -->
### `--dump-ast`

把剖析後的 AST 印到 stderr。適合在除錯語法和剖析時使用。

```bash
onionc --dump-ast MyProgram.on
```

<!-- en: c919c4df01 -->
### `--dump-typed-ast`

把具有型別的 AST 摘要（類別、欄位、方法）印到 stderr。

```bash
onionc --dump-typed-ast MyProgram.on
```

<!-- en: 42853dd708 -->
### `--profile-compile`

輸出編譯的效能分析，包含各階段的時間、原始檔數量、類別路徑大小和產生的類別數量。

```bash
onionc --profile-compile MyProgram.on
```

<!-- en: 4640442a00 -->
### `--profile-format <text|json>`

選擇編譯效能分析的輸出格式。

```bash
onionc --profile-compile --profile-format json MyProgram.on
```

<!-- en: 3bc02f59e2 -->
### `--profile-output <target>`

把編譯效能分析寫到 `stderr`、`stdout` 或檔案路徑。

```bash
onionc --profile-compile --profile-format json \
       --profile-output target/profile.json \
       MyProgram.on
```

<!-- en: 80d3dabfcc -->
### `--warn <off|on|error>`

控制警告的回報方式。`error` 會把警告視為編譯錯誤。

```bash
onionc --warn error MyProgram.on
```

<!-- en: 5cc26906b7 -->
### `--Wno <codes>`

依代碼或名稱抑制特定類別的警告。

```bash
onionc --Wno W0001,unused-parameter MyProgram.on
```

每個代碼都可以用 `W####` 的形式，或用下面列出的 `--Wno` 名稱。說明中標示**（保留）**的，是編譯器在這裡接受、但實際上從不回報的代碼。目前還沒有偵測它的階段，所以抑制它不會有任何作用。

| 代碼 | 名稱 | 說明 |
|------|------|--------------|
| `W0001` | `unused-variable` | 未使用的變數 |
| `W0002` | `unused-import` | 未使用的匯入（保留） |
| `W0003` | `unreachable-code` | 無法到達的程式碼 |
| `W0004` | `deprecated`, `deprecated-feature` | 已棄用的功能（保留） |
| `W0005` | `shadowed-variable` | 被遮蔽的變數 |
| `W0006` | `unused-parameter` | 未使用的參數 |
| `W0007` | `empty-block` | 空的區塊（保留） |
| `W0008` | `redundant-cast` | 多餘的轉型（保留） |
| `W0009` | `possible-null-deref`, `null-deref` | 可能對 null 取值（保留） |
| `W0010` | `unnecessary-conversion` | 不必要的型別轉換（保留） |
| `W0011` | `unchecked-cast` | 未經檢查的轉型：執行時的檢查無法測試其型別引數的轉型 |
| `W0012` | `null-to-non-nullable` | 把 null 指派給不可為 null 的型別 |
| `W0013` | `suspicious-interpolation` | 可疑的字串插值語法 |
| `W0014` | `discarded-toplevel` | 因為定義了 main，頂層陳述式被忽略 |
| `W0015` | `platform-unboxing` | 來自平台的裝箱值被隱含地拆箱成不可為 null 的基本型別 |
| `W0016` | `ineffective-tail-recursive` | 有 `@TailRecursive` 註記，但方法或它的相互遞迴群組無法最佳化 |
| `W0017` | `malformed-effect-table` | 函式庫 jar 的效果表格式錯誤，已被忽略 |
| `W0018` | `foreign-effect-entry` | 函式庫 jar 的效果表指名了 jar 以外的類別；那些項目已被忽略 |
| `W0019` | `discarded-builder-result` | 不可變建構器方法的結果，或 `xs.sort()`、`s.trim()` 這類修改後的複本被丟棄，所以呼叫沒有作用 |
| `W0020` | `extension-method-shadowed` | 擴充方法的名稱和參數個數與既有成員完全相同，所以擴充方法永遠不會被呼叫 |
| `W0021` | `history-not-proved` | 方法可能破壞 history；求解器找到了反例 |
| `W0022` | `shape-not-sampled` | 沒有檢查 Shape 的契約：無法對它的值型別取樣 |
| `W0023` | `predicate-not-run` | 建置沒有執行契約述詞或 Shape 的往返檢查：它會存取外部，或沒有及時完成 |
| `W0024` | `history-not-checked` | 方法寫入了 history 所提到的欄位，而沒有任何檢查能確定 history 是否仍然成立 |
| `W0025` | `override-breaks-contract` | 覆寫可能破壞它所繼承的契約；求解器找到了反例 |
| `W0026` | `contract-not-enforced` | `--contracts runtime` 不會在執行時強制這個契約子句 |
| `W0028` | `ensures-not-proved` | 方法可能破壞自己的 `ensures`；求解器找到了反例 |
| `W0030` | `unmarked-nullable-overload` | 沒有 `override` 的方法與繼承的方法只差在 `?` 或裝箱，所以它是多載，不是覆寫 |
| `W0031` | `unknown-import-package` | 萬用字元匯入指名了一個沒有類別的套件 |
| `W0032` | `top-level-val-other-entry` | 不再回報：讀取頂層 `val` 的類別會看到它已經設定好 |
| `W0033` | `function-type-spelling` | 函式型別寫成了 `Function1[A, B]`；請寫 `A -> B`（`onion migrate` 會改寫它） |
| `W0034` | `split-by-pattern` | `split(".")` 會把 `.` 當作正規表示式；請寫 `split(re"\.")` |
| `W0027` | `contract-trusted` | 依賴了未經驗證的契約（`@Trusted`） |

<!-- en: e6b545160f -->
### `--contract-seed <n>` / `--contract-samples <n>`

控制如何對有參數的述詞（寫有 `ensures result` 的 `static def`）取樣。失敗的樣本會回報產生它的設定，所以可以完全重現那次執行；增加樣本數會擴大搜尋範圍。

```bash
onionc --contract-samples 500 MyProgram.on
onionc --contract-seed 7 MyProgram.on
```

<!-- en: a118d76069 -->
### `--contracts <off|check|runtime>`

接受契約子句（方法上的 `requires` 和 `ensures`，類別中的 `invariant` 和 `history`）並進行靜態檢查。這是預覽功能（RFC #2557）。預設是 `check`。使用 `--contracts off` 時，子句會成為指出這個旗標的錯誤，所以契約絕不會被默默忽略。

`check` 會檢查子句的型別並執行靜態檢查。**程式執行時不會強制任何東西。**`runtime` 也做同樣的事，並為每個 `requires` 子句保留一道防護：子句不成立時，方法會在主體執行之前拋出 `onion.ContractViolation`（一種 `AssertionError`），訊息中包含子句和方法。`ensures`、`invariant` 和 `history` 的防護尚未實作。`verify`（證明）是保留的名稱：在它真正檢查某些東西之前，命令列會拒絕它。

```bash
onionc --contracts check MyProgram.on
```

<!-- en: f1e7ca0739 -->
### `--effects`

把每個已編譯方法推論出的效果集合（`read write net exec env clock rand console unknown`；空的表示純粹）印到 stderr。

```bash
onionc --effects MyProgram.on
```

<!-- en: 773f227052 -->
### `-g:none`

不在類別檔中寫入區域變數的名稱，讓檔案更小。除錯器仍然可以逐步執行原始碼，但不會顯示變數。

```bash
onionc -g:none MyProgram.on
```

<!-- en: ce5269c1b7 -->
### `--print-classpath`

印出執行已編譯類別所需的類別路徑，然後結束，不編譯任何東西。這一行會輸出到 stdout，以平台的路徑分隔符號（`:`，Windows 上是 `;`）分隔，並依下列順序包含各項目，每個只出現一次：

1. 輸出目錄：`-d` 的值，沒有時則是 `.`，因為 `onionc` 會把類別寫到那裡；
2. `-classpath` 的項目（有指定 `-classpath` 時）；
3. 所給檔案的 `//> using dep` 指示詞解析出的 jar，包括間接相依的部分（請參閱下面的「相依套件」）。

指示詞的解析方式與編譯時完全相同，也使用同一個快取，所以先查詢一次不會讓之後多花時間。下載進度和錯誤會輸出到 stderr；指示詞格式錯誤或檔案無法讀取時，會以非零代碼結束，不會印出類別路徑。

```bash
onionc -d out Main.on
java -cp "$(onionc --print-classpath -d out Main.on)" Main
```

<!-- en: 214334d3e4 -->
## 相依套件（`//> using dep`）

`onionc` 會讀取所編譯檔案中的 `//> using dep` 和 `//> using repository` 指示詞，方式與[腳本執行器](script-runner.md)完全相同：同樣的剖析器、同樣的精確版本規則、同樣的解析器，以及同樣的類別路徑快取。解析出的 jar（包括間接相依的部分）會加在 `-classpath` 的項目之後，成為編譯的類別路徑。

```onion
//> using dep "com.google.code.gson:gson:2.11.0"

import { com.google.gson.Gson }

class ToJson {
public:
  static def of(value: Object): String { return new Gson().toJson(value) }
}
```

```bash
onionc -d out ToJson.on
```

一起編譯多個檔案時，它們的指示詞會**合併**：任何一個檔案宣告的函式庫，對所有檔案都在類別路徑上；儲存庫則依檔案和行的順序搜尋。同一個模組出現兩個版本是錯誤，不論兩個宣告在同一個檔案還是在兩個檔案中，錯誤都會指出兩個檔案。指示詞有錯誤時，`onionc` 會在編譯任何東西之前停止。

`onionc` 只負責編譯：要執行類別，同樣的 jar 必須在 `java` 的類別路徑上。[`--print-classpath`](#--print-classpath) 會印出那個類別路徑；[專案](project-cli.md)（`onion run`）或腳本執行器則會幫您加上。

<!-- en: 0d19ab4631 -->
## 範例

<!-- en: 05cbdf832f -->
### 基本編譯

編譯單一檔案：

```bash
onionc Hello.on
```

這會把類別檔寫到目前的目錄。宣告了 `class Hello` 的檔案會得到 `Hello.class`。直接包含陳述式的檔案會得到 `HelloMain.class`。

<!-- en: e97095ba33 -->
### 多個檔案

編譯多個原始檔：

```bash
onionc Person.on Employee.on Manager.on
```

<!-- en: 9d0fb69d31 -->
### 指定輸出目錄

整理輸出：

```bash
onionc -d out/classes src/Main.on src/Utils.on
```

類別檔會出現在 `out/classes/`。

<!-- en: d481e44220 -->
### 指定類別路徑

參照外部函式庫：

```bash
onionc -classpath lib/gson-2.8.jar:lib/commons-lang.jar \
       src/JsonParser.on
```

<!-- en: 769828c3cc -->
### 完整範例

```bash
onionc \
  -d build/classes \
  -classpath lib/external.jar \
  -encoding UTF-8 \
  -maxErrorReport 20 \
  src/*.on
```

<!-- en: 32e8559e3a -->
## 執行已編譯的程式

編譯之後用 Java 執行。程式需要 `onion.jar`，它位於安裝 Onion 的目錄中。在 Windows 上請用 `;` 代替 `:`。

```bash
# Compile
onionc -d build Main.on

# Run with Java
java -cp "/path/to/onion.jar:build" Main
```

要提供一個能用 `java -jar` 執行的 JAR，請建立[專案](project-cli.md)並使用 `onion package`。它會把函式庫和 Onion 執行階段放進 JAR。

<!-- en: b44dc46271 -->
## 模組的組織

Onion 使用與 Java 類似的模組名稱（套件）：

**MyClass.on：**
```onion
module com.example.myapp

class MyClass {
  public:
    static def main(args: String[]): void {
      println("Hello")
    }
}
```

編譯：
```bash
onionc -d build MyClass.on
```

輸出：
```
build/com/example/myapp/MyClass.class
```

執行：
```bash
java -cp "/path/to/onion.jar:build" com.example.myapp.MyClass
```

<!-- en: 83f09968e4 -->
## 編譯錯誤

每個錯誤都會指出檔案、行、欄、代碼和原始碼那一行。通常還有提示：

```text
$ onionc BadProgram.on
BadProgram.on:5:18: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  5 |     val n: Int = "a"
    |                  ~~~
BadProgram.on:6:13: [E0002] local variable count is not found.
  hint: `count` is a function. Call it with its arguments, or use it where a function type is written: `val f: A -> B = count`, `xs.map(count)`.
  6 |     println(count)
    |             ~~~~~
BadProgram.on:7:13: [E0005] a method applicable for P.getValue() is not found. Check spelling and argument types.
  7 |     new P().getValue()
    |             ~~~~~~~~~~
3 errors. Start with the first one.
```

`onion explain E0000` 會以範例說明代碼。另請參閱[錯誤代碼](../reference/error-codes.md)。

<!-- en: 6ee4e3b64f -->
## 增量編譯

`onionc` 每次都會編譯所有指定的檔案。對於大型專案，可以考慮：

1. 把它做成[專案](project-cli.md)：`onion build` 會自己找出原始檔和函式庫
2. 分開編譯各部分，如[下面所述](#separate-compilation-and-linking)

<!-- en: 872cba92fc -->
## 與建置工具整合

<!-- en: 3d5bf82102 -->
### Makefile 範例

```makefile
SRC_DIR = src
OUT_DIR = build/classes
SOURCES = $(wildcard $(SRC_DIR)/*.on)

all: compile

compile:
	mkdir -p $(OUT_DIR)
	onionc -d $(OUT_DIR) $(SOURCES)

clean:
	rm -rf $(OUT_DIR)

run: compile
	java -cp "/path/to/onion.jar:$(OUT_DIR)" Main
```

<!-- en: de0889b17a -->
### Shell 腳本範例

```bash
#!/bin/bash

SRC_DIR="src"
OUT_DIR="build/classes"
LIBRARY="lib/gson-2.11.0.jar"
ONION_JAR="/path/to/onion.jar"

mkdir -p "$OUT_DIR"

echo "Compiling Onion sources..."
onionc -d "$OUT_DIR" -classpath "$LIBRARY" "$SRC_DIR"/*.on

if [ $? -eq 0 ]; then
    echo "Compilation successful"
    echo "Running program..."
    java -cp "$ONION_JAR:$OUT_DIR:$LIBRARY" Main
else
    echo "Compilation failed"
    exit 1
fi
```

<!-- en: fded8ae9ad -->
## 編譯器的輸出

<!-- en: 90080937b7 -->
### 編譯成功

沒有輸出通常表示成功：

```bash
$ onionc Hello.on
$ ls
HelloMain.class  Hello.on
```

<!-- en: def7f6bd54 -->
### 編譯錯誤

錯誤和警告會寫到標準錯誤，結束代碼不是 0。有錯誤時，不會寫出任何類別檔。

<!-- en: c7a3b6f9d1 -->
## 分開編譯與連結

Onion 的各單元可以獨立編譯，並在載入時透過類別路徑連結，不必在同一次 `onionc` 呼叫中提供所有原始檔。先編譯函式庫，再用產生的 `.class` 檔編譯使用它的程式。

先編譯函式庫：

```onion
// greeter/Greeter.on
class Greeter {
public:
  def this {}
  def greet(name: String): String = "Hello, " + name
}
```

```bash
onionc -d out/lib greeter/Greeter.on
```

接著把函式庫的輸出放到類別路徑上，編譯使用它的程式：

```onion
// app/Main.on
class Main {
public:
  static def main(args: String[]): void {
    IO::println((new Greeter()).greet("Onion"))
  }
}
```

```bash
onionc -d out/app -classpath out/lib app/Main.on
```

連結是 JVM 的工作。執行時，請把每個輸出目錄（以及執行階段所需的 `onion.jar`）都放到類別路徑上：

```bash
java -cp onion.jar:out/lib:out/app Main   # prints: Hello, Onion
```

類別、介面、記錄、列舉、繼承、靜態成員**以及泛型型別**都能跨越單元的界線。泛型型別會保留它的型別參數，因為 `onionc` 會把 JVM 泛型簽章寫進 `.class` 檔：

```bash
onionc -d out/lib Container.on            # class Container[T]
onionc -d out/app -classpath out/lib App.on   # new Container[String](x) resolves
```

請依相依順序編譯各單元（單元必須在它所參照的單元之後編譯）。這裡沒有增量建置快取，所以單元的公開 API 改變時，請重新編譯相依於它的單元。

<!-- en: 5ad690b57d -->
## 下一步

- [腳本執行器](script-runner.md) - 直接執行 Onion 腳本
- [REPL 殼層](repl.md) - 互動式程式設計
- [從原始碼建置](../contributing/building.md) - 建置編譯器
