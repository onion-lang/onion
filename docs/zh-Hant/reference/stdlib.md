<!-- en: 1e31a587ce -->
# 標準函式庫

Onion 的標準函式庫由內建的模組和介面組成，提供常用的功能。

<!-- en: 614d36526c -->
## 模組一覽

| 領域 | 模組 |
|------|---------|
| **輸入與輸出與系統** | `IO`（主控台）、`Terminal`（提問、顏色、進度）、`Files`（檔案和路徑）、`FileResource`（`file"…"` 字面值）、`Resources`（讓 `file"…"`/`http"…"`/`re"…"` 字面值也能寫成普通函式）、`System`、`Proc`（子行程）、`Args`（命令列）、`Cli`（自動命令列的執行階段） |
| **網路** | `Http`（HTTP 用戶端）、`Url`（逐部分處理網址）、`HttpResource`（`http"…"` 字面值）、`Net`（TCP socket）、`Server`（HTTP 伺服器）、`WebApi`（面向單頁應用的具型別 JSON API）、`Sessions`（誰已登入）、`RateLimit`（某件事可以嘗試多少次） |
| **資料保存** | `Db`（透過 JDBC 使用 SQL） |
| **歸檔** | `Archive`（zip、gzip） |
| **並行** | `Future`、`Concurrent`（執行緒池、重複執行的工作、計數器、鎖、通道） |
| **集合與清單** | [集合的方法](#collection-methods)（map/filter/fold、chunked/windowed、sumBy/maxBy）、[`Iterable` 的方法](#iterable-methods)、[`Map` 的方法](#map-methods)、[`Set` 的方法](#set-methods)、`Range`（`a..b`/`a..<b` 字面值的型別）、[`Lazy`](#lazy)（一次一個值）、`Pair`（兩個各有型別的值） |
| **文字** | `Strings`（大小寫、分割、填充、解析）、`Text`（換行/縮排/表格）、`Regex` |
| **數值** | [數值的方法](#number-methods)（`n.abs()`、`d.round(2)`）、`Math`、`OnionMath`（雙曲函式、`clamp`、`hypot`）、`Stats`（總和/平均值/中位數/標準差）、`Format`（千分位、位元組數、時長） |
| **資料格式** | `Json`、`Yaml`、`Toml`、`Xml`、`Csv`、`Config`（用點號路徑讀取設定） |
| **編碼** | `Codec`（base64/hex/url）、`Hash`（md5/sha256/…） |
| **函式式** | `Option`、`Result`、`Future`、`Outcome` + `Defect`（讀取外部資料） |
| **位置** | `Origin`（一個值來自原文的哪個位置） |
| **邊界** | `Shape` + `Shapes`（文字 <-> 具型別的值）、`Scalars`、`Lossless` + `Residue`（建立在無損 shape 上、可以原樣寫回的 lens） |
| **日期與亂數** | `DateTime`、`Rand`（choice/shuffle/sample/uuid） |
| **測試與計時** | `Assert`, `Timing` |
| **日誌** | `Log`（級別、時間、文字行或 JSON 行） |

大多數輔助函式不僅可以寫成靜態的 `Module::` 呼叫，也可以寫成方法鏈：集合（`list.filter { ... }.map { ... }`、`m.mapValues { ... }`）、字串（`"s".capitalize()`）、雜湊和編碼（`"pw".sha256()`、`"x".base64Encode()`）、文字版面配置（`text.wrap(40)`）、數值彙總（`nums.sum()`、`nums.average()`）以及數字格式化（`(1536L).bytes()`、`(21L).ordinal()`）。

<!-- en: 2bafa4604c -->
## IO 模組

主控台的輸入和輸出。

標準輸入是管道或檔案時，在任何 JDK 上都按 UTF-8 解碼；Windows 主控台則按它自己的字碼頁解碼（見[主控台編碼](../getting-started/installation.md#console-encoding-windows)）。

<!-- en: 39ad26599b -->
### IO::println

向標準輸出列印一行：

```onion
IO::println("Hello, World!")
IO::println("Value: " + value)
IO::println()                          // an empty line
```

<!-- en: 7369e3ff67 -->
### IO::print

列印但不換行：

```onion
IO::print("Enter name: ")
val name: String = IO::readln()
```

<!-- en: 25a8c9f1e5 -->
### IO::readln

讀取使用者輸入的一行：

```onion
val name: String = IO::readln("What's your name? ")
IO::println("Hello, " + name)
```

`IO::input(prompt)` 是同一個操作的另一個名字，`readln(prompt)` 就是用它實現的：

```onion
val name: String = IO::input("What's your name? ")
```

<!-- en: 3b065dfa09 -->
### IO::readLine

從標準輸入讀取一行，到達輸入末尾時回傳 `null`。不帶提示的 `IO::readln()` 是它的別名：

```onion
val line: String? = IO::readLine()
```

<!-- en: 2420f4df18 -->
### IO::readAll

把標準輸入剩餘的全部內容讀成一個字串：

```onion
val everything: String = IO::readAll()
```

<!-- en: 996f79017c -->
### 格式化輸出

```onion
IO::printf("%s is %d\n", "age", 30)
val s: String = IO::format("%.2f", 3.14159)
```

<!-- en: 5370d55985 -->
### 錯誤輸出（stderr）

```onion
IO::eprint("warning: ")
IO::eprintln("disk almost full")
IO::eprintf("failed after %d retries\n", 3)
```

<!-- en: fbb924f535 -->
### 型別安全的輸入

讀取一行並解析成指定的型別，輸入無效時拋出例外。每個函式都有先列印提示的多載：

```onion
val age: Int = IO::readInt("Age: ")
val price: Long = IO::readLong("Price: ")
val ratio: Double = IO::readDouble("Ratio: ")
val ok: Boolean = IO::readBoolean("Continue? ")  // accepts true/yes/1, false/no/0
```

<!-- en: 11de23a8dc -->
### 安全的輸入

與上面型別安全的讀取函式相同，但輸入無效或到達末尾時回傳 `null`，而不是拋出例外：

```onion
val n: Int? = IO::tryReadInt("N: ")
val d: Double? = IO::tryReadDouble("D: ")
val l: Long? = IO::tryReadLong("L: ")
```

<!-- en: 07a1cb0ca9 -->
### 按行輸入與輸出

```onion
val lines: List[String] = IO::readLines()  // reads until end of input
IO::eachLine { line -> IO::println(line) } // applies a callback to each remaining line
IO::printLines(["a", "b", "c"])            // one item per line
IO::printAll("a", "b", "c")                // varargs form of printLines
```

<!-- en: d34c4c4667 -->
### 其他工具

```onion
IO::flush()    // flushes standard output
IO::newline()  // prints a blank line
IO::clear()    // clears the terminal screen (ANSI escape codes)
```

<!-- en: 47446c8cba -->
## Terminal 模組

供命令與執行它的人對話：提問、顏色和進度（`onion.Terminal`）。

```onion
val name = Terminal::ask("Project name?", "demo")            // an empty answer is "demo"
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }   // Int; asks again until it is one
val plan = Terminal::choose("Which plan?", ["free", "pro"])  // by number or by text
if Terminal::confirm("Delete 3 files?", false) { println("deleted") }
val key = Terminal::password("API key?")                     // not shown while typing
```

| 提問 | 結果 |
|---|---|
| `Terminal::ask(q)` | 非空的文字 |
| `Terminal::ask(q, preset)` | 輸入的文字，或 `preset` |
| `Terminal::ask(q) { s -> ... }` | 區塊給出的值。得到 `null` 或 `IllegalArgumentException` 時會再問一次 |
| `Terminal::confirm(q)`, `Terminal::confirm(q, preset)` | 一個 `Boolean`，由 `y`/`yes`/`n`/`no` 得到 |
| `Terminal::choose(q, choices)`, `Terminal::choose(q, choices) { c -> label }` | 選項之一 |
| `Terminal::password(q)` | 輸入的文字，原樣回傳 |

- 提問和進度會寫到標準錯誤，所以 `tool > out.txt` 只保留結果。
- 它們也能從管線讀取：`yes | tool`。輸入結束時，帶有預設答案的問題採用該答案，其他問題擲出 `UncheckedIOException`。
- 輸入或輸出是管線或檔案時，`Terminal::isInteractive()` 為 false。

<!-- en: 9351fd6a07 -->
### 顏色

```onion
println(Terminal::green("ok") + " " + Terminal::bold("3 files") + " " + Terminal::gray("(1.2 s)"))
println(Text::table([[Terminal::red("failed"), "2"], [Terminal::green("passed"), "40"]]))   // columns still line up
```

- `Terminal::red`、`Terminal::green`、`Terminal::yellow`、`Terminal::blue`、`Terminal::magenta`、`Terminal::cyan`、`Terminal::gray`、`Terminal::bold`、`Terminal::dim`、`Terminal::underline` 接受任何值，回傳 `String`。
- 只有在終端機上才會上色。`NO_COLOR=1` 關閉顏色，`FORCE_COLOR=1` 在管線中也啟用顏色。
- `Terminal::useColor(false)` 供您自己的 `--no-color` 旗標使用；`Terminal::useColor(null)` 恢復為由環境決定。`Terminal::usesColor()` 告訴您目前是哪一種。
- `Terminal::plain(text)` 會把顏色去掉。

<!-- en: 6a4e21f2b6 -->
### 進度

```onion
val files = ["a.txt", "b.txt"]
Terminal::progress("Copying", files) { f -> Thread::sleep(10L) }

try (val bar = Terminal::progress("Fetching", files.size)) {
  files.parallelMap(8) { f -> bar.step(); f.length() }
  bar.println("all fetched")              // a line above the bar
}
```

`Terminal::progress` 畫出帶有剩餘時間的進度列。沒有終端機時（例如在 CI 中）什麼也不畫。多個執行緒可以同時呼叫 `step()` 或 `step(n)`。`done()` 是目前的計數。

<!-- en: 3ab4d7333a -->
## System 模組

透過 Java 的 `System` 類別使用系統級的操作。

<!-- en: 22479f92d5 -->
### System::out

標準輸出串流：

```onion
System::out.println("Direct system output")
System::out.print("No newline")
```

<!-- en: 0382e99349 -->
### System::in

標準輸入串流：

```onion
import {
  java.io.BufferedReader;
  java.io.InputStreamReader;
}

val reader: BufferedReader = new BufferedReader(
  new InputStreamReader(System::in)
)
```

<!-- en: d7aee0d3a2 -->
### System::currentTimeMillis

取得目前時間（毫秒）：

```onion
val time: Long = System::currentTimeMillis()
IO::println("Current time: " + time)
```

<!-- en: 0aec2e9e43 -->
### System::getProperty

取得系統屬性：

```onion
val os: String = System::getProperty("os.name")
val user: String = System::getProperty("user.name")
val home: String = System::getProperty("user.home")
```

<!-- en: 9be5228b6f -->
### System::exit

結束程式：

```onion
System::exit(0)  // Success
System::exit(1)  // Error
```

<!-- en: 3574ea9dc5 -->
## Math 模組

透過 Java 的 `Math` 類別進行數學運算。

<!-- en: b89dd99611 -->
### Math::random

產生 0.0 到 1.0 之間的亂數：

```onion
val r: Double = Math::random()
val randomInt: Int = (Math::random() * 100) as Int
```

<!-- en: 9f62a0c5e7 -->
### Math::sqrt

平方根：

```onion
val result: Double = Math::sqrt(16.0)  // 4.0
```

<!-- en: 57f8e9631d -->
### Math::pow

乘方：

```onion
val result: Double = Math::pow(2.0, 3.0)  // 8.0
```

<!-- en: 2829065d3a -->
### Math::abs

絕對值：

```onion
val abs1: Int = Math::abs(-10)     // 10
val abs2: Double = Math::abs(-3.14)  // 3.14
```

<!-- en: 26e83fdde1 -->
### Math::max / Math::min

最大值和最小值：

```onion
val max: Int = Math::max(10, 20)    // 20
val min: Int = Math::min(10, 20)    // 10
```

<!-- en: ba671f31a5 -->
### Math::floor / Math::ceil / Math::round

捨入函式：

```onion
val floor: Double = Math::floor(3.7)  // 3.0
val ceil: Double = Math::ceil(3.2)    // 4.0
val round: Long = Math::round(3.5)    // 4
```

<!-- en: 6efee13ef6 -->
### Math::sin / Math::cos / Math::tan

三角函式（弧度）：

```onion
val sine: Double = Math::sin(Math::PI / 2)    // 1.0
val cosine: Double = Math::cos(0.0)           // 1.0
val tangent: Double = Math::tan(Math::PI / 4) // 1.0
```

<!-- en: 8c5fb05fb7 -->
### Math 的常數

```onion
val pi: Double = Math::PI       // 3.14159...
val e: Double = Math::E         // 2.71828...
```

<!-- en: afc061556d -->
## 數值的方法 {: #number-methods }

`Int`、`Long` 和 `Double` 把常用的算術運算提供為方法，因此可以寫成方法鏈。

```onion
(-3).abs()              // 3
10.max(3)               // 10, also min
120.clamp(0, 100)       // 100, the nearest value of the range
2.pow(10)               // 1024, an Int
255.toRadix(16)         // "ff"; the other way is "ff".toInt(16)
12.gcd(18)              // 6, the greatest common divisor
2.345.round(2)          // 2.35, a half away from zero
2.5.round()             // 3, a Long
2.0.sqrt()              // 1.4142135623730951, also floor, ceil, pow
2.9.toInt()             // 2, also toLong, toDouble
```

- `Int` 或 `Long` 的 `abs` 和 `pow` 在結果放不下時拋出 `ArithmeticException`。
- 兩種型別之間的 `min` 和 `max` 回傳較寬的型別：`5.max(2.5)` 是 `Double`。
- `-3.abs()` 等於 `-(3.abs())`。請給負數字面值加上括號。
- `toInt` 和 `toLong` 去掉小數部分，型別放不下該值時拋出 `ArithmeticException`。`(n as Int)` 從不拋出例外：它回傳最接近的值或繞回後的值。
- 處理金額請使用 `BigDecimal`：`round(2)` 得到的仍然是二進位的 `Double`。

<!-- en: dc00fb8fd5 -->
## OnionMath 模組

與 JDK 的 `Math` 不同的 `onion.*` 數值模組，提供雙曲函式、安全的捨入和範圍限制，以及隨機的 `Double`。要得到某個範圍內的隨機 `Int`，請使用 `Rand::nextInt(min, max)`。它與標準函式庫的其他部分一樣預設匯入，無需明確匯入。

<!-- en: c582da3262 -->
### OnionMath::sin / OnionMath::cos / OnionMath::tan / OnionMath::asin / OnionMath::acos / OnionMath::atan / OnionMath::atan2

三角函式和反三角函式（弧度）：

```onion
val sine: Double = OnionMath::sin(OnionMath::PI / 2)     // 1.0
val angle: Double = OnionMath::atan2(1.0, 1.0)           // pi/4
```

<!-- en: ffb5ceb401 -->
### OnionMath::sinh / OnionMath::cosh / OnionMath::tanh

雙曲函式：

```onion
val h: Double = OnionMath::sinh(1.0)
```

<!-- en: 535e2ac67c -->
### OnionMath::exp / OnionMath::log / OnionMath::log10

指數和對數：

```onion
val e2: Double = OnionMath::exp(1.0)     // e
val l: Double = OnionMath::log(OnionMath::E)   // 1.0
val l10: Double = OnionMath::log10(100.0)      // 2.0
```

<!-- en: 5daa5fdadd -->
### OnionMath::pow / OnionMath::sqrt / OnionMath::cbrt

乘方和開方：

```onion
val cube: Double = OnionMath::pow(2.0, 3.0)  // 8.0
val root: Double = OnionMath::sqrt(16.0)     // 4.0
val croot: Double = OnionMath::cbrt(27.0)    // 3.0
```

<!-- en: 823bd1e65e -->
### OnionMath::abs / OnionMath::absFloat / OnionMath::absInt / OnionMath::absLong

各原始型別的絕對值：

```onion
val a1: Double = OnionMath::abs(-3.14)
val a2: Int = OnionMath::absInt(-10)      // 10
val a3: Long = OnionMath::absLong(-10L)   // 10
```

<!-- en: 49afda629a -->
### OnionMath::min / OnionMath::minInt / OnionMath::minLong / OnionMath::max / OnionMath::maxInt / OnionMath::maxLong

各原始型別的最小值和最大值：

```onion
val lo: Int = OnionMath::minInt(10, 20)   // 10
val hi: Int = OnionMath::maxInt(10, 20)   // 20
```

<!-- en: b06231bf12 -->
### OnionMath::floor / OnionMath::ceil / OnionMath::round / OnionMath::roundFloat

捨入函式：

```onion
val f: Double = OnionMath::floor(3.7)     // 3.0
val c: Double = OnionMath::ceil(3.2)      // 4.0
val r: Long = OnionMath::round(3.5)       // 4
val rf: Int = OnionMath::roundFloat(3.5f) // 4
```

<!-- en: 688d0a61ab -->
### OnionMath::random

隨機的 `Double`，效果檢查器把它記為 `Rand` 效果。要得到某個範圍內的隨機 `Int`，請使用下面的 `Rand::nextInt(min, max)`，它的 `max` 不包含在內。

```onion
val r: Double = OnionMath::random()          // [0.0, 1.0)
val n: Int = Rand::nextInt(1, 11)            // 1 to 10
```

<!-- en: 09882c8a58 -->
### OnionMath::signum / OnionMath::signumFloat

數的符號（`-1.0`、`0.0` 或 `1.0`）：

```onion
val s: Double = OnionMath::signum(-5.0)   // -1.0
```

<!-- en: d6ff0e3f1b -->
### OnionMath::toRadians / OnionMath::toDegrees

角度單位換算：

```onion
val rad: Double = OnionMath::toRadians(180.0)  // pi
val deg: Double = OnionMath::toDegrees(OnionMath::PI)  // 180.0
```

<!-- en: e6af130688 -->
### OnionMath::clamp / OnionMath::clampInt

把值限制在一個範圍內：

```onion
val c1: Double = OnionMath::clamp(15.0, 0.0, 10.0)  // 10.0
val c2: Int = OnionMath::clampInt(-5, 0, 10)        // 0
```

上下界顛倒（`min > max`）時拋出 `IllegalArgumentException`。

<!-- en: deff618c53 -->
### OnionMath::hypot

斜邊長度，中間過程不會上溢或下溢：

```onion
val h: Double = OnionMath::hypot(3.0, 4.0)  // 5.0
```

<!-- en: 7281490c57 -->
### OnionMath 的常數

```onion
val pi: Double = OnionMath::PI  // 3.14159...
val e: Double = OnionMath::E    // 2.71828...
```

<!-- en: 8828aa5fd1 -->
## Origin

文字中的一個位置（`onion.Origin`），使錯誤能夠說明出在哪裡。

- `source` 是任意文字：檔案路徑、URL、`"<stdin>"`。
- 行號和欄號從 1 開始。欄號為 `0` 表示只知道行號。

```onion
import { onion.Origin; }

val o = Origin::at("access.log", 12, 5)
println(o.describe())          // access.log:12:5

val lineOnly = Origin::atLine("data.json", 4)
println(lineOnly.describe())   // data.json:4
println(lineOnly.hasColumn())  // false
```

<!-- en: 1594158736 -->
### Origin::at / Origin::atLine / Origin::spanning

- `at(source, line, column)`：一個字元
- `atLine(source, line)`：一行，沒有欄號
- `spanning(source, line, column, span)`：`span` 個字元

<!-- en: bbffcf46bf -->
### origin.onLine / origin.inSource

逐行讀取文字時，位置是相對於那一行的。`onLine` 把它換成在整個文字中的行，`inSource` 把它換到另一個來源。

```onion
Origin::at("log.txt", 1, 3).onLine(40).describe()   // log.txt:40:3
```

<!-- en: e36b7dfd41 -->
### origin.describe

回傳 `file:line:column`；只知道行時回傳 `file:line`。編輯器可以據此跳轉。`toString` 回傳同樣的內容。

<!-- en: 5cbb1dbc18 -->
## Pair

`onion.Pair[A, B]` 是由兩個值組成的記錄，每個值有自己的型別：`record Pair[A, B](first: A, second: B)`。`xs.zip(ys)` 回傳它的清單。

```onion
def minMax(xs: List[Int]): Pair[Int, Int] = new Pair(xs.min(), xs.max())

val (low, high) = minMax([3, 1, 2])
println(high - low)                              // 2

foreach (name, age) in ["Ann", "Bob"].zip([30, 25]) {
  println(name + " " + (age + 1))                // Ann 31, Bob 26
}
```

如果兩個值各有含義，請宣告一個記錄，為它們命名。

<!-- en: 0c293c152f -->
## Outcome 與 Defect

讀取外部資料的結果：一個值，或者無法讀取的**全部**原因。`Outcome[T]` 是值或 `Defect`（缺陷）的清單，`isOk()` 和 `isBad()` 說明是哪一種。

`Defect` 說明三件事：

- 在文字中的位置：`origin()`，在 `hasOrigin()` 為 true 時可用
- 在值中的位置：`path()`
- 期望的內容和實際的內容

```onion
import { onion.Outcome; onion.Defect; onion.Origin; }

val d = Defect::at(Origin::atLine("config.json", 4), "port", "Int", "\"http\"")
println(d.describe())     // config.json:4: port: expected Int, found "http"
println(d.hasOrigin())    // true -- it knows where in config.json

val missing = Defect::of("name", "String", "absent")
println(missing.describe())     // name: expected String, found absent
println(missing.hasOrigin())    // false -- a missing key has no position to point at
```

<!-- en: e30da5af93 -->
### 為什麼不用 Result？

`Result` 在第一個錯誤處停止。當記錄有三個欄位出錯時，`Outcome` 的 `zip` 會報告全部三個：

```
Ok(f)   zip Ok(x)   = Ok(f(x))
Bad(d1) zip Ok(_)   = Bad(d1)
Ok(_)   zip Bad(d2) = Bad(d2)
Bad(d1) zip Bad(d2) = Bad(d1 ++ d2)     <- the reason this type exists
```

```onion
val a: Outcome[JInteger] = Outcome::bad(Defect::of("x", "Int", "p"))
val b: Outcome[JInteger] = Outcome::bad(Defect::of("y", "Int", "q"))
println(a.zip(b) { p, q -> p + q }.defects().size)   // 2, not 1
```

`bind` 在第一個錯誤處停止，因為下一步可能需要這個值。`do[Outcome]` 使用 `bind`。

<!-- en: f3f7dd11e0 -->
### 讀取多個值

`all` 回傳全部的值，或者全部的缺陷。如果讀取成功的值本身就有用（例如日誌檔案），請使用 `values` 和 `defects`：

```onion
val os: List[Outcome[JInteger]] =
  [Outcome::ok(1), Outcome::bad(Defect::of("a", "Int", "x")), Outcome::ok(3)]

println(Outcome::values(os).size)    // 2
println(Outcome::defects(os).size)   // 1
println(Outcome::all(os).isOk())     // false
```

<!-- en: d53554cffa -->
### 巢狀讀取與逐行讀取的位置

`under` 在每個缺陷的路徑前加上前綴。`onLine` 把一行之內的位置換成在整個文字中的行。

```onion
o.under("address")     // "city" becomes "address.city"
o.onLine(40)           // a defect at line 1 of a fragment becomes line 40 of the file
```

<!-- en: de35329e5b -->
## Shape

文字與具型別的值之間的對應關係（`onion.Shape`）。`Shape[T]` 把文字讀成 `T`，大多數 shape 還能寫回文字。[指南](../guide/shapes.md)從頭講起。

```onion
import { onion.Shape; onion.Shapes; onion.Outcome; }

val r = pointShape.parse("3,4")
if r.isOk() { println(r.get()) }
println(pointShape.print(pt))
```

<!-- en: 4846e113ac -->
### 有意區分的兩條定律

```
L1  round-trip      parse(print(v)) == Ok(v)     guaranteed wherever print exists
L2  normalization   print(parse(t)) == t         false in general
```

第二條定律常常不成立：`"007"` 是正確的 `Int`，但寫回時是 `"7"`。兩條都滿足的 shape 稱為*無損*的。

<!-- en: 2979458d6c -->
### canPrint

回傳 `print` 是否可用。分組之間有 `\s+` 的正規表示式只能讀取，因為空白有許多種寫法。

<!-- en: 4a5b67dfc0 -->
### printable

`printable(v)` 回傳該 shape 能否寫出 `v` 並讀回同樣的值。預設情況下所有值都可以。如果有些值不行，例如比欄寬更長的名稱，請覆寫它。

建置時會試用一些 `printable` 接受的樣本值。讀回後不相同的值是 **E0114**。

<!-- en: 9ea621455a -->
### describe

`describe()` 說明該 shape 讀取什麼，例如 `re"\d+-\d+"`。錯誤訊息用它來稱呼 shape。

<!-- en: 9fab0260a2 -->
### 組成部分的失敗會累積

從 `"abc,def"` 讀取兩個 `Int` 組成部分會報告**兩個**缺陷，而不只是第一個。

<!-- en: 4ec23a3029 -->
### 無損的 shape 與透鏡

無損的 shape 修改檔案中的一個值，其他位元組全部保持不變。`isLossless()` 回傳一個 shape 是否無損。

```onion
val r   = file"app.conf".readLossless(configShape).get()
val out = r.edit { v -> v.copy(port = 9090) }.render()
// diff app.conf out  ->  one changed line
```

| 呼叫 | 結果 |
|---|---|
| `shape.parseLossless(text)` | `Lossless[T]`：值，以及它周圍的 `Residue`（註解、空白、鍵的順序） |
| `r.value()`, `r.residue()` | 這兩個部分 |
| `r.withValue(v)`, `r.edit { v -> ... }` | 換成另一個值後的結果 |
| `r.render()` | 還原成文字。只有您修改過的部分會重新寫出 |
| `shape.printLossless(value, residue)` | 由這兩者得到的文字。residue 必須來自同一個 shape |

檔案開頭的位元組順序標記（BOM）也會保留。

`Shapes::config` 和 `Shapes::yaml` 建立 `shape name = config` 和 `shape name = yaml` 背後的無損 shape。`Shapes::regex` 和 `Shapes::json` 建立 `shape name = re"..."` 和 `shape name = json` 背後的 shape。

`config` 文字每行一個 `key = value`：

- 以第一個 `=` 分開。它兩邊的空白可以隨意，空行會被忽略。
- 以 `#` 開頭的行是註解。值後面不能寫註解：`host = a.com  # main` 會把 `host` 讀成 `"a.com  # main"`。
- 值兩端的空白會去掉。雙引號可以保留空白：`name = "  padded  "`。引號內只有 `\"` 和 `\\` 是跳脫，因此 `\n` 仍是兩個字元。
- 只有兩端帶空白或以 `"` 開頭的文字，`print` 才會加上引號。
- 缺少結尾的 `"`，或中間有未跳脫的 `"`，都是 `Defect`。

<!-- en: 20c2177991 -->
### 結構化 JSON 與 JSON Schema

json shape 的組成部分可以是：

- 純量、列舉、`java.time` 的值、`BigDecimal`、`BigInteger`、`UUID` 或 `URI`
- 宣告了 json shape 的記錄
- 由以上型別組成的 `List[T]` 或 `Map[String, T]`
- 以上任意型別的 `T?`：鍵可以不存在，也可以是 `null`

內部的缺陷帶有路徑，例如 `actions[2].owner`。

`jsonSchema()` 以文字形式給出 json shape 的 JSON Schema。它適用於 LLM 的結構化輸出：物件不允許多餘的鍵，`required` 列出既不是 `T?` 也沒有預設值的每個組成部分。

```onion
val schema = Json::parse(summaryShape.jsonSchema())   // embed in a request body
```

- 只有 json shape 的 `hasJsonSchema()` 為 true。其他 shape 的 `jsonSchema()` 拋出 `UnsupportedOperationException`。
- `shape.describe("owner", "Who does it")` 在 schema 中加入一個組成部分的說明。shape 中沒有的名稱會得到 `IllegalArgumentException`。
- `Shapes::ofClass(type)` 回傳類別所宣告的 shape，或列舉、日期等的內建 shape。
- `Shapes::json(names, tags, nested, build, explode)` 不用記錄就能建立 shape。它供編譯器使用。

<!-- en: 5e3c5fd15e -->
### 組合方法

| 呼叫 | 結果 |
|---|---|
| `shape.eachLine(text)` | 每行一個 `Outcome[T]`，無論好壞。用 `Outcome::values` 和 `Outcome::defects` 分開 |
| `shape.lines()` | 每行一個值的 `Shape[List[T]]`；有一行出錯就失敗 |
| `shape.sepBy(separator)` | 由分隔符隔開的值的 `Shape[List[T]]`；有一個值出錯就失敗 |
| `shape.list()` | JSON 陣列的 `Shape[List[T]]`，僅用於 json shape |
| `shape.xmap(forward, backward)` | 透過雙向的兩個函式得到另一種型別的 shape |
| `shape.orElse(other)` | 自己讀取失敗時用 `other` 讀取，寫出時用自己 |

<!-- en: adffaadfc7 -->
## Scalars 模組

嚴格地讀取數字和布林值（`onion.Scalars`）。Onion 為 `from re"..."` 和 `shape` 派生的解析器使用它。

<!-- en: 84b77bd3ee -->
### 為什麼不用 `Boolean::parseBoolean`？

`Boolean::parseBoolean` 把 `"true"` 以外的一切都變成 `false`，包括 `"yes"` 和 `"1"`。`Scalars::toBoolean` 則會拋出例外：

```onion
Scalars::toBoolean("TRUE")     // true
Scalars::toBoolean("false")    // false
Scalars::toBoolean("yes")      // throws IllegalArgumentException
Scalars::isBoolean("yes")      // false -- check before you call toBoolean
```

<!-- en: 4fe91e5b29 -->
### Scalars::read

按標籤所指的型別讀取文字：`String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、`Short` 或 `Byte`。錯誤的文字得到 `Defect`，而不是例外：

```onion
import { onion.Scalars; onion.Outcome; }

val port: Outcome[Object] = Scalars::read("Int", "8080", null, "port")
println(port.get())                                    // 8080

val bad: Outcome[Object] = Scalars::read("Int", "http", null, "port")
println(bad.defects().get(0).describe())                // port: expected Int, found http
```

第三個引數是文字的 `Origin` 或 `null`。第四個是要寫在缺陷裡的路徑。

<!-- en: 276dbd6898 -->
### Scalars::coerce

對已經讀取的值（例如來自 `Json` 或 `Yaml`）做同樣的事。種類不同的值是缺陷：

```onion
Scalars::coerce("Int", 8080, null, "port")        // Outcome::ok(8080)
Scalars::coerce("Int", "8080", null, "port")      // Outcome::ok(8080) -- numeric string still parses
Scalars::coerce("Int", [1, 2], null, "port")      // a defect: expected Int, found an array
```

<!-- en: fb4e7c0cc6 -->
### Scalars::isStrictDecimal 與 Scalars::integral

`read` 和 `coerce` 所依據的兩項檢查。

```onion
Scalars::isStrictDecimal("1.5e3")   // true: sign, digits, fraction, exponent
Scalars::isStrictDecimal("NaN")     // false, like "Infinity", "1.5f" and "0x1p3"
Scalars::integral(42, 0L, 255L)     // 42
Scalars::integral(42.5, 0L, 255L)   // null: not a whole number
Scalars::integral(300, 0L, 255L)    // null: outside the range
```

- `isStrictDecimal(text)`：普通十進位數或科學計數法的數為 true。`null` 為 false。
- `integral(n, min, max)`：`n` 是 `[min, max]` 內的整數時，以 `Long` 回傳，否則為 `null`。數字絕不會因溢位或截斷變成另一個數。

<!-- en: 799dd66e80 -->
## 函式介面

用於 lambda 和閉包的內建函式型別。用箭頭書寫：`Int -> Int`、`(Int, Int) -> Int`、`() -> Int`，可為 null 時寫作 `(Int -> Int)?`。在 Java 看來，它們是介面 `onion.Function0` 到 `Function10`。可以用 `f(args)` 呼叫，它是 `f.call(args)` 的簡寫。

<!-- en: 4f105d636d -->
### Function0

沒有參數的函式：

```onion
val func: () -> Int = () -> { return 42; }
val result: Int = func()
```

<!-- en: c262a3065c -->
### Function1

有一個參數的函式：

```onion
val double: Int -> Int = (x: Int) -> { return x * 2; }
val result: Int = double(5)
```

<!-- en: cfe8a39d0b -->
### Function2

有兩個參數的函式：

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val result: Int = add(3, 7)
```

<!-- en: ca6227d2c9 -->
### Function3 到 Function10

有 3 到 10 個參數的函式也是同樣的寫法。

<!-- en: 774910e20e -->
## 包裝類別

Java 中對應原始型別的類別，名稱以 `J` 開頭。

<!-- en: 59ee7071bd -->
### JInteger

Integer 的操作：

```onion
val i: Int = JInteger::parseInt("42")
val s: String = JInteger::toString(42)
val max: Int = JInteger::MAX_VALUE
val min: Int = JInteger::MIN_VALUE
```

<!-- en: 2b119dbffa -->
### JLong

Long 的操作：

```onion
val l: Long = JLong::parseLong("1234567890")
val s: String = JLong::toString(1234567890L)
```

<!-- en: 0ac454b1e9 -->
### JDouble

Double 的操作：

```onion
val d: Double = JDouble::parseDouble("3.14")
val s: String = JDouble::toString(3.14)
```

<!-- en: 99c111638e -->
### JBoolean

Boolean 的操作：

```onion
val b: Boolean = JBoolean::parseBoolean("true")
val s: String = JBoolean::toString(true)
```

<!-- en: 019b45d330 -->
## 常用的 Java 類別

Java 標準函式庫中經常使用的類別。

<!-- en: cd55abbab6 -->
### String

字串操作（無需匯入）：

```onion
val text: String = "Hello, World!"
val upper: String = text.toUpperCase()
val lower: String = text.toLowerCase()
val length: Int = text.length()
val sub: String = text.substring(0, 5)
val contains: Boolean = text.contains("World")
val starts: Boolean = text.startsWith("Hello")
val ends: Boolean = text.endsWith("!")
val first: Char = text[0]            // the character at an index
foreach c in text { print(c) }       // walks the characters
```

<!-- en: d88112b478 -->
### StringBuilder

高效地建立字串：

```onion
import { java.lang.StringBuilder; }

val builder: StringBuilder = new StringBuilder()
builder.append("Hello")
builder.append(" ")
builder.append("World")
val result: String = builder.toString()
```

<!-- en: 58f7c59c99 -->
### ArrayList

動態陣列：

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]
list.add("First")
list << "Second"  // Using << operator
val size: Int = list.size()
val item: Object = list.get(0)
list.remove(0)
val empty: Boolean = list.isEmpty()
```

<!-- en: 7a23a7504c -->
### HashMap

鍵值 map：

```onion
import { java.util.HashMap; }

val map: HashMap[String, String] = new HashMap[String, String]
map.put("key1", "value1")
map.put("key2", "value2")
val value: Object = map.get("key1")
val has: Boolean = map.containsKey("key1")
val size: Int = map.size()
```

<!-- en: f4f635fdd3 -->
### File

檔案操作：

```onion
import { java.io.File; }

val file: File = new File("data.txt")
val exists: Boolean = file.exists()
val isFile: Boolean = file.isFile()
val isDir: Boolean = file.isDirectory()
val name: String = file.getName()
val path: String = file.getPath()
val length: Long = file.length()
```

<!-- en: 327916afe8 -->
### BufferedReader

讀取文字：

```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

val reader: BufferedReader = new BufferedReader(
  new FileReader("file.txt")
)

var line: String? = null
while (line = reader.readLine()) != null {
  IO::println(line)
}

reader.close()
```

<!-- en: 4ececc4c8f -->
### BufferedWriter

寫入文字：

```onion
import {
  java.io.BufferedWriter;
  java.io.FileWriter;
}

val writer: BufferedWriter = new BufferedWriter(
  new FileWriter("output.txt")
)

writer.write("Hello, World!")
writer.newLine()
writer.close()
```

<!-- en: 9a75f1a219 -->
## Range

區間字面值 `a..b`（含末尾）和 `a..<b`（不含末尾）背後的執行階段的型別，即 `onion.Range`。它是 `Iterable[Int]`，所以可以直接用在 `foreach` 中，也能使用 [`Iterable` 的方法](#iterable-methods)。它自己還有幾個成員：

```onion
val r = 2..5                 // Range(2..<6), inclusive endpoint folded in
r.start()                    // 2, the first value
r.endExclusive()             // 6, one past the last value (works the same for a..<b)
r.isEmpty()                  // false
r.size()                     // 4
r.contains(3)                // true
r.contains(9)                // false
r.toString()                 // "Range(2..<6)"; empty ranges print "Range(empty)"

foreach i: Int in r { IO::println(i) }   // 2 3 4 5

val evens = (1..10).filter { x -> x % 2 == 0 }   // a List[Int]: [2, 4, 6, 8, 10]
evens.size                   // 5
```

<!-- en: 50f8371691 -->
### 其他值的範圍

兩個端點不都是 `Int` 時，得到 `onion.Interval` 的某個類別：

| 寫法 | 型別 | 用於 `foreach` |
|---|---|---|
| `1L..n`（與 `Long` 並列的 `Int` 會被加寬） | `Interval.Longs` | 可以 |
| `'a'..'z'` | `Interval.Chars` | 可以 |
| `from..to`，兩個 `LocalDate` | `Interval.Days` | 可以，一次一天 |
| `0.0..<1.0` | `Interval.Doubles` | 不可以 |
| 任何其他 `Comparable` 的兩個值 | `Interval[T]` | 不可以 |

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 01-31, 02-01
(from..<from.plusDays(15)).step(7)      // once a week: a List of 01-30, 02-06, 02-13
(from..<from.plusDays(15)).size         // 15
0.5 in 0.0..<1.0                        // true
"m" in "a".."n"                         // true: any Comparable
```

- 它們都有 `start()`、`end()`、`isInclusive()`、`isEmpty()` 和 `contains(x)`，`in` 呼叫的就是最後這個。
- 能用於 `foreach` 的還有 `size`、`step(n)` 以及下面的方法。
- 兩個端點之間沒有順序時，例如 `1.."x"`，是 E0000。
- 編譯器為它們呼叫 `Interval::longs`、`Interval::doubles`、`Interval::chars`、`Interval::days` 和 `Interval::of`。`Interval::of(a, b, true)` 就是 `a..b`，`false` 則不含結尾。

<!-- en: a485820ff8 -->
## Lazy

`xs.lazy` 把任何 `Iterable` 的值一個一個地給出，只在有人要下一個值時才計算（`onion.Lazy`）。當某一步很慢、值很多，或者值沒有盡頭時，請使用它：

```onion
val hit = (1..1000).lazy.map { id -> id * id }.find { n -> n > 50 }   // 64, after 8 steps
Lazy::iterate(1) { n -> n * 2 }.takeWhile { n -> n < 100 }.toList     // [1, 2, 4, 8, 16, 32, 64]
val fib = Lazy::iterate(new Pair(0, 1)) { (a, b) -> new Pair(b, a + b) }.map { (a, _) -> a }
fib.take(6).toList                                                    // [0, 1, 1, 2, 3, 5]

var page = 0
val rows = Lazy::generate { page++; if page > 3 { null } else { [page, page * 10] } }.flatMap { p -> p }
rows.toList                                                           // [1, 10, 2, 20, 3, 30]
```

- 以下步驟回傳另一個 `Lazy`，此時還不做任何工作：`map`、`filter`、`filterNot`、`mapNotNull`、`flatMap`、`take`、`drop`、`takeWhile`、`dropWhile`、`distinct`、`chunked`、`zip`、`onEach`。
- `foreach` 和 `Iterable` 的其他所有方法才真正執行工作，每次都從頭開始。`toList` 會保留結果。
- `Lazy::iterate(first) { x -> next }` 沒有盡頭。`Lazy::generate { ... }` 在第一個 `null` 處結束。`Lazy::of(xs)` 就是 `xs.lazy`。
- 對沒有盡頭的 Lazy，只能要求有答案的東西：`take(n)`、`find`、`first`、`any`。`toList` 或 `sum` 永遠不會回傳。

<!-- en: cd2c65da63 -->
## Iterable 的方法

每個 `Iterable` 都有的方法：區間、`Deque`、`m.values()`、`List`、`Set`。它們在 prelude 中用 Onion 寫成，無需匯入。接收者不能是 `null`。它們取代了 `onion.Iterables` 類別，見[遷移到 1.0](../migration/pre-1.0.md)。

```onion
val r = 1..5
r.toList()                                  // [1, 2, 3, 4, 5]; a new mutable List
r.map((x: Int) -> x * 2)                    // [2, 4, 6, 8, 10]; a new mutable List
r.filter((x: Int) -> x % 2 == 0)            // [2, 4]; a new mutable List
r.foldl(0, (acc: Int, x: Int) -> acc + x)   // 15; the start value when there are no elements
r.exists((x: Int) -> x > 4)                 // true if at least one element is accepted
r.forAll((x: Int) -> x > 0)                 // true if every element is accepted (true when empty)
```

- `foldl` 從左到右進行：`f(f(f(init, x1), x2), x3)`。
- `exists` 和 `forAll` 遇到能決定結果的第一個元素就停止。
- 在 `filter`、`exists` 和 `forAll` 中，回傳 `null` 的述詞算作 `false`。
- 也可以使用尾隨 lambda：`r.map { x -> x * 2 }`、`r.foldl(0) { acc, x -> acc + x }`。

<!-- en: 02b1369ce9 -->
### 分組、排序及其他

它們的作用與 `List` 的同名方法相同。接收者保持不變。

```onion
val r = 1..5
r.groupBy(x -> x % 2)                               // {1=[1, 3, 5], 0=[2, 4]}
r.groupBy(x -> x % 2, x -> x * 10)                  // {1=[10, 30, 50], 0=[20, 40]}; what each element adds
r.countBy(x -> x % 2)                               // {1=3, 0=2}
r.partition(x -> x > 3)                             // [[4, 5], [1, 2, 3]]
r.sortedBy(x -> -x)                                 // [5, 4, 3, 2, 1]
r.sortedByDescending(x -> x)                        // [5, 4, 3, 2, 1]
r.sortedWith((a, b) -> b - a)                       // [5, 4, 3, 2, 1]
r.maxBy(x -> x % 4)                                 // 3
r.minBy(x -> x % 4)                                 // 4
r.sumBy(x -> x * 2)                                 // 30
r.count(x -> x > 3)                                 // 2
r.find(x -> x > 3)                                  // 4
r.flatMap(x -> [x, x])                              // [1, 1, 2, 2, ...]
r.mapNotNull(x -> if x > 3 { x } else { null })     // [4, 5]
r.associateBy(x -> "k" + x)                         // {k1=1, k2=2, ...}
r.associateWith(x -> x * x)                         // {1=1, 2=4, ...}
r.toMap(x -> new Pair(x, x * x))                    // {1=1, 2=4, ...}
r.join(", ")                                        // "1, 2, 3, 4, 5"
r.reduce((a, b) -> a * b)                           // 120
r.fold(100, (a, x) -> a + x)                        // 115; the same as foldl
r.first()                                           // 1
r.last()                                            // 5
r.take(2)                                           // [1, 2]
r.drop(2)                                           // [3, 4, 5]
r.takeLast(2)                                       // [4, 5]
r.dropLast(2)                                       // [1, 2, 3]
r.scan(0, (a, x) -> a + x)                          // [0, 1, 3, 6, 10, 15]
r.takeWhile(x -> x < 3)                             // [1, 2]
r.dropWhile(x -> x < 3)                             // [3, 4, 5]
r.chunked(2)                                        // [[1, 2], [3, 4], [5]]
r.windowed(4)                                       // [[1, 2, 3, 4], [2, 3, 4, 5]]
r.windowed(3, 2)                                    // [[1, 2, 3], [3, 4, 5]]; each window starts 2 later
r.zipWithNext((a, b) -> b - a)                      // [1, 1, 1, 1]; without a function, pairs of neighbours
r.splitAt(2)                                        // Pair([1, 2], [3, 4, 5])
r.zip(["a", "b"]).size                              // 2 pairs: Pair(1, a), Pair(2, b)
r.zip(["a", "b"], (n, s) -> s + n)                  // [a1, b2]
r.withIndex()                                       // {0=1, 1=2, ...}
r.mapIndexed((i, x) -> i * x)                       // [0, 2, 6, 12, 20]
r.forEachIndexed((i, x) -> println(i + ": " + x))
r.onEach(x -> println(x))                           // calls the function, then gives the elements on
r.indexOfFirst(x -> x > 3)                          // 3
r.lazy()                                            // the same values, one at a time: see Lazy above
r.indexOfLast(x -> x < 3)                           // 1; -1 when no element is accepted
r.findLast(x -> x < 3)                              // 2; null when no element is accepted
r.reverse()                                         // [5, 4, 3, 2, 1]
r.reversed()                                        // the same; works on Java 17 too
r.filterIsInstance(Circle::class)                   // the elements that are a Circle, as a List[Circle]
r.distinct()                                        // [1, 2, 3, 4, 5]
r.distinctBy(x -> x % 2)                            // [1, 2]; the first element for each key
r.parallelMap(x -> x * x)                           // [1, 4, 9, 16, 25]; as map, several at a time
r.filterNot(x -> x > 3)                             // [1, 2, 3]
r.chunkWhile((a, b) -> b % 3 != 0)                  // [[1, 2], [3, 4, 5]]; a new list starts where it is false
r.combinations(2)                                   // [[1, 2], [1, 3], ...]; each way to choose 2, 10 in all
r.permutations()                                    // each order of the elements; n! lists, so for a few elements only
r.maxOf(x -> x * 2)                                 // 10; the value, where maxBy gives the element
r.minOf(x -> x * 2)                                 // 2; null when there are no elements, as for maxOf
r.toSet()                                           // the elements as a Set
r.any(x -> x > 4)                                   // true; the same as exists
r.all(x -> x > 4)                                   // false; the same as forAll
r.none(x -> x > 9)                                  // true
r.averageBy(x -> x * 2)                             // 6.0
r.mkString("-")                                     // "1-2-3-4-5"
r.contains(3)                                       // true
r.isEmpty()                                         // false
r.isNotEmpty()                                      // true
```

`maxBy`、`minBy`、`find`、`first`、`last` 和 `reduce` 在這裡回傳 `T?`：沒有這樣的元素時為 null。`take`、`takeWhile` 和 `first` 只讀取必要的部分。

具有自然順序的元素可以排序，數值可以求平均值。沒有元素時，`min` 和 `max` 拋出 `NoSuchElementException`，`average` 為 `0.0`：

```onion
val r = 1..5
r.sorted()              // [1, 2, 3, 4, 5]
r.sortedDescending()    // [5, 4, 3, 2, 1]
r.min()                 // 1
r.max()                 // 5
r.minOrNull()           // 1
r.maxOrNull()           // 5
r.isSorted()            // true; false when an element is greater than the next
r.average()             // 3.0
```

可能為 null 的元素，以及表格的行：

```onion
val found: List[Int?] = [1, null, 3]
val known: List[Int] = found.filterNotNull()    // [1, 3]
[[1, 2], [3, 4]].transpose()                    // [[1, 3], [2, 4]]; rows of different lengths throw
```

<!-- en: 649832d2be -->
### List 或 Set 上的 `map`、`filter` 和 `toList`

`List` 和 `Set` 有自己的 `map`、`filter` 或 `toList`。呼叫的是哪一個，取決於接收者宣告的型別：

| 宣告的型別 | `map`, `filter` | `toList` |
|---------------|-----------------|----------|
| `Set`、`HashSet`、`TreeSet` 或其他 Set 類別 | 新的 `Set` | 新的 `List` |
| 其他所有型別：`List`、`ArrayList`、`Range`、`ArrayDeque`、`Iterable` 等 | 新的 `List` | 新的 `List` |

<!-- en: e20263a5ab -->
### 集合的方法回傳可以修改的新集合

在值上呼叫的所有集合方法都是如此：`xs.take(2)`、`m.keys()`、`s.union(t)`。接收者從不改變。巢狀的結果（`groupBy`、`partition`、`zip`、`chunked`）也是新的，並且可以修改。

```onion
val xs: List[Int] = [1, 2, 3]
val ys = xs.map { x -> x * 2 }
ys.add(8)                           // ys is [2, 4, 6, 8]; xs is unchanged
```

- **Java 自己的不可變工廠是例外。** 它們回傳的集合不能修改。
- **需要只讀的結果時，**請包裝它：`java.util.Collections::unmodifiableList(xs.take(2))`。

`exists`、`forAll` 和 `foldl` 對所有接收者都相同。

<!-- en: d371f72d27 -->
### `fold`、`reduce` 和 `foldl` 從您給的值開始

`xs.fold(init, f)`、`xs.reduce(init, f)` 和 `foldl` 的結果是初始值，或者 `f` 回傳的值。初始值是非 null 的原始型別，並且 lambda 只回傳原始型別時，結果不會是 null，把它指派給 `Int` 不會出現 `[W0015]`：

```onion
val total: Int = xs.fold(0) { a, b -> a + b }        // no warning
val t: Int = keys.fold(0) { a, k -> m.get(k) }      // [W0015]: Map.get can return null
```

回傳 `null` 的 lambda 仍會得到 `[W0012]`，可為 null 的初始值（`Int?`）仍是 `E0070`。lambda 回傳 `m.get(k)` 之類的 Java 值時、函式值不是 lambda 時，以及使用 `Objects::requireNonNullElse` 等其他泛型靜態方法時，`[W0015]` 仍會出現。

<!-- en: d9ec230867 -->
### 對 List 排序

```onion
val xs: List[Int] = [3, 1, 2]
xs.sort()                             // [1, 2, 3]; a new mutable List, xs is unchanged
xs.sort((a, b) -> b - a)              // xs is now [3, 2, 1]: java.util.List's own method, in place
val ys = xs.sort((a, b) -> a - b)     // [E0000]: that method returns void
```

- `xs.sort()` 使用元素的自然順序。元素必須是 `Comparable`：`[new Object()].sort()` 是編譯錯誤。
- 要按某個鍵得到排序後的副本，請使用 `xs.sortedBy { x -> key }`。

<!-- en: 6106aa0628 -->
## Option 模組

由 `onion.Option` 提供。

- `Option::some(value)` / `Option::none()` / `Option::of(value)`
- `opt.isDefined()` / `opt.isEmpty()` / `opt.get()`：`get()` 對 `None` 拋出 `NoSuchElementException`
- `opt.getOrElse(defaultValue)` / `opt.orElseGet(() -> default)` / `opt.orNull()`
- `opt.orElseThrow()` / `opt.orElseThrow(() -> customException)`
- `opt.orElse(otherOption)`
- `opt.map(f)` / `opt.flatMap(f)` / `opt.filter(predicate)` / `opt.forEach(action)`
- `opt.contains(value)` / `opt.exists(predicate)`
- `opt.fold(() -> ifEmpty, v -> ifPresent)`：歸結為一個值
- `opt.toList()`：沒有元素或只有一個元素的清單

<!-- en: 49fd21b570 -->
## Result 模組

由 `onion.Result` 提供。

- `Result::ok(value)` / `Result::err(error)`
- `Result::ofNullable(value, errorIfNull)` / `Result::trying(operation)`
- `Result::all(results)`：依序給出包含所有值的 `Ok`，或第一個 `Err`：`Result::all(lines.map(parse))`
- `res.isOk()` / `res.isErr()` / `res.get()` / `res.getError()`：`get()` 對 `Err` 拋出例外，`getError()` 對 `Ok` 拋出例外
- `res.map(f)` / `res.mapError(f)` / `res.flatMap(f)` / `res.toOption()`
- `res.getOrElse(default)` / `res.orElseGet(() -> default)` / `res.orNull()`
- `res.getOrThrow()` / `res.getOrThrow(e -> customException)`：拋出其中的錯誤（不是 `Throwable` 時會先包裝），或者拋出 map 後的例外
- `res.forEach(action)` / `res.forEachError(action)`
- `res.fold(e -> ifErr, v -> ifOk)`：歸結為一個值
- `res.recover(e -> value)` / `res.recoverWith(e -> otherResult)`：從 `Err` 恢復
- `res.exists(predicate)` / `res.toList()`
- 按情況做模式比對：`case o: Result.Ok` / `case e: Result.Err`，然後用 `o.value()` / `e.error()` 取值，型別引數與被比對的值相同。包含這兩個 case 的 `match` 就是窮盡的（見[比對巢狀的 Java 型別](../guide/control-flow.md#matching-nested-java-types)）。`Option.Some`/`Option.None` 和 `Outcome.Ok`/`Outcome.Bad` 的比對方式相同。

<!-- en: fd906bcfc4 -->
## Future 模組

由 `onion.Future` 提供，表示非同步計算。

<!-- en: 53885aa99e -->
### 建立 Future

```onion
// Already completed with a value
val done: Future[Int] = Future::successful(42)

// Already failed
val fail: Future[Int] = Future::failed(new RuntimeException("error"))

// Run async on background thread
val async: Future[String] = Future::async { compute() }

// Async with exception handling
val safe: Future[Int] = Future::asyncThrowing {
  riskyOperation()
}

// Delay
val delayed: Future[Void] = Future::delay(1000L)  // 1 second
```

延遲為零或負數時立即完成，因此即使期限已過，`Future::delay(deadline - Timing::millis())` 也是安全的。

**在 Java 21 或更高版本上，`Future::async` 的每個任務都有一個虛擬執行緒。** 可以有數萬個任務同時等待，任務也可以 `await` 由它啟動的其他任務。

- 在 Java 21 之前，任務共用執行緒，每個核心一個。在這種環境中，請減少互相等待的任務，或者使用 `Concurrent::pool`。
- `ONION_JAVA_OPTS=-Donion.future.virtualThreads=false` 會恢復使用共用執行緒。
- 在任何版本上，`Future::delay` 等待時都不占用執行緒。

<!-- en: b949229f49 -->
### 轉換方法

```onion
val f: Future[Int] = Future::successful(10)

// Transform the value
f.map((x: Int) -> { return x * 2; })  // Future[Int] = 20

// Chain async operations
f.flatMap((x: Int) -> { return Future::successful(x + 1); })

// Filter (fails if predicate false)
f.filter((x: Int) -> { return x > 0; })

// Alias for flatMap (used by do notation)
f.bind((x: Int) -> { return Future::successful(x); })
```

<!-- en: 248f8a1954 -->
### 錯誤處理

```onion
val f: Future[Int] = Future::failed(new RuntimeException("oops"))

// Recover with value
f.recover((e: Throwable) -> { return 0; })

// Recover with another Future
f.recoverWith((e: Throwable) -> { return Future::successful(42); })

// Transform error
f.mapError((e: Throwable) -> { return new CustomException(e); })
```

<!-- en: 0ccd2f943c -->
### 回呼

```onion
val f: Future[String] = Future::async { "result" }

f.onSuccess((value: String) -> { IO::println(value); })
f.onFailure((error: Throwable) -> { IO::println(error); })
f.onComplete(
  (value: String) -> { IO::println("ok: " + value); },
  (error: Throwable) -> { IO::println("err: " + error); }
)
```

<!-- en: bd61b33385 -->
### 阻塞操作

```onion
val f: Future[Int] = Future::successful(42)

f.await()              // Block and get result (throws on failure)
f.awaitTimeout(5000L)  // Block with timeout in ms
f.getOrElse(0)         // Get result or default on failure
```

<!-- en: 8dcb41015d -->
### 時間限制

`f.timeout(limit)` 是一個 Future，如果 `f` 沒有及時得到結果，它就以 `TimeoutException` 失敗。與 `awaitTimeout` 不同，它不會阻塞任何東西，因此可以在鏈中給出應對：

```onion
val price: Future[Int] = Future::async { askShop() }
  .timeout(duration"2s")          // or timeout(2000L), in milliseconds
  .recover { e -> 0 }
```

任務本身不會停止，只是不再等待它的結果。

<!-- en: aa8c88ab94 -->
### 查詢狀態

```onion
f.isCompleted()  // true if done (success or failure)
f.isSuccess()    // true if completed successfully
f.isFailure()    // true if completed with error
```

這些方法是**非阻塞的**，報告的是 future *目前*的狀態。因此，仍在執行的 future 的 `isSuccess()` 和 `isFailure()` 都是 `false`。要等待結果，請使用 `await()`/`getOrElse()`（或 `onSuccess`/`onFailure`/`recover`），不要輪詢 `isFailure()`。

<!-- en: 0c0dba28b0 -->
### 組合多個 Future

```onion
val f1: Future[Int] = Future::successful(1)
val f2: Future[Int] = Future::successful(2)

// Zip into tuple-like array
f1.zip(f2)  // Future[List[Object]] = [1, 2]

// Race: first to complete wins
f1.race(f2)

// Wait for all
Future::all(f1, f2, f3)  // Future[List[Int]] = [1, 2, 3]
Future::all([f1, f2, f3])  // same, but takes a List[Future[T]] built at runtime

// First to complete
Future::first(f1, f2, f3)  // or a List[Future[T]]
```

<!-- en: 1458b55daf -->
### 轉換

```onion
val f: Future[Int] = Future::successful(42)

f.toOption()  // Option[Int] - Some(42) or None (blocks)
f.toResult()  // Result[Int, Throwable] (blocks)
f.underlying() // Java CompletableFuture for interop

// The reverse direction: wrap a Java CompletableFuture as a Future
val cf: java.util.concurrent.CompletableFuture[Int] = someJavaApi()
val wrapped: Future[Int] = Future::fromCompletableFuture(cf)
```

<!-- en: f3f2542bf9 -->
### 對 do 記法的支援

Future 可以與 do 記法一起使用，按順序組合非同步操作：

```onion
val result: Future[Int] = do[Future] {
  x <- Future::async { fetchA() }
  y <- Future::async { fetchB(x) }
  yield x + y
}
```

<!-- en: 9a0e5bb037 -->
## Rand 模組

產生隨機數的工具，由 `onion.Rand` 提供。

<!-- en: fd0b8e8a06 -->
### Rand::nextInt / nextLong / nextDouble / nextBoolean

產生隨機數：

```onion
val randomInt: Int = Rand::nextInt()            // Random Int
val randomLong: Long = Rand::nextLong()         // Random Long
val randomDouble: Double = Rand::nextDouble()   // 0.0 to 1.0
val randomBool: Boolean = Rand::nextBoolean()   // Random Boolean
```

<!-- en: 260ca54a1c -->
### Rand::nextInt（指定範圍）

產生某個範圍內的隨機整數：

```onion
val dice: Int = Rand::nextInt(6) + 1      // 1 to 6
val percent: Int = Rand::nextInt(100)     // 0 to 99
val d20: Int = Rand::nextInt(1, 21)       // 1 to 20 (min, exclusive max)
```

`max` 不包含在內，與 `a..<b`、Java 的 `ThreadLocalRandom` 和 Kotlin 的 `Random.nextInt(from, until)` 相同。因此 `Rand::nextInt(0, xs.size)` 是 `xs` 的有效索引。`OnionMath` 中 `max` 包含在內的 `randomInt` 已被移除（見 `docs/migration/pre-1.0.md`）。

<!-- en: 5ccd910845 -->
### Rand::nextLong（指定範圍）

產生某個範圍內的隨機 Long：

```onion
val bigId: Long = Rand::nextLong(1000000L)   // 0 to 999999
```

<!-- en: 5ef452e222 -->
### Rand::nextDouble（指定範圍）

```onion
val small: Double = Rand::nextDouble(10.0)         // 0.0 to 10.0
val ranged: Double = Rand::nextDouble(1.0, 2.0)    // 1.0 to 2.0
```

<!-- en: d933328eb5 -->
### Rand::choice

從清單中隨機選一個元素：

```onion
val colors: List[String] = ["red", "green", "blue"]
val picked: String = Rand::choice(colors)
```

<!-- en: ad08dd44ae -->
### Rand::shuffle

回傳打亂順序的清單副本：

```onion
val cards: List[String] = ["A", "B", "C", "D"]
val shuffled: List[String] = Rand::shuffle(cards)
```

<!-- en: 9f6d727c0c -->
### Rand::sample

從清單中不放回地隨機選出 `n` 個不同的元素：

```onion
val deck: List[String] = ["A", "B", "C", "D", "E"]
val hand: List[String] = Rand::sample(deck, 3)   // 3 distinct cards
```

`choice`、`shuffle` 和 `sample` 的最後一個引數可以是 `java.util.Random`。種子相同時，每次執行都會作出同樣的選擇：

```onion
val random = new java.util.Random(42L)
val order = Rand::shuffle(["A", "B", "C"], random)
```

<!-- en: 125e1f55e5 -->
### Rand::uuid

產生隨機的 UUID 字串：

```onion
val id: String = Rand::uuid()   // e.g. "3fa85f64-5717-4562-b3fc-2c963f66afa6"
```

<!-- en: 439935e02b -->
### Rand::token

產生無人能猜到的機密文字，用於重設連結或 API 金鑰：

```onion
val token: String = Rand::token()      // 43 characters, safe in a URL; 256 random bits
val short: String = Rand::token(16)    // from 16 random bytes, the least it accepts
```

<!-- en: a84aa96b84 -->
## Assert 模組

測試用的斷言，由 `onion.Assert` 提供。失敗時拋出 `AssertionError`。

<!-- en: 281ddcbb66 -->
### 基本斷言

```onion
Assert::isTrue(x > 0)
Assert::isFalse(list.isEmpty())
Assert::equals(expected, actual)
Assert::notEquals(a, b)
```

每個斷言都有一個多載，最後一個引數是自訂的失敗訊息：

```onion
Assert::isTrue(x > 0, "x must be positive")
Assert::isFalse(hasErrors, "must not have errors")
Assert::equals(expected, actual, "expected and actual should match")
Assert::notEquals(a, b, "a and b should differ")
```

`Assert::equals` 比較多行文字時，會顯示哪些行不同：

```text
The texts differ from line 4 on (- expected, + actual):
    ...
    b
    c
  - d
  + D
    e
```

<!-- en: 20506b35a2 -->
### 關於 null 的斷言

```onion
Assert::notNull(result)
Assert::isNull(errorMessage)
```

它們也接受自訂的失敗訊息：

```onion
Assert::notNull(result, "result must not be null")
Assert::isNull(errorMessage, "errorMessage should be null")
```

<!-- en: 444763b0ee -->
### 主動失敗

```onion
if invalidState {
  Assert::fail("Should not reach here")
}
```

<!-- en: 88e3f657bb -->
## Timing 模組

測量時間的工具，由 `onion.Timing` 提供。

<!-- en: a906f44dcf -->
### 取得目前時間

```onion
val startNanos: Long = Timing::nanos()     // High-precision (System.nanoTime)
val startMillis: Long = Timing::millis()   // Wall clock (System.currentTimeMillis)
```

<!-- en: 1c33f4b282 -->
### 測量經過的時間

```onion
val start: Long = Timing::nanos()
// ... some operation ...
val elapsedNs: Long = Timing::elapsedNanos(start)      // Elapsed in nanoseconds
val elapsedMs: Double = Timing::elapsedMs(start)       // Elapsed in milliseconds (double, sub-ms precision)
val elapsedMillis: Long = Timing::elapsedMillis(start) // Elapsed in milliseconds since a Timing::millis() start
```

<!-- en: 8e9a6bc8b7 -->
### 格式化時間

```onion
val nanos: Long = 1234567890L
val formatted: String = Timing::formatNanos(nanos)   // "1.23s"
// Output formats: "123ns", "45.67us", "12.34ms", "1.23s"

val millis: Long = 125000L
val formattedMs: String = Timing::formatMillis(millis)  // "2m5s"
// Output formats: "500ms", "1.23s", "2m30s"
```

<!-- en: 209b21562f -->
### 休眠

```onion
Timing::sleep(1000L)        // Sleep for 1000 milliseconds
Timing::sleepNanos(500000L) // Sleep for 500,000 nanoseconds
```

時長為零或負數時立即回傳，因此即使期限已過，`Timing::sleep(deadline - Timing::millis())` 也是安全的。

<!-- en: 21faf9bec4 -->
### 測量函式的執行時間

```onion
// Measure and print execution time, return result
val result: Int = Timing::measure { expensiveOperation() }
// Prints: "Elapsed: 123.45ms"
val result2: Int = Timing::measure("task") { expensiveOperation() }
// Prints: "task: 123.45ms"

// Same, but for a function that returns nothing
Timing::measureVoid { expensiveOperation() }
// Prints: "Elapsed: 123.45ms"
Timing::measureVoid("task") { expensiveOperation() }
// Prints: "task: 123.45ms"

// Get execution time in nanoseconds without printing
val timeNanos: Long = Timing::time { expensiveOperation() }
```

<!-- en: ce3d5cd8bf -->
## Log 模組

向標準錯誤輸出日誌行，每行帶有時間和級別（`onion.Log`）。

```onion
Log::info("listening", ["port": 8080])
Log::warn("slow answer", ["ms": 1240, "path": path])
Log::error("could not save " + id, e)      // the stack trace follows
Log::debug("cache: " + cache)              // hidden unless asked for
```

```text
2026-12-22T09:25:23.120+09:00 INFO  listening port=8080
```

每個級別都接受一條訊息，或者一條訊息加上由欄位組成的 `Map`。`warn` 和 `error` 還接受例外；`error` 可以同時接受欄位和例外。

顯示什麼由環境變數決定，不需要修改程式：

| 變數 | 取值 | 預設值 |
|---|---|---|
| `ONION_LOG` | `debug`, `info`, `warn`, `error`, `off` | `info` |
| `ONION_LOG_FORMAT` | `text`、`json`（每行一個物件） | `text` |

- 在程式中，`Log::setLevel("debug")` 和 `Log::setFormat("json")` 的作用相同，並且優先。
- `Log::isEnabled("debug")` 告訴您某一行是否會顯示。可以用它跳過耗費資源的處理。
- 訊息或欄位中的換行會寫成 `\n`，因此來自外部的文字無法偽造日誌行。
- 在 JSON 中，日誌行自己的鍵是 `time`、`level`、`message` 和 `error`。與它們同名的欄位寫成 `field.<name>`。

<!-- en: ba6138c321 -->
## Strings 模組

字串工具（`onion.Strings`，自動匯入）：

```onion
Strings::split("a,b,c", ",")          // List[String] ["a","b","c"]
"a, b;c".split(re"[,;]\s*")         // List[String] ["a","b","c"]: the parts between the matches
Strings::splitRegex("a1b2c", "[0-9]") // List[String] ["a","b","c"]
Strings::split("a,b,,", ",")          // ["a","b","",""]: trailing empty fields are kept
Strings::join(parts, "-")             // arrays or Lists
Strings::upper(s)
Strings::lower(s)
Strings::trim(s)
Strings::replace(s, "a", "b")
Strings::replaceRegex(s, "[0-9]+", "#")
Strings::startsWith(s, p)
Strings::endsWith(s, p)
Strings::contains(s, sub)      // sub may be one character
Strings::padLeft(s, 8, '0')
Strings::padRight(s, 8, ' ')
Strings::repeat(s, 3)
Strings::times("=", 40)     // the same as "=" * 40
```

大小寫和檢查：

```onion
Strings::capitalize("hello")             // "Hello"
Strings::decapitalize("Hello")           // "hello"
Strings::capitalizeWords("a b c")        // "A B C"
Strings::toCamelCase("user_name")        // "userName"; also from `user-name`, `user name`, `UserName`
Strings::toPascalCase("user_name")       // "UserName"
Strings::toSnakeCase("HTTPServerPort")   // "http_server_port"
Strings::toKebabCase("userName")         // "user-name"
Strings::equalsIgnoreCase(a, b)
Strings::containsIgnoreCase(s, sub)
Strings::count("banana", "a")            // 3
Strings::count("a1b2", (c) -> c.isDigit()) // 2, also `"a1b2".count { c -> c.isDigit() }`
Strings::filter("a1b2", (c) -> c.isDigit()) // "12"
Strings::map("ab", (c) -> c.toUpperCase()) // [A, B], a List
Strings::all("42", (c) -> c.isDigit())    // true: every character passes; also `any`
Strings::any("a1", (c) -> c.isDigit())    // true
Strings::isEmpty("")  // true
Strings::isBlank("   ")  // true
Strings::reverse("abc")                  // "cba"
Strings::lines("a\nb\r\nc")              // List[String] ["a","b","c"]
```

文字的四個方法接受正規表示式字面值：

```onion
Strings::matches("a1", re"\w+")                       // true: the whole text; also "a1".matches(re"\w+")
Strings::findAll("a1b22", re"\d+")                    // ["1", "22"]
Strings::replaceAll("a1b22", re"\d+", "#")            // "a#b#"; `$1` is the first group
Strings::replaceAll("a1b22", re"\d+", (m) -> "<" + m[0] + ">")   // "a<1>b<22>"
```

字元有自己的檢查方法：`c.isDigit()`、`c.isLetter()`、`c.isLetterOrDigit()`、`c.isWhitespace()`、`c.isUpperCase()`、`c.isLowerCase()`、`c.toUpperCase()`、`c.toLowerCase()`，以及 `c.digit()`：它把 `'7'` 的值作為 `Int` 回傳（不是數字時為 -1）。`'a'.code()` 是 97。

整形與拆分：

```onion
Strings::removePrefix("unhappy", "un")   // "happy"
Strings::substringBefore("a.tar.gz", ".")      // "a", also "a.tar.gz".substringBefore("."); the whole text when there is no separator
Strings::substringAfter("a.tar.gz", ".")       // "tar.gz"
Strings::substringBeforeLast("a.tar.gz", ".")  // "a.tar"
Strings::substringAfterLast("a.tar.gz", ".")   // "gz"
Strings::take("2026-12-24", 4)           // "2026", also "2026-12-24".take(4); n is clamped
Strings::drop("2026-12-24", 5)           // "12-24"
Strings::takeLast("2026-12-24", 2)       // "24"
Strings::dropLast("2026-12-24", 3)       // "2026-12"
Strings::takeWhile("12px", (c) -> c.isDigit()) // "12", also "12px".takeWhile { c -> c.isDigit() }
Strings::dropWhile("12px", (c) -> c.isDigit()) // "px"
Strings::toList("abc")                   // ['a', 'b', 'c'], a List[Char]
Strings::removeSuffix("running", "ing")  // "runn"
Strings::truncate("hello world", 8, "...")   // "hello..."
Strings::center("hi", 6, '*')            // "**hi**"
Strings::ifBlank("   ", "default")       // "default"
Strings::words("  a  b  c ")             // List[String] ["a","b","c"]
Strings::chars("abc")                    // List ["a","b","c"]
Strings::substring("hello", 1)  // "ello"
Strings::substring("hello", 1, 3)  // "el"
Strings::slice("hello", 1..3)            // "ell", what "hello"[1..3] calls; throws outside the string
Strings::indexOf("hello", "l")  // 2
Strings::lastIndexOf("hello", "l")  // 3
```

解析，輸入無效時拋出 `NumberFormatException`（`"not an integer: \"abc\""`）。規則與下面 null 安全的形式相同，也可以寫成 `"42".toInt()`：

```onion
Strings::toInt("42")
Strings::toLong("100")
Strings::toDouble("3.14")
```

null 安全的解析（回傳 `null` 或備用值，而不是拋出例外）：

```onion
Strings::toIntOrNull("42")               // 42, or null if not an int
Strings::toLongOrNull("100")
Strings::toDoubleOrNull("3.14")
Strings::toIntOr("nope", 0)              // 0
```

`toDoubleOrNull` 只接受普通的十進位數或科學記數法（`3.14`、`-2.5e10`）；`1d`、`0x1p3`、`NaN`、`Infinity` 等 Java 字面值形式回傳 `null`。

其中大多數也是字串的方法：`s.capitalize()`、`s.padLeft(8, '0')`。Java 的 `String` 有一些同名的方法，在值上呼叫時執行的是 Java 的方法：

| 在值上呼叫 | 作用 | `Strings::` 形式 |
|---|---|---|
| `s.split(",")` | 引數是正規表示式，回傳 `String[]`，丟棄末尾的空欄位 | 引數是普通文字，回傳 `List`，保留空欄位 |
| `s.substring(10)` 超出末尾 | 拋出例外 | 回傳 `""` |
| `s.lines()`, `s.chars()` | 回傳 Java 的串流 | 回傳 `List` |
| `s.repeat(-1)` | 拋出例外 | 回傳 `""` |
| `s.isBlank()` | 把所有 Unicode 空格都算作空白，例如 U+2003 | 只把 `trim()` 會去掉的字元算作空白 |
| `s.isEmpty()`, `s.trim()`, `s.contains(x)`, `s.startsWith(x)`, `s.endsWith(x)`, `s.indexOf(x)`, `s.lastIndexOf(x)`, `s.replace(a, b)`, `s.equalsIgnoreCase(x)` | `s` 來自 Java 且為 `null` 時拋出 `NullPointerException` | 把 `null` 當作空文字或不存在的文字 |

`parts.join("-")` 把 `null` 元素寫成 `null`。`Strings::join(parts, "-")` 遇到它會拋出 `NullPointerException`。

<!-- en: ca51fe9223 -->
## Files 模組

檔案讀寫（`onion.Files`）。在任何 JDK 和平台上，文字都按 UTF-8 讀寫。要使用其他編碼，請給 `Files::readText(path, charset)` 和 `Files::writeText(path, content, charset)` 傳入 `java.nio.charset.Charset`：

```onion
Files::readText("path.txt")            // whole file as String
Files::readLines("path.txt")           // List[String]
Files::eachLine("big.log") { line -> count(line) }   // for a large file: one line in memory at a time
Files::writeText("out.txt", content)
Files::writeLines("out.txt", lines)    // List[String] -> one line per entry
Files::appendText("out.txt", content)  // appends, creating the file if needed
Files::readBytes(path) / Files::writeBytes(path, bytes)
Files::list("dir")                     // List of entry names
Files::listFiles("dir")                // List of java.io.File entries
Files::glob("dir", "*.on")             // glob-matched names
Files::walk("dir")                     // every file under dir, recursively: relative paths, sorted
Files::delete(path) / Files::exists(path)
Files::isFile(path) / Files::isDirectory(path)
Files::mkdirs(path)                    // creates dir + missing parents
Files::withTempDir { dir -> build(dir) } // a temporary directory for the block, deleted afterwards
Files::replaceText(path, text)         // replaces the file in one step: no reader sees half of it
Files::createTempDir("report")         // a new, empty temporary directory; returns its path
Files::deleteDir(path)                 // deletes the directory and everything in it
Files::size(path)                      // Long, size in bytes (0 if missing)
Files::lastModified(path)              // Long, epoch milliseconds for DateTime (0 if missing)
Files::copy(src, dst)                  // replaces dst if it exists
Files::move(src, dst)                  // rename; replaces dst if it exists
Files::copyDir(src, dst)               // recursive directory copy; rejects dst inside/equal to src
```

處理路徑：檔名、父目錄、串接和副檔名：

```onion
Files::getFileName("a/b/c.txt")        // "c.txt"
Files::getParent("a/b/c.txt")          // "a/b"
Files::getAbsolutePath("a/b/c.txt")    // absolute path resolved against the cwd
Files::joinPath("a/b", "c.txt")        // "a/b/c.txt"
Files::ext("report.txt")               // "txt"   (extension, keyword-safe name)
Files::stem("report.txt")              // "report"
Files::withExtension("report.txt", "md")   // "report.md"
```

<!-- en: d6828b2a70 -->
### 監視檔案

`Files::watch(path)` 告訴您哪些檔案有變化：可以是一個目錄及其下的所有內容，也可以是一個檔案：

```onion
Files::watch("src") { changes ->       // runs for each group of changes, and does not return
  println("changed: " + changes)       // changed: [main.on, util/text.on]
}
```

不給動作時，它給出一個 `FileWatcher`，在您要求時才等待：

```onion
try (val watcher = Files::watch("src")) {
  val changes = watcher.next()         // waits; the changed files, sorted
  val more = watcher.next(1000L)       // an empty list when nothing changes in a second
}
```

- 清單裡是新增、修改或刪除的檔案，名稱與 `Files::walk` 給出的相同。
- 一起保存的檔案出現在同一個清單裡。
- 以點開頭的內容會被略去：`.git`、編輯器的交換檔案。
- `watcher.close()` 會結束另一個執行緒中的 `next()`，結果是空清單。
- 在網路驅動器和容器的掛載目錄中也能使用。它每秒大約查看檔案十次，檔案很多時次數更少。

<!-- en: 477fe20f4b -->
## Resources 模組

Onion 帶前綴的字串字面值背後的函式（`onion.Resources`）。它們在預設的靜態匯入清單中，所以這些工廠函式不加限定就能呼叫，與對應的字面值完全一樣：

```onion
Resources::file(path)                  // same as file"path" / file(path), a FileResource
Resources::http(url)                   // same as http"url" / http(url), an HttpResource
Resources::re(pattern)                 // same as re"pattern" / re(pattern), a compiled Pattern
Resources::duration(text)              // same as duration"text" / duration(text), a java.time.Duration
```

`file"x"` 會改寫成不加限定的呼叫 `file("x")`；路徑是變數時，直接使用函式形式（`file(pathVariable)`）。字面值和函式完全等價。`http"…"` / `http(url)` 和 `re"…"` / `re(pattern)` 也是如此。

`duration"1h30m"` 是一段時長，用單位 `w`、`d`、`h`、`m`、`s` 和 `ms` 書寫。不是時長的字面值是編譯錯誤（E0131）。來自外部的文字請用 `Format::parseDuration` 讀取，它給出 `null` 而不是拋出例外。以下呼叫接受時長：

```onion
Timing::sleep(duration"1.5s")
val cleanup = Concurrent::every(duration"1m") { store.purge() }
Future::delay(duration"200ms")
f.timeout(duration"2s")
f.awaitTimeout(duration"2s")
Http::request("GET", url).timeout(duration"5s")
```

<!-- en: f6463ae8a4 -->
## FileResource

`file"…"` 字面值（動態形式為 `file(path)`）背後的物件，由 `onion.Resources::file` 回傳。它把一個路徑和這個檔案的讀寫操作放在一起，呼叫哪個讀取方法，就決定了怎樣解析：

```onion
val f = file"data.csv"
f.path()                               // the underlying path string, "data.csv"
f.exists()                             // Boolean

f.text()                               // whole file as String (UTF-8)
f.lines()                              // List[String]
f.eachLine { line -> println(line) }   // each line, without loading the whole file
f.json()                               // parsed JSON value (see Json::parse)
f.csv()                                // List of List of String (see Csv::parse)
f.xml()                                // Xml::parseBytes of the file
f.toml()                               // Toml::parse of the text
f.yaml()                               // Yaml::parse of the text
f.csvRows()                            // List of Map, header -> value (see Csv::parseWithHeader)

f.write("new content")                 // replaces the file's contents
f.append("more\n")                     // appends, creating the file if needed
```

上面固定的讀取方法只能把檔案讀成那幾種形式，`read(shape)` 則沒有這個限制：怎樣解析由您傳入的 `Shape[T]` 決定。讀取失敗時，得到的 `Defect` 會帶上這個檔案的路徑，因此能看出是*哪個檔案*：

```onion
val o: Outcome[Config] = file"app.json".read(shape)     // Outcome[T], not an exception
```

`readLossless(shape)` 是對應的無損版本，也就是設定 lens 的讀取部分。它與 `Lossless::edit`/`render` 配合，就地改寫一個值，同時保留註解、空格和鍵的順序：

```onion
val lossless: Outcome[Lossless[Config]] = file"app.conf".readLossless(shape)
```

`eachLine(shape)` 每行讀取一個值，既保留解析成功的行，也保留失敗的行的 `Defect`，每個 `Defect` 都標明它在檔案中的行：

```onion
val results: List[Outcome[Row]] = file"data.log".eachLine(shape)
```

<!-- en: 3c6d2b71f4 -->
## Json 模組

解析和產生 JSON（`onion.Json`）。中間表示是普通的 Java `Map`/`List`/純量（`String`/`Long`/`Double`/`Boolean`/`null`）：

```onion
val obj = Json::parse("{\"name\": \"kota\"}")
Json::getString(obj, "name")           // a String?: null if absent; also getInt/getDouble/getBoolean
Json::stringify(obj)
Json::stringifyPretty(obj)

// Building a value to stringify
val m = Json::object()                 // empty Map
m.put("x", 1)
Json::stringify(m)                     // {"x":1}
val a = Json::array()                  // empty List, for JSON array values

// A non-finite Double/Float (NaN, +/-Infinity) stringifies as the JSON literal `null` --
// JSON has no token for one, and Json::parse can never produce one either
Json::stringify(0.0d / 0.0d)           // "null"

// A record serializes as a JSON object of its components, in declaration order,
// recursing into nested records/Lists/Maps the same way a Map's values already do.
record Point(x: Int, y: Int)
Json::stringify(new Point(1, 2))       // {"x":1,"y":2}

// A Set or a Java array is a JSON array too, in iteration order
Json::stringify(args.toList)           // ["a","b"]; Json::stringify(args) gives the same

// Navigable wrapper: index with [] and convert with as-methods
val v = Json::value(jsonText)
v["users"][0]["name"].asString()
```

`getString`/`getInt`/`getLong`/`getDouble`/`getFloat`/`getBoolean`/`getShort`/`getByte` 回傳boxing的值，鍵不存在或型別不符時為 `null`。把它直接指派給非 null 的原始型別會拋出 `NullPointerException`。`getStringOr`/`getIntOr`/`getLongOr`/`getDoubleOr`/`getFloatOr`/`getBooleanOr(obj, key, default)` 則回傳原始型別，並帶有明確的備用值：

```onion
val obj = Json::parse("{}")
Json::getIntOr(obj, "missing", 42)     // 42, no NPE
Json::getStringOr(obj, "name", "anon") // "anon"
```

對 `Json::value` 的包裝值來說，鍵不存在或索引越界時得到的是裝著 null 的 `Value`，而不是例外。因此 `v["users"][99]["name"]` 這樣的鏈在轉換之前都是安全的，最後的 `asString()`/`asInt()` 等回傳 `null`/`0`/`false`。遇到小數（`3.7`）或超出型別範圍的數時，`asInt()`/`asLong()` 也回傳 `0`，絕不會回傳截斷或繞回的值。`Value` 還有 `isNull()`（內部的值是否為 `null`）、`size()`（陣列或物件的元素數，其他情況為 `0`）和 `raw()`（內部的 `Map`/`List`/純量/`null`）。

`Json::parseOrNull(json)` 與 `Json::parse(json)` 相同，但輸入格式有誤時回傳 `null`，而不是拋出 `Json.JsonParseException`。適合把解析失敗當作「沒有值」、而不必單獨處理的情況：

```onion
val obj = Json::parseOrNull("not json")   // null, no exception
```

巢狀最多 512 層。更深的輸入會引發 `Json.JsonParseException`（"Nesting too deep"），因此 `parseOrNull` 對它回傳 `null`。

需要處理格式有誤的輸入時，`Json.JsonParseException` 除了通常的 `message()`，還有 `getPosition()`，即解析停止處的字元偏移量：

```onion
try {
  Json::parse("{bad json")
} catch e: Json.JsonParseException {
  IO::println(e.message() + " at offset " + e.getPosition())
}
```

`Json::asObject(obj)` 和 `Json::asArray(obj)` 是對普通 `Map`/`List` 表示的型別安全轉換：執行階段的型別相符時回傳轉換為 `Map`/`List` 的引數，否則回傳 `null`。`Json::get`、`Json::parse` 或 `Json::parseOrNull` 回傳 `Object` 之後，要把它當作 Map/List 走訪時很方便：

```onion
val obj = Json::parse("{\"tags\": [\"a\", \"b\"]}")
val tags = Json::asArray(Json::get(obj, "tags"))   // List, or null if "tags" wasn't an array
```

<!-- en: 0e54a302f9 -->
## Yaml 模組

按照設定檔的用法讀寫 YAML 1.2（`onion.Yaml`）。得到的值與 `Json` 相同：映射是 `LinkedHashMap`，序列是 `ArrayList`，純量對應同樣的 Java 型別。超出 `Long` 的整數是 `BigInteger`。

| 能讀取的內容 | 範例 |
|---|---|
| 巢狀的映射和序列 | `services:` 下面的 `web:`，`- name: a` |
| 用括號書寫的集合，也可以跨多行 | `[a, b]`、`{x: 1}`，因此也包括 JSON |
| 區塊文字 | `run: \|` 保留換行，`>` 把各行連線起來；後面可以加 `-` 和 `+` |
| 錨點、別名與合併 | `&base`, `*base`, `<<: *base` |
| 一個串流中的多個文件 | `Yaml::parseAll` |

不能讀取的內容會得到帶行號的錯誤，絕不會遺失資料：標籤（`!!str 5`、`!Ref x`）、鍵上的錨點、作為鍵的映射或序列、寫了兩次的鍵，以及只有一個純量的文件。

<!-- en: 263ecad1bc -->
### Yaml::parse

```onion
val data = Yaml::parse("name: Alice\nage: 30\ntags: [admin, dev]\n") as Map[String, Object]
println(data["age"])                     // 30, a Long
println(data["tags"])                    // [admin, dev], an ArrayList
val text = Yaml::parse(Files::readText("compose.yaml"))
val same = file"compose.yaml".yaml()     // the same, shorter
```

`Yaml::parse` 讀取一個文件；出現第二個文件就是錯誤。空文字得到空的映射。`Yaml::parseAll(text)` 把所有文件讀入 `List`，並略去沒有內容的文件：

```onion
val manifests = Yaml::parseAll("kind: Service\n---\nkind: Deployment\n")   // two maps
```

| 值 | 型別 |
|---|---|
| 空、`null`、`~` | `null` |
| `true`, `false` | `Boolean` |
| `42`, `-7` | `Long` |
| `3.14`, `1e3` | `Double` |
| `"..."` | `String`，可使用 `\n` 和 `\u00e9` 等跳脫 |
| `'...'` | `String`，保持原樣；`''` 是一個 `'` |
| 其他任何內容 | `String` |

- 空格後的 `#` 開始一段註解，但在引號內不是：`a: 1 # note` 是數字 1，`b: 'q # no'` 是文字 `q # no`。
- 鍵也可以用同樣的方式加引號：`'a: b': 1` 的鍵是 `a: b`。
- 不是 YAML 的文字拋出 `Yaml.YamlParseException`；`getLine()` 是從 1 開始的行號。`Yaml::parseOrNull(text)` 則回傳 `null`。

```onion
try {
  Yaml::parse("no colon here")
} catch e: Yaml.YamlParseException {
  IO::println(e.message() + " at line " + e.getLine())
}
```

<!-- en: 395609b69d -->
### Yaml::stringify

寫出 `Map` 或 `List`。巢狀的內容縮排兩格，空的寫成 `{}` 或 `[]`：

```onion
val service: Map[String, Object] = ["image": "nginx", "ports": ["80:80"], "env": ["DEBUG": true]]
println(Yaml::stringify(service))
// image: nginx
// ports:
//   - "80:80"
// env:
//   DEBUG: true
```

讀回來會變成別的值的鍵或文字會加上引號：含有 `:` 或 `#` 的，看起來像數字或布林值的，以 `[`、`*` 等指示符開頭的。頂層的純量、`null`、NaN 或無窮大拋出 `IllegalArgumentException`。

<!-- en: 658cbd029b -->
### 往返保證

對於 `Yaml::parse` 回傳的每個 `Map` 或 `List`，`Yaml::parse(Yaml::stringify(m))` 都等於 `m`。對於帶有 `derive!(Yaml)` 的記錄，`fromYaml(toYaml(v)) == v`。

<!-- en: 420b91fc2a -->
### 與 `derive!(Yaml)` 一起使用

`derive!(Yaml)` 為扁平的記錄加上 `toYaml` 和 `fromYaml`；文字不符合時，`fromYaml` 回傳 `null`。見[記錄 — derive!](specification.md#derive-record-serde-derivation)。

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val cfg = new ServerConfig("localhost", 8080, false)
val yaml = cfg.toYaml()
// "host: localhost\nport: 8080\ndebug: false\n"

val cfg2 = ServerConfig::fromYaml(yaml)   // ServerConfig? — null on parse/convert failure
```

- `fromYamlList(text)` 讀取記錄的清單，並跳過不符合的元素。
- `derive!(Json, Yaml)` 同時加上兩種格式：

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

val u = new User("ko", 3)
val viaJson = User::fromJson(u.toJson())   // == u
val viaYaml = User::fromYaml(u.toYaml())  // == u
```

<!-- en: b30db183f3 -->
## Toml 模組

讀寫 TOML 1.0，即 `onion.toml`、`Cargo.toml` 和 `pyproject.toml` 的格式（`onion.Toml`）。TOML 1.1 新增的內容也能讀取，例如跨多行的行內表。

| TOML | Onion |
|---|---|
| 表、行內表 | `LinkedHashMap[String, Object]` |
| 清單、`[[tables]]` | `ArrayList[Object]` |
| 文字、整數、浮點數、布林值 | `String`, `Long`, `Double`, `Boolean` |
| 日期、時間、兩者、帶時差的兩者 | `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime` |

```onion
val data = Toml::parse("title = \"x\"\n[server]\nport = 8080\n")
val server = data["server"] as Map[String, Object]
println(server["port"])                     // 8080, a Long
val project = file"onion.toml".toml()       // reads a file
```

- 不是 TOML 的文字拋出 `Toml.TomlParseException`；`getLine()` 是行號。`Toml::parseOrNull(text)` 則回傳 `null`。
- 要把檔案讀成記錄，並報告每一處錯誤，請使用 [`shape doc = toml`](../guide/shapes.md)。

`Toml::stringify(table)` 寫出 `Map`。巢狀的 map 寫成 `[tables]`，map 的清單寫成 `[[tables]]`：

```onion
val table: Map[String, Object] = ["name": "x", "server": ["port": 8080], "jobs": [["id": 1], ["id": 2]]]
println(Toml::stringify(table))
// name = "x"
//
// [server]
// port = 8080
//
// [[jobs]]
// id = 1
//
// [[jobs]]
// id = 2
```

TOML 沒有 null。值為 `null` 的項目會被略去，清單中的 `null` 拋出 `IllegalArgumentException`。

<!-- en: dc1c197032 -->
## Xml 模組

讀寫 XML（`onion.Xml`），例如訂閱摘要、發票或 `pom.xml`。

```onion
val feed = Xml::parse("<feed><item id=\"1\"><title>First</title></item></feed>")
foreach item in feed.all("item") {
  println("" + item.attribute("id") + ": " + item.textOf("title"))     // 1: First
}
val pom = file"pom.xml".xml()                   // reads a file, in the encoding it names
```

`Xml::parse` 回傳根元素，型別為 `Xml.Element`：

| 方法 | 結果 |
|---|---|
| `e.name()` | 帶前綴的名稱，例如 `svg:rect` |
| `e.attribute(name)`, `e.attributes()` | 一個屬性（或 `null`），或全部屬性的 `Map` |
| `e.child(name)` | 直接位於其中、具有該名稱的第一個元素，或 `null` |
| `e.children()`, `e.children(name)` | 直接位於其中的元素，全部或具有該名稱的 |
| `e.all(name)` | 其中具有該名稱的所有元素，不論多深 |
| `e.text()` | 其中的全部文字 |
| `e.textOf(name)` | `child(name)` 的文字，或 `null` |
| `e.nodes()` | 直接位於其中的元素和文字，按順序 |

要寫出 XML，先建立元素。屬性或節點可以是任何值；`&` 和 `<` 會被跳脫：

```onion
val order = new Xml.Element("order", ["id": 7], [new Xml.Element("note", ["fast & safe"])])
println(Xml::stringify(order))      // <order id="7"><note>fast &amp; safe</note></order>
println(Xml::pretty(order))         // the same over several lines
```

- 可以安全地讀取陌生人給出的 XML。`Xml::parse` 從不開啟文字中提到的檔案或位址，並拒絕文字自行定義的實體。
- 不是 XML 的文字拋出 `Xml.XmlParseException`；`getLine()` 是行號。`Xml::parseOrNull(text)` 則回傳 `null`。
- `Xml::parseBytes(bytes)` 按文件指明的編碼讀取位元組，例如 Shift_JIS。
- `Xml::escape(text)` 為程式自行串接的 XML 跳脫文字。
- 註解和處理指令會被略去。

<!-- en: 522157c278 -->
## Config 模組

用點號分隔的路徑讀取 JSON 設定，並可用環境變數覆蓋（`onion.Config`）。YAML 或 TOML 請使用 [`Yaml`](#yaml-module) 或 [`Toml`](#toml-module)：

```onion
val config = Config::loadJson("config.json")          // reads + parses a JSON file
val config2 = Config::parseJson("{\"port\": 8080}")   // parses a JSON string directly

Config::get(config, "database.host")                   // raw value, or null if not found
Config::getString(config, "database.host", "localhost")
Config::getInt(config, "database.port", 5432)         // the default if the number is a fraction or out of Int range
Config::getLong(config, "database.maxConnections", 10L)
Config::getDouble(config, "database.timeout", 30.0)
Config::getBoolean(config, "database.ssl", false)
```

路徑可以穿過物件和清單，其中的數字是清單的索引：

```onion
val config = Config::parseJson("{\"users\": [{\"name\": \"Alice\"}, {\"name\": \"Bob\"}]}")
Config::getString(config, "users.0.name", "unknown")   // "Alice"
```

設定可以是任意的 `Map` 和 `List`，不僅限於解析後的 JSON。用 map 字面值或 Java 的 `HashMap` 建立的 map 也同樣適用。

鍵不存在、索引越界或值的型別不符時，都回傳預設值。數值方法也能讀取寫成文字的數字。`hasPath` 回傳路徑是否存在：

```onion
Config::hasPath(config, "database.host")   // true / false
```

`getEnv` 讀取環境變數。`getWithEnvOverride` 讀取路徑，但設定了環境變數時以環境變數為準：

```onion
Config::getEnv("PORT", "3000")
Config::getWithEnvOverride(config, "database.host", "DB_HOST", "localhost")
```

`Config::env` 按照 JSON shape 把多個環境變數讀入一筆記錄：

```onion
record Settings(databaseUrl: String, workers: Int = 4) { shape doc = json }

val settings = Config::env(Settings::doc())   // DATABASE_URL and WORKERS
```

- 欄位可以是純量、日期、列舉或 `BigDecimal`，不能是清單或記錄。只有 `T?` 或帶預設值的欄位可以省略，空的環境變數視為未設定。
- `IllegalStateException` 會列出所有缺少或型別不符的變數。
- `Config::env(shape, variables)` 則從 map 讀取，用於測試。

<!-- en: 3779ad846f -->
## Csv 模組

內建的 RFC 4180 CSV 解析與產生（`onion.Csv`，自動匯入），支援帶引號的欄位、欄位內的逗號和換行，以及連寫兩次的引號。帶引號的欄位沒有結束時，會拋出 `IllegalArgumentException` 並指出引號開始的行，而不會把剩餘的輸入都吞進去。

```onion
val rows = Csv::parse(text)                  // List of List of String
val recs = Csv::parseWithHeader(text)        // List of Map (header -> value)
                                             // a repeated header keeps its last column;
                                             // a different value in an earlier one throws

Csv::column(rows, 0)                          // one positional column
Csv::columnByName(recs, "age")                // one header-named column

val out  = Csv::stringify(rows)               // rows -> CSV text
val out2 = Csv::stringifyWithHeader(recs)     // records -> CSV (inverse of parseWithHeader)
```

<!-- en: 73c797b55d -->
## Hash 模組

加密雜湊與校驗和（`onion.Hash`）。每個函式對字串的 UTF-8 位元組求雜湊，回傳小寫的十六進位摘要。

```onion
Hash::sha256("password")   // 64-char hex
Hash::sha512(text)         // 128-char hex
Hash::md5(text) / Hash::sha1(text)   // checksums / interop (not collision-safe)
Hash::crc32("123456789")   // "cbf43926", the checksum in a ZIP; it finds accidents, not forgeries
```

要對位元組原樣求雜湊（例如檔案的內容），請使用 `...Bytes` 版本。即使檔案不是 UTF-8 文字，摘要也與 `sha256sum` 一致：

```onion
Hash::sha256Bytes(Files::readBytes("photo.jpg"))   // 64-char hex
Hash::crc32Bytes(Files::readBytes("photo.jpg"))    // 8 hex digits
Hash::md5Bytes(bytes) / Hash::sha1Bytes(bytes) / Hash::sha512Bytes(bytes)
```

對於密碼，請改用下面兩個函式。它們故意做得很慢，並且為每個密碼加鹽：

```onion
val stored = Hash::password("open sesame")       // the text to keep
Hash::checkPassword("open sesame", stored)       // true; false when stored is null
```

像 webhook 那樣用共用金鑰給訊息簽章時，請使用 `Hash::hmacSha256(key, text)`。比較簽章請使用 `Hash::same`，無論兩段文字在哪裡不同，它花費的時間都一樣：

```onion
def isFromPartner(body: String, signature: String, key: String): Boolean =
  Hash::same(Hash::hmacSha256(key, body), signature)
```

`Hash::hmacSha256Bytes(key, bytes)` 用原始位元組的金鑰給原始位元組簽章。

每個摘要函式也是 `String` 的內建擴充方法，因此可以寫成方法鏈，而不是靜態呼叫：

```onion
"password".sha256()        // same as Hash::sha256("password")
"x".base64Encode().sha256().substring(0, 8)   // chains with Codec below
```

`Hash::sha256(text)` 和其他摘要函式把 `null` 文字當作空文字。

<!-- en: f990c6bc26 -->
## Codec 模組

文字的編碼與解碼（`onion.Codec`）：Base64、十六進位和 URL（百分號）形式。

```onion
val enc = Codec::base64Encode("Hello")    // "SGVsbG8="
Codec::base64Decode(enc)                  // "Hello"
Codec::hexEncode("Hi")
Codec::hexDecode("4869")
Codec::urlEncode("a b&c")
Codec::urlDecode(s)
Codec::htmlEscape("<b>T&J</b>")           // "&lt;b&gt;T&amp;J&lt;/b&gt;"; for what a user wrote, shown in a page
Codec::base64UrlEncode("a?b>")            // "YT9iPg", as in a JWT; Codec::base64UrlDecode reads it
```

對於圖片等位元組資料，每種形式都有一對以 `Bytes` 結尾的函式：

| 位元組轉文字 | 文字轉位元組 |
|---|---|
| `Codec::base64EncodeBytes(bytes)` | `Codec::base64DecodeBytes(text)` |
| `Codec::base64UrlEncodeBytes(bytes)` | `Codec::base64UrlDecodeBytes(text)` |
| `Codec::hexEncodeBytes(bytes)` | `Codec::hexDecodeBytes(text)` |

- `base64Decode` 會跳過空白，因此檔案末尾的換行或 `base64` 每 76 個字元的換行都可以直接解碼。開頭的位元組順序標記（以「UTF-8 with BOM」儲存的檔案）也會跳過。
- 解碼器遇到無效輸入時拋出 `IllegalArgumentException` 並說明問題，例如 `invalid Base64 character '!' at index 10`（不可見字元或非 ASCII 字元顯示為 `U+00A0`）或 `invalid % escape at index 3 in "100%zz"`。

它們也是 `String` 的內建擴充方法：

```onion
"Hello".base64Encode().base64Decode()   // "Hello"
"Hi".hexEncode()
"4869".hexDecode()
"a b&c".urlEncode()
s.urlDecode()
```

<!-- en: 532ef96087 -->
## Url 模組

把網址拆開，也能不串接文字就把它組合起來（`onion.Url`）。

```onion
val api = Url::of("https://api.example.com/v1")
val page = api.child("users").child("Ann Lee").withQuery("page", 2)
println(page)                    // https://api.example.com/v1/users/Ann%20Lee?page=2

page.host()                      // "api.example.com"
page.port()                      // 443, the scheme's own when none is written
page.segments()                  // ["v1", "users", "Ann Lee"]
page.query("page")               // "2", or null when it is absent
page.resolve("../groups")        // https://api.example.com/v1/groups
```

| 呼叫 | 結果 |
|---|---|
| `Url::parse(text)` | 該網址；文字不是帶有通訊協定和主機的網址時為 `null` |
| `Url::of(text)` | 同上，但會拋出 `IllegalArgumentException` |
| `u.scheme()`, `u.path()`, `u.fragment()` | 其餘部分。`path` 保持跳脫形式 |
| `u.query()`, `u.queryAll(name)` | 以 `Map` 表示的查詢；重複名稱的所有值 |
| `u.child(name)` | 下一層網址，不含查詢。名稱中的 `/` 會被跳脫；`..` 會被拒絕 |
| `u.withPath(path)`, `u.withFragment(text)` | 換成另一個路徑或片段 |
| `u.withQuery(name, value)`, `u.addQuery(name, value)`, `u.withoutQuery(name)` | 替換、新增或移除一個查詢值 |
| `u.resolve(link)` | 該頁面上的連結所指向的網址 |

`Url` 從不改變：以上每個方法都回傳另一個 `Url`。傳給 `Http` 時用文字：`Http::get(u.toString())`。

<!-- en: b5a6d5288a -->
## Crypt 模組

用雙方都持有的金鑰加密文字或位元組（`onion.Crypt`，AES-256-GCM）。

```onion
val key = Crypt::newKey()                       // make it once, keep it in the environment
val hidden = Crypt::encrypt(key, "4111-1111")   // "v1.l40MPCTK..."
Crypt::decrypt(key, hidden)                     // "4111-1111"
```

- 金鑰不同，或者文字有一個字元被改動時，`Crypt::decrypt` 回傳 `null`。
- 每次呼叫 `Crypt::encrypt` 得到的文字都不同，因此兩個相同的機密看起來並不相同。
- 結果只包含字母、數字、`.`、`-` 和 `_`，可以放進 cookie、URL 或資料庫的欄位。
- 對於位元組，請使用 `Crypt::encryptBytes(key, bytes)` 和 `Crypt::decryptBytes(key, hidden)`。
- 不是金鑰的文字會拋出 `IllegalArgumentException`。
- 對於使用者登入的密碼，請使用 `Hash::password`。它無法還原。

<!-- en: 9c08332662 -->
## Stats 模組

對數值清單的彙總（`onion.Stats`）。`sum` 按元素型別精確計算；其他彙總接受 `List[Int]`、`List[Long]` 或 `List[Double]`，以雙精度計算。

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.sum()             // 100   (an Int; Stats::sum(xs) is the same call)
Stats::average(xs)   // 25.0       Stats::median(xs)   // 25.0
Stats::min(xs) / Stats::max(xs)    // 10.0 / 40.0
Stats::variance(xs) / Stats::stddev(xs)
Stats::percentile(xs, 95.0)          // 38.5, which 95 % of the numbers do not exceed; 50.0 is the median
Stats::mode(["a", "b", "b"])         // "b", the most frequent value; null for an empty list
Stats::correlation([1, 2, 3], [2.0, 4.0, 6.0])   // 1.0; -1.0 when one falls as the other grows
```

`sum` 適用於 `Int`、`Long`、`Double`、`Float`、`BigInteger` 和 `BigDecimal` 的清單（透過 `onion.typeclass.Numeric`）。`Int` 和 `Long` 溢位時拋出 `ArithmeticException`，`BigDecimal` 是精確的，`null` 元素會被跳過。其他元素型別（`Short`、`Number`）的清單是 E0119，請寫 `xs.sumBy { x -> x.doubleValue() }`。要以 `Double` 得到 `Int` 清單的總和，請寫 `(xs.sum() as Double)`。

`xs.min()` 和 `xs.max()` 是另外的方法，屬於清單自己。它們回傳元素型別，清單為空時拋出 `NoSuchElementException`。`Stats::min` 和 `Stats::max` 回傳 `Double`，清單為空時回傳 `0.0`：

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.min()             // 10   (Int — the list's own min, not onion.Stats::min)
Stats::min(xs)       // 10.0 (Double, and 0.0 rather than a throw for [])
```

<!-- en: 09e6753e9f -->
## Format 模組

與區域設定無關、便於閱讀的格式化（`onion.Format`）：千分位、小數、大小和時長。整數的千分位請使用 `Format::integer`；`Format::number` 對 `Double` 分隔千位，並捨入到固定的小數位數。

```onion
Format::integer(1234567)          // "1,234,567"  (thousands separator / digit grouping)
Format::number(1234.5678, 2)      // "1,234.57"
Format::fixed(3.14159, 2)         // "3.14"
Format::percent(0.756, 1)         // "75.6%"; percent(0.756) is "76%"
Format::bytes(1536)               // "1.5 KB"  (1024-based)
Format::duration(3661)            // "1h 1m 1s"
Format::duration(java.time.Duration::ofMillis(2500))   // "2s 500ms"
Format::parseDuration("1h30m")    // a java.time.Duration; also "2d 4h", "1.5s", "250ms", "PT1H30M"; null for "90"
Format::ordinal(21)               // "21st"
Format::format(java.time.LocalDate::of(2026, 12, 24), "d MMM yyyy")   // "24 Dec 2026"; any java.time value; also date.format("...")
```

在字串中，把格式寫在冒號後面。它與 `printf` 的格式相同，只是不寫 `%`：

```onion
val price = 1234.5
val n = 42
println("#{price:.2f}")       // 1234.50
println("#{price:,.2f}")      // 1,234.50
println("#{price:,}")         // 1,234.5: the decimals stay as they are
println("#{n:05d}")           // 00042
println("#{n:x}")             // 2a
println("#{0.1256:.1%}")      // 12.6%
println("[#{price,12:.1f}]")  // [      1234.5]: 12 columns wide
```

| 字母 | 用於 |
|---|---|
| `f`, `e`, `%` | 任何數字；`%` 會乘以 100 |
| `d`, `x`, `X`, `o` | 整數；其他數字會拋出 `IllegalArgumentException` |

`Format::number(price, ",.2f")` 的作用相同，格式可以放在變數裡。無論區域設定如何，小數點始終是 `.`。

每個函式也是對應數值型別的內建擴充方法（`integer`/`bytes`/`duration`/`ordinal` 屬於 `Long`，`number`/`fixed`/`percent` 屬於 `Double`）：

```onion
(1536L).bytes()                   // "1.5 KB"
(3661L).duration()                // "1h 1m 1s"
(21L).ordinal()                   // "21st"
(0.756).percent(1)                // "75.6%"
(3.14159).fixed(2)                // "3.14"
```

<!-- en: 9afda27306 -->
## Text 模組

主控台的文字版面配置（`onion.Text`）：換行、縮排和對齊的表格。

```onion
Text::wrap("a long sentence ...", 40)   // List of wrapped lines
Text::indent("a\nb", "> ")              // "> a\n> b"
Text::dedent("    a\n    b")            // "a\nb"

Text::table([["Name", "Dept"], ["Alice", "Eng"], ["Bob", "Sales"]])
// Name   Dept
// Alice  Eng
// Bob    Sales

// With a header, cells may be of any type, and numbers line up on the right.
Text::table(["Item", "Qty"], [["Apple", 5], ["Melon", 12]])
// Item   Qty
// -----  ---
// Apple    5
// Melon   12
```

`wrap` 和 `table` 按終端機的欄數計算寬度：全形字元（日文、中文、韓文）算兩欄。`wrap` 在空格處換行，也在全形字元之間換行，因此沒有空格的文字也能換行：

```onion
Text::wrap("吾輩は猫である。名前はまだ無い。", 10)
// ["吾輩は猫で", "ある。名前", "はまだ無", "い。"]
```

收尾標點（`。`、`」`）不會出現在行首，起始括號（`「`）不會出現在行尾。韓文用空格分隔單字，所以韓文單字不會被拆開：`Text::wrap("나는 학교에 갑니다", 10)` 是 `["나는", "학교에", "갑니다"]`。

每個函式也是對應型別的內建擴充方法（`wrap`/`indent`/`dedent` 屬於 `String`，`table` 屬於 `List`）：

```onion
"a long sentence ...".wrap(40)    // List of wrapped lines
"a\nb".indent("> ")                // "> a\n> b"
[["Name", "Dept"], ["Alice", "Eng"]].table()
```

<!-- en: 0033bf8ce0 -->
## Proc 模組

在腳本中執行外部程式（`onion.Proc`）：

```onion
val r = Proc::capture("git", "status")  // r.status() / r.stdout() / r.stderr() / r.succeeded() / r.failed()
r.lines()                               // stdout as a List[String]
Proc::run("ls", "-la")                  // stdout as String (throws on failure)
Proc::exec("make", "build")             // exit code, output passes through
Proc::run(["git", "log"] + options)     // each of them also takes the command as a List
Proc::captureIn("/tmp", "ls")           // ...In variants set the working directory
Proc::runIn("/tmp", "ls")               // like run, but in the given working directory
Proc::execIn("/tmp", "make", "build")   // like exec, but in the given working directory
```

每條命令都直接執行，不經過 shell：含有管道、重新導向或 `&&` 的字串會原樣傳給作業系統，不會被解釋。需要 shell 語法時，請明確執行 shell：`Proc::capture("sh", "-c", "ls | wc -l")`。

`Proc::command` 建立除引數外還需要其他設定的命令：

```onion
val sorted = Proc::command("sort", "-r")
  .input("b\na\n")              // its standard input; without it, the input is empty
  .env("LC_ALL", "C")           // on top of the inherited variables; null removes one
  .dir("/tmp")                  // working directory
  .timeoutSeconds(5)            // or timeoutMillis(n)
  .run()                        // or capture() or exec(), as above
```

- 每一步都回傳新的命令，因此可以保存下來反覆執行。
- 超過時限的命令會連同它啟動的行程一起停止。此時 `run()` 和 `exec()` 拋出例外，`capture()` 回傳 `timedOut()` 為 true 的結果。

還有兩種執行方式不必等到命令結束：

```onion
val status = Proc::command("make", "test").eachLine { line -> println("> " + line) }

try (val api = Proc::command("node", "api.js").start()) {
  println(Http::get("http://localhost:3000/health"))
}                                       // stopped here
```

- `eachLine` 在標準輸出的每一行到達時執行區塊，並回傳結束狀態。區塊擲出例外時，命令會被停止。
- `start()` 回傳 `Proc.Running`：`isRunning()`、`pid()`、`await()`（結束狀態）、`stop()` 和 `timedOut()`。`stop()` 也會結束它啟動的行程，五秒後仍未結束的會被強制終止。
- `start { line -> ... }` 還會在另一個執行緒上對標準輸出的每一行執行區塊：可以在那裡等待伺服器輸出 "listening"。
- 標準錯誤會輸出到主控台，`start()` 的標準輸出也是如此。

<!-- en: a8fa4fa521 -->
## Args 模組

解析命令列引數（`onion.Args`）：

```onion
val parsed = Args::parse(args)
parsed.flag("verbose")                  // --verbose
parsed.option("out", "a.out")           // --out path (with default)
parsed.option("out")                    // --out path, or null if absent
parsed.intOption("level", 3)              // default only when absent; "--level x" throws
parsed.positional()                     // List of non-option arguments
```

請在 `positional()` 之前呼叫 `flag`/`option`：`--name value` 可能是一個選項，也可能是一個旗標加一個位置引數，這要到查詢時才能確定。更早讀取的 `positional()` 不包含那個值。

<!-- en: 15efa2a1fc -->
## Cli 模組

頂層的 `def main(...)` 和 `tool` 用它來讀取引數（`onion.Cli`，見[tool 與能力](../guide/tools.md)）。要自己讀取引數，請使用上面的 `Args`。`Cli` 適合希望與產生的程式碼規則相同的腳本：

```onion
import { onion.Cli; }

// spec entries: "name" (positional), "name=" (--name VALUE), "name?" (--name switch)
val args: String[] = Cli::parse(rawArgs, "path,top=,verbose?")

// "name*" takes every argument left, "name*=" is a flag that may be repeated
val more: String[] = Cli::parse(rawArgs, "files*,tag*=")
val files = Cli::listOf("<files>", "String", more[0])       // a List of its values
val levels = Cli::constants("tag", Level::class, Cli::listOf("tag", "String", more[1]))  // of an enum

Cli::parseInt("count", "5")             // typed conversion; exits with a usage
Cli::parseLong("size", "100")           // message (not an exception) on a bad value
Cli::parseDouble("ratio", "3.14")
Cli::parseBoolean("loud", "true")       // accepts true/false only, unlike Boolean::parseBoolean

Cli::rest(rawArgs, 2)                   // trailing positionals from index 2 on, for a String[] rest param
Cli::requireArgs(rawArgs, 1, "<name> [more...]")  // usage-and-exit if fewer than 1 argument given

Cli::kebab("makeSample")                // "make-sample": the flag spelling usage shows
```

旗標項目既符合自己的名稱，也符合 kebab-case 寫法，因此 `"makeSample?"` 接受 `--make-sample` 和 `--makeSample`。

`Cli::tryParse(args, specString)` 回傳 `Outcome[String[]]`。它不列印任何內容，也不結束程式。

<!-- en: 33da8b06c7 -->
## 集合的方法

清單、集合（Set）、map 和陣列無需匯入就有這些方法：

```onion
xs.map { x -> x * 2 }.filter { x -> x > 0 }
people.sortedBy { p -> p.age() }        // a new List, youngest first
people.sortedBy { p -> [-p.age(), p.name()] }   // oldest first, then by name
```

以 List 或 `Pair` 作鍵時逐項比較。null 鍵排在最前。

陣列也會回傳 `List`，`Int[]` 和 `Byte[]` 同樣如此：`bytes.map { b -> b & 0xff }` 是 `List[Int]`。

<!-- en: c6b033e6dc -->
### 建立集合

| 要建立 | 寫法 |
|---|---|
| 清單 | `[1, 2, 3]`，或宣告了型別的 `[]` |
| map | `["a": 1]`，或宣告了型別的 `[:]` |
| 集合（Set） | `[1, 2].toSet`，或 `new HashSet[Int]()` |
| 連續的整數 | `0..<5`（要清單時寫 `(0..<5).toList`） |
| 有步長的整數 | `(0..<10).step(2)`，即 `[0, 2, 4, 6, 8]` |
| map 的項目 | `new AbstractMap.SimpleEntry[String, String]("name", "Alice")` |
| 由陣列得到的清單 | `args.toList` |
| 不能修改的清單 | `Collections::unmodifiableList(xs)` |

沒有可以呼叫的 `Colls::` 類別。`Colls::map(xs, f)` 是 E0003，請寫 `xs.map(f)`。

<!-- en: e802a289f3 -->
### 清單、集合和 map 的工具

每一個都可以接成管線：

```onion
xs.concat(ys)                     // elements of xs followed by elements of ys
xs + ys                           // same as concat (also xs.plus(ys), xs += ys); a new List
xs.associateBy { x -> key(x) }    // Map key -> element; a later element wins a shared key
xs.associateWith { x -> f(x) }    // Map element -> f(element), in order
xs.toMap { x -> new Pair(k, v) }  // Map of the pairs, in order; the later one wins
xs.indexOfFirst { x -> x > 6 }    // index of the first match, or -1
xs.maxOrNull()  // like max()/min(), but null for an empty list
xs.minOrNull()
foreach (i, x) in xs.withIndex() { ... }   // withIndex(): ordered Map index -> element
xs.mapNotNull { x -> f(x) }       // map, without the nulls f gives
xs.filterIsInstance(Circle::class) // the elements that are a Circle, as a List[Circle]
xs.reversed()                     // from the last to the first; also (1..3).reversed()
xs.mapIndexed { i, x -> x + i }   // map with each element's index
xs.forEachIndexed { i, x -> ... } // forEach with each element's index
[[1, 2], [3, 4]].flatten()        // [1, 2, 3, 4] - one level of nesting removed
xs.flatMap { x -> [x, x] }        // maps each element to a list, a set or a range (`1..x`), then flattens one level
                                   // (bind is an alias, used by do[List] { x <- xs; ... })
xs.partition { x -> x > 1 }       // [matching, nonMatching] - two Lists
xs.zip(ys)                        // a List[Pair[A, B]]: `foreach (x, y) in xs.zip(ys)`
xs.zip(ys) { x, y -> x * y }      // the function of each pair
xs.toSet()                        // Set built from xs's elements
xs.distinct()                     // duplicates removed, first-seen order preserved
xs.slice(0, 2)                    // sublist [0, 2), clamped into range
xs.sorted()                       // new List, ascending (elements must be Comparable)
xs.sortedDescending()             // new List, descending
xs.sortedByDescending { x -> x }  // like sortedBy, but descending
xs.head()                         // first element, or null if empty (alias for first)
xs.first()                        // first element, or null if empty
xs.last()                         // last element, or null if empty
xs.tail()                         // all but the first element (throws on an empty list)
xs.take(2) / xs.drop(1)           // first n elements / all but the first n; n is clamped
xs.takeLast(2) / xs.dropLast(1)   // last n elements / all but the last n; n is clamped
xs.takeWhile { x -> x < 3 }       // longest leading run matching the predicate
xs.dropWhile { x -> x < 3 }       // xs with that leading run removed
xs.zip(ys)                        // Pair(x0, y0), Pair(x1, y1), ... - as many as the shorter list has
xs.zip(ys).toMap()                // Map x0 -> y0, ...: from a list of Pair or of Map.Entry; the later one wins
xs.groupBy { x -> x % 2 }         // Map from key to the List of elements with that key
xs.join(", ", "[", "]")           // "[1, 2, 3]" - with a prefix and a suffix
xs.mkString(", ")                 // "1, 2, 3" - joins elements into a String (join is an alias)
xs.isNotEmpty()                   // true - the negation of isEmpty
m.filterMap { k, v -> k == "name" }   // Map with only the matching entries
xs.any { x -> x > 1 }             // true if some element matches
xs.all { x -> x > 0 }             // true if every element matches
xs.none { x -> x > 5 }            // true if no element matches
xs.find { x -> x > 1 }            // first matching element, or null
xs.reduce { a, b -> a + b }       // combined from the left; null for an empty list
xs.forEach { x -> println(x) }    // runs an action per element, returns nothing
xs.count { x -> x > 1 }           // how many elements match
xs.scan(0) { acc, x -> acc + x }  // [0, x0, x0 + x1, ...] - fold that keeps every step
xs.reverse()                      // new List, elements in reverse order
xs.contains(2)                    // true if some element equals 2
xs.isEmpty()                      // true if xs has no elements
xs.size()                         // element count
m.get("key")                      // value for "key", or null if absent
m.containsKey("key")              // true if the map has a "key" entry
args.toList                       // a Java array (e.g. main's String[]) as a List
xs.toIntArray                     // a List[Int] as an Int[]; also toLongArray, toDoubleArray, toByteArray
```

`contains`、`isEmpty`、`size`、`get`、`containsKey` 和 `forEach` 是集合自己的 Java 方法。如果清單來自 Java 並且可能為 `null`，請寫 `xs?.forEach(action)`。

<!-- en: d7d4f5d98b -->
### 分批、滑動視窗與按選擇器彙總

這些也可以接成管線：

```onion
xs.chunked(3)                     // [[1,2,3],[4,5,6],[7]] - batches of at most 3, last may be smaller
xs.windowed(3)                    // [[1,2,3],[2,3,4],[3,4,5]] - sliding windows, one step at a time
ps.sumBy((p) -> p.age())          // Int - sum of the selector, typed by it as sum is (Long, Double, ...)
ps.averageBy((p) -> p.age())      // Double - average of the selector, 0.0 if empty
ps.maxBy((p) -> p.age())          // the element with the greatest key, null if empty
ps.minBy((p) -> p.born())         // the element with the smallest key: a number, a date, an amount, a string

xs.chunked(2).map { b -> (b as List).size() }   // chains like any other pipeline stage
```

<!-- en: 1895f1992e -->
## Http

HTTP 用戶端工具（使用 Java 11+ 的 HttpClient）。

<!-- en: badaf40bdc -->
### GET 請求

```
Http::get(url): String
Http::get(url, headers): String    // headers: ["Name1", "Value1", ...]
```

<!-- en: 65b7cc1e2b -->
### POST 請求

```
Http::post(url, body): String
Http::postJson(url, jsonBody): String    // Sets Content-Type: application/json
Http::post(url, body, headers): String   // headers: as for get
```

<!-- en: 3cc72fd353 -->
### 回應物件

```
Http::getResponse(url): Response                  // status/body/headers, instead of just the body
Http::getResponse(url, headers): Response         // headers: as for get
Http::postResponse(url, body): Response
Http::postResponse(url, body, headers): Response
```

`Response` 有存取方法 `status(): Int`、`body(): String` 和 `headers(): List`（不帶括號的 `r.status` 呼叫的是同一個方法），還有 `isOk(): Boolean`（2xx）、`isError(): Boolean`（4xx/5xx）和 `header(name): String?`（該標頭的第一個值，不區分大小寫）。不僅需要主體，還需要狀態碼或標頭時，請使用它們。

<!-- en: 77893e94cb -->
### 建立請求

需要任意方法、自訂標頭、主體和逾時時，先建立請求，再用 `send()` 傳送。`send()` 回傳 `Result[Http.Response, Http.HttpFailure]`（見上面的 Result 模組），它區分兩種結果：

- **`Ok(response)`**：伺服器作出了回答，*無論狀態碼是什麼*。404 或 500 也是 `Ok`；請檢查 `Response` 的 `status`、`isOk()` 或 `isError()`。
- **`Err(failure)`**：沒有收到回應。`Http.HttpFailure` 說明原因。

```
val r = Http::request("POST", "https://api.example.com/v1/messages")
  .header("content-type", "application/json")
  .header("x-api-key", key)
  .body(json)
  .timeoutSeconds(120)
  .send()                                  // Result[Http.Response, Http.HttpFailure]

if r.isOk() {
  val res = r.get()
  if res.isError() {
    IO::println("the API said no: #{res.status} #{res.body}")
  } else {
    IO::println(res.body)
  }
} else {
  val f = r.getError()
  f.kind() match {
    case "timeout" => IO::println("gave up after 120 s")
    case "connect" => IO::println("could not reach #{f.url()}: #{f.message()}")
    case _ => IO::println("connection broke: #{f.message()}")
  }
}
```

兩種結果也可以按情況比對。繫結的型別來自 `Result` 的型別引數，因此 `ok.value()` 是 `Http.Response`，`no.error()` 是 `Http.HttpFailure`，`match` 也不需要 `case _`：

```
Http::request("GET", url).send() match {
  case ok: Result.Ok => IO::println("HTTP #{ok.value().status}")
  case no: Result.Err => IO::println("no response (#{no.error().kind()})")
}
```

`Result` 的常用組合方法都能使用。`fold` 把兩種結果歸結為一個值，`map` 處理回應，`do[Result]` 把多個請求連起來，遇到第一個沒有回應的請求就停止：

```
val line = r.fold((f) -> "no response: #{f.kind()}", (res) -> "HTTP #{res.status}")
val body = r.map { res -> res.body }.getOrElse("")
val both = do[Result] {
  a <- Http::request("GET", urlA).send()
  b <- Http::request("GET", urlB).send()
  yield a.status + b.status
}
```

如果腳本在「沒有回應」時直接停止即可，請使用 `sendOrThrow()`。它回傳 `Response`，並重新拋出原來的例外：`java.net.http.HttpTimeoutException` 或其他 `java.io.IOException`。而 `send().getOrThrow()` 會把失敗的文字包裝成 `RuntimeException`。

```
Http::request(method, url): Http.Request   // method sent as written: "GET", "PUT", "PATCH", ...
  .header(name, value)                     // adds a header (a repeated name is sent twice)
  .headers(pairs)                          // adds ["Name1", "Value1", ...]
  .body(text)                              // UTF-8 body; without one, no body is sent
  .bodyBytes(bytes)                        // a body that is not text
  .timeoutSeconds(n) / .timeoutMillis(n)   // per-request timeout (default: none)
  .send(): Result[Http.Response, Http.HttpFailure]
  .sendOrThrow(): Http.Response            // throws on no response
  .download(path): Long                    // writes the body to a file; its size

Http.HttpFailure                           // a value, never thrown
  .kind(): String                          // "timeout" | "connect" | "io"
  .isTimeout() / .isConnect(): Boolean
  .method() / .url() / .message(): String
  .cause(): Throwable                      // the underlying exception
```

- `kind` 是以下之一：
  - `"timeout"`：超過了該請求的時限。
  - `"connect"`：沒有建立連線。包括被拒絕、未知主機、不可達、30 秒的連線逾時以及 TLS 握手失敗。
  - `"io"`：在傳送或接收時連線中斷。
- 無論是否為請求設定了逾時，建立連線最多 30 秒。
- `Request` 是不可變的：每一步都回傳新的請求，因此帶有認證標頭的基礎請求可以共用和擴充。
- 程式設計錯誤不算結果，因此仍會在寫出錯誤的那一步拋出 `IllegalArgumentException`，而不是在 `send()` 時。包括：
  - 格式錯誤的 URL 或方法
  - 為 null 的標頭名稱或值
  - 由 JDK 用戶端自己管理的標頭（`Host`、`Content-Length` 等）
  - 不是正數的逾時
- 來自程式外部的 URL（例如使用者輸入）不算程式設計錯誤。請先檢查：`if !Http::isUrl(text) { ... }`。它只看文字，所以主機仍可能位於您自己的網路內部。
- 效果：建立請求是純的。`send()`/`sendOrThrow()` 是 `net`，`download` 是 `net` 和 `write`。`--plan` 會沿著建立步驟找到字面值 URL，並顯示它的主機（`net api.example.com`）。

<!-- en: 8762da3d53 -->
### 二進位主體與下載

```
Http::getBytes(url): byte[]
Http::download(url, path): Long          // streams to disk; returns the size in bytes
response.bytes(): byte[]                 // on any Http.Response
```

- 狀態碼不是 2xx 時，`getBytes` 和 `download` 拋出 `IOException`。錯誤頁面絕不會被保存成檔案。
- `download` 從不把整個主體放在記憶體中。檔案只在全部到達後才出現，因此連線中斷時舊檔案保持原樣。
- 下載需要標頭時，請使用建造方式：`Http::request("GET", url).header("Authorization", "Bearer t").download("report.pdf")`。
- `response.body()` 用伺服器指明的字元集解碼，未指明時用 UTF-8。

<!-- en: 304bc77c80 -->
### 其他方法

```
Http::put(url, body): String
Http::delete(url): String
```

<!-- en: 4e94fc105a -->
### WebSocket 用戶端

`Http::webSocket(url)` 開啟一個連線，雙方可以隨時傳送：

```onion
import { onion.Http }

try (val socket = Http::webSocket("wss://example.com/feed", ["Authorization", "Bearer t"])) {
  socket.send("subscribe")
  socket.eachText { text -> println(text) }
}
```

| 方法 | 作用 |
|---|---|
| `send(text)`, `send(bytes)` | 傳送一條訊息 |
| `receive()` | 等待下一條訊息，以文字給出；連線關閉後是 null |
| `receive(millis)` | 超過該時間就放棄，給出 null；`isOpen()` 可以區分這兩種情況 |
| `receiveBytes()` | 以位元組給出下一條訊息 |
| `eachText { text -> }` | 對每條訊息執行，直到連線關閉 |
| `close()`, `isOpen()`, `closeStatus()` | 結束連線；連線是否開啟；對方關閉時給出的狀態碼 |

- 請求標頭是可選的：名稱與值交替排列。
- 連線不上時是 `IOException`；伺服器拒絕時帶有狀態碼（`the server answered 404`）。
- 連線中斷時，`receive()` 拋出 `IOException`。正常結束時給出 null。
- 訊息按順序等待您取走。等待的訊息達到 1000 條後，傳送方也必須等待。

<!-- en: c27a663dfd -->
### URL 工具

```
Http::isUrl(str): Boolean                // an absolute http or https URL
Http::encodeUrl(str): String
Http::decodeUrl(str): String            // same as Codec::urlDecode
Http::buildQuery(params): String        // params: alternating keys and values
Http::buildUrl(baseUrl, params): String // appends "?"/"&" + buildQuery(params)
```

<!-- en: 696d5ce6dd -->
### 範例

```
val response: String = Http::get("https://api.example.com/data");
val data: Object = Json::parse(response);

val postResponse: String = Http::postJson(
  "https://api.example.com/users",
  "{\"name\": \"Bob\"}"
);
```

<!-- en: 3cc1c0c1a1 -->
## HttpResource

`http"…"` 字面值（動態形式為 `http(url)`）背後的物件，由 `onion.Resources::http` 回傳。它把一個 URL 和針對這個端點的請求方法放在一起，因此取得並解析可以寫成一個運算式：

```onion
val h = http"https://api.example.com/users"
h.url()                                // the underlying URL string

h.get()                                // GET, response body as String
h.get(["Authorization", "Bearer t"])   // GET with headers (alternating names/values)
h.getJson()                            // GET, body parsed as JSON (see Json::parse)
h.bytes()                              // GET, response body as byte[]; throws unless 2xx
h.download("users.zip")                // GET to a file, streamed; throws unless 2xx

h.post("body text")                    // POST, response body as String
h.postJson("{\"name\": \"Bob\"}")      // POST with Content-Type: application/json
h.put("body text")                     // PUT, response body as String
h.delete()                             // DELETE, response body as String
```

`read(shape)` 對端點發出 GET 請求，並用您傳入的 `Shape[T]` 解析主體。傳輸或解析失敗時，得到的 `Defect` 會帶上這個 URL，因此能看出是*哪個端點*：

```onion
val o: Outcome[Config] = http"https://api.example.com/config".read(shape)   // Outcome[T], not an exception
```

`eachLine(shape)` 對端點發出 GET 請求，從主體的每一行讀取一個值，既保留解析成功的行，也保留失敗的行的 `Defect`，每個都標明它在回應中的行。傳輸失敗是一個 defect，而不是例外：

```onion
val results: List[Outcome[Row]] = http"https://api.example.com/feed".eachLine(shape)
```

上面的方法不夠用時（需要標頭、逾時、任意方法的主體或回應狀態碼），`request(method)` 會給出 `Http::request` 的完整建造方式，並已填好這個資源的 URL：

```onion
val res = http"https://api.example.com/x".request("GET")
  .header("Authorization", "Bearer t")
  .timeoutSeconds(5)
  .send()                                // Result[Http.Response, Http.HttpFailure]
```

---

<!-- en: 6d1a0c8fca -->
## DateTime

使用紀元毫秒的日期和時間工具。

<!-- en: 0a1db92965 -->
### 目前時間

```
DateTime::now(): Long              // Current epoch milliseconds
DateTime::nowString(): String      // ISO format (local timezone)
DateTime::nowString(pattern): String
```

<!-- en: b7a8ecfb8a -->
### 解析

```
DateTime::parse(isoString): Long
DateTime::parse(dateTime, pattern): Long
```

`parse(isoString)` 接受 `2026-11-11`、`2026-11-11T10:00[:00]`（本地時區），以及帶 `Z` 或時差的值（`2026-11-11T10:00:00+09:00`），後者表示確切的時刻。

<!-- en: 86885d20b2 -->
### 格式化

```
DateTime::format(epochMillis): String
DateTime::format(epochMillis, pattern): String
```

<!-- en: 2e46e64276 -->
### 組成部分

```
DateTime::year(epochMillis): Int
DateTime::month(epochMillis): Int       // 1-12
DateTime::day(epochMillis): Int         // 1-31
DateTime::hour(epochMillis): Int        // 0-23
DateTime::minute(epochMillis): Int      // 0-59
DateTime::second(epochMillis): Int      // 0-59
DateTime::dayOfWeek(epochMillis): Int   // 1=Monday, 7=Sunday
DateTime::dayOfYear(epochMillis): Int   // 1-366
```

<!-- en: 7bb9322309 -->
### 計算

```
DateTime::addDays(epochMillis, days): Long
DateTime::addHours(epochMillis, hours): Long
DateTime::addMinutes(epochMillis, minutes): Long
DateTime::addSeconds(epochMillis, seconds): Long
DateTime::addMonths(epochMillis, months): Long
DateTime::addYears(epochMillis, years): Long
```

`addDays`、`addMonths` 和 `addYears` 移動日曆日期並保持當地時間，即使跨越日光節約時間的變更也是如此。`addHours`、`addMinutes` 和 `addSeconds` 增加的是實際經過的時間。

<!-- en: 453bd32ab3 -->
### 比較

```
DateTime::diff(time1, time2): Long        // Difference in milliseconds
DateTime::diffDays(time1, time2): Int
DateTime::diffHours(time1, time2): Long   // whole hours / minutes / seconds
DateTime::diffMinutes(time1, time2): Long
DateTime::diffSeconds(time1, time2): Long
DateTime::isBefore(time1, time2): Boolean
DateTime::isAfter(time1, time2): Boolean
DateTime::dayName(epochMillis): String    // "Friday"  (English, locale-independent)
DateTime::monthName(epochMillis): String  // "March"
```

<!-- en: 8e0293152e -->
### 建立

```
DateTime::of(year, month, day): Long
DateTime::of(year, month, day, hour, minute, second): Long
DateTime::today(): Long                 // = startOfDay(now())
DateTime::startOfDay(epochMillis): Long
DateTime::endOfDay(epochMillis): Long
```

<!-- en: d7fed8272b -->
### 範例

```
val now: Long = DateTime::now();
IO::println("Today: " + DateTime::format(now, "yyyy-MM-dd"));

val tomorrow: Long = DateTime::addDays(now, 1);
IO::println("Tomorrow: " + DateTime::format(tomorrow));

val birthday: Long = DateTime::of(1990, 5, 15);
val age: Int = DateTime::diffDays(now, birthday) / 365;
```

---

<!-- en: 37ba999a73 -->
## Net

TCP socket。`Http` 只發出請求，這個模組則可以使用任何協議，也能接受連線。

<!-- en: 76959cd1ea -->
### Net::connect

```onion
val conn = Net::connect("example.com", 80)
conn.writeLine("GET / HTTP/1.0")
conn.writeLine("Host: example.com")
conn.writeLine("")
IO::println(conn.readAll())
conn.close()
```

`Net::connect(host, port, timeoutMillis)` 到時就放棄，而不是等待作業系統的預設時限；封包遺失時，預設時限可能長達一分鐘以上。

連線用 `readLine()`（串流結束時為 null）、`readAll()`（UTF-8，直到對方關閉）和 `readBytes()` 讀取，用 `write(text)`、`writeLine(text)`（追加 CRLF，這是按行協議所期望的）和 `writeBytes(bytes)` 寫入。每次寫入都會立即送出，不會滯留在緩衝區。`timeout(millis)` 限制讀取的等待時間，`closeWrite()` 只關閉寫方向，以表示結束，同時仍可讀取。`close()` 可以重複呼叫，`conn.isClosed()` 回傳是否已經關閉。

<!-- en: 9b6c3e30e0 -->
### Net::listen

```onion
val listener = Net::listen("localhost", 0, 4)   // 0 asks the OS for a free port
IO::println("listening on " + listener.port())

val peer = listener.accept()
peer.writeLine("hello " + peer.remoteAddress())
peer.close()
listener.close()
```

連接埠 0 表示讓作業系統選一個空閒的連接埠，`port()` 回傳所選的連接埠，這樣測試伺服器時就不必碰運氣選號碼。繫結 `"localhost"` 可以不對網路開放；主機傳入 `null` 則繫結所有本機位址。要喚醒停在 `accept()` 的執行緒，就關閉接聽器；`listener.isClosed()` 回傳是否已經關閉。

`Net::listen(port)` 是最後一種情況的簡寫：以預設的 50 個等待連線繫結所有本機位址，等同於 `Net::listen(null, port, 50)`。

失敗時會帶上出錯的位址，因此在 Onion 中 `catch` 到的訊息會指出主機，而不只是說「connection refused」。

---

<!-- en: 1568392534 -->
## Server

HTTP/1.1 和 WebSocket 伺服器，用 Onion 編寫，沒有依賴。

<!-- en: 1151ded1ef -->
### Server::start

```onion
val server = Server::start("localhost", 8080)
server.get("/hello/:name") { req -> Server::text("hi " + req.param("name")) }
server.await()
```

`Server::start(port)` 繫結所有本機位址，`Server::start(host, port)` 繫結一個位址。連接埠 0 表示向作業系統要一個空閒的連接埠，隨後由 `port()` 回傳。`await()` 一直阻塞到行程結束。`stop()` 停止伺服器，見[停止](#stopping)。

<!-- en: 728911f4e7 -->
### 路由

一條路由由方法和路徑組成。寫成 `:name` 的一段符合任意一段，`req.param("name")` 回傳解碼後的內容：

```onion
server
  .get("/todos/:id") { req -> Server::text("todo " + req.param("id")) }
  .post("/todos") { req -> Server::text(req.body()).withStatus(201) }
  .delete("/todos/:id") { req -> Server::status(204, "") }
```

| 方法 | 處理的請求 |
|---|---|
| `get`, `post`, `put`, `delete`, `patch` | 該 HTTP 方法；`get` 也回應 HEAD |
| `route(method, path, handler)` | 其他任何方法，例如 `"OPTIONS"` |
| `handle(path, handler)` | 所有方法 |
| `files(prefix, directory)` | 某個目錄下的檔案（見下文） |
| `spa(directory)` | 單頁應用：它的檔案，以及由它自己處理的網址所用的 `index.html` |
| `handleAll(handler)` | 其他路由都不符合的請求 |

- **越具體的路由越優先。** 無論新增的順序如何，`/todos/new` 都優先於 `/todos/:id`。
- **沒有 `handleAll` 時**，路徑存在但方法不對，回傳帶 `Allow` 標頭的 405；路徑不存在則回傳 404。
- **處理函式拋出例外時**回傳 500，伺服器繼續執行。

路徑需要用模式來判斷時，也可以在 `handleAll` 中用 `match` 分派：

```onion
server.handleAll((req) -> req.path() match {
  case re"/users/(\d+)" (id) => Server::json("{\"id\":" + id + "}")
  case "/health" => Server::text("ok")
  case _ => Server::notFound()
})
```

<!-- en: 30ab5ba745 -->
### 靜態檔案

```onion
server.files("/assets", "public")      // GET /assets/app.css is public/app.css
```

- 內容型別由副檔名決定。
- 目錄以其中的 `index.html` 作答。
- 檔案直接從磁碟傳送，因此大檔案不會占滿記憶體。
- 目錄之外的內容一概不提供，用 `..` 不行，透過符號連結也不行。
- 以點開頭的名稱（例如 `.env`）回傳 404。`.well-known` 除外。

`files`、`spa` 和 `Server::file` 只傳送用戶端需要的內容：

| 用戶端 | 得到 |
|---|---|
| 已經有該檔案（`If-None-Match`、`If-Modified-Since`） | 不含內容的 304 |
| 請求一部分（`Range`），例如影片播放器或 `curl -C -` | 含有該部分的 206；沒有這部分時為 416 |
| 一次請求多個部分 | 整個檔案 |

- 檔案帶有根據其時間和大小產生的 `ETag` 和 `Last-Modified`。
- 傳送時帶有 `Cache-Control: no-cache`：瀏覽器會保存它，但每次都會詢問是否有變化。
- 日期早於 1981 年的檔案沒有這些標頭。可重現的建置會給每個檔案這樣的日期，因此它不能說明版本。

如果檔名隨內容變化（例如 Vite 的建置結果），連這次詢問也可以省去：

```onion
server.use { req, next ->
  val answer = next.handle(req)
  if req.path().startsWith("/assets/") && answer.status() == 200 {
    answer.withHeader("Cache-Control", "public, max-age=31536000, immutable")
  } else { answer }
}
```

<!-- en: 12063746ae -->
### 壓縮

文字、JSON、腳本、SVG 和 WebAssembly 會以 gzip 傳送給支援它的用戶端。檔案、處理函式和 `WebApi` 都是如此。小於 1 KiB 的回應按原樣傳送。

- `server.compress(false)` 關閉壓縮。
- `withHeader("Cache-Control", "no-transform")` 讓某個回應保持原樣。如果一個回應同時含有機密和外人可以選擇的文字，請這樣做：壓縮後的長度會洩露機密的一些資訊。
- 處理函式在 200 回應上設定 `ETag` 或 `Last-Modified` 時，同樣會得到 304。

<!-- en: 08b380d1cc -->
### 請求物件

| 方法 | 回傳 |
|---|---|
| `method()`, `path()` | 路徑不含查詢字串 |
| `param(name)` | `:name` 對應到的內容；路由中沒有這個名稱時是錯誤 |
| `longParam(name)` | 同上，型別為 `Long`；不是整數時回傳 404 |
| `params(shape)` | 按照記錄的 `json` shape 讀取為記錄的查詢參數；不符合時回傳 422 |
| `params()`, `query()` | 以 `Map` 表示的查詢參數；原始查詢字串，沒有時為 `""` |
| `body()`, `bytes()` | UTF-8 文字形式的主體，或傳送時的原樣 |
| `header(name)`, `headers()` | 一個標頭或 null；以 `Map` 表示的全部標頭 |
| `cookie(name)`, `cookies()` | 一個 cookie 或 null；以 `Map` 表示的全部 cookie |

主體在處理函式執行之前全部讀完。超過 10 MiB 的主體回傳 413，不會到達任何處理函式。`server.maxBodySize(bytes)` 修改上限，`server.maxBodySize("/videos", bytes)` 修改某個路徑的上限。

<!-- en: 9b7ca06022 -->
### 表單與上傳

```onion
server.maxBodySize("/photos", 100L * 1024L * 1024L)
server.post("/photos") { req ->
  val form = req.form()
  val photo = form.file("photo")
  if photo == null { throw Server::failure(422, "no photo") }
  photo.saveTo("photos/" + newId() + ".jpg")
  Server::text("saved " + (form.value("title") ?: "it")).withStatus(201)
}
```

| 方法 | 回傳 |
|---|---|
| `form.value(name)`, `form.values(name)`, `form.names()` | 某個欄位的第一個文字或 null；全部文字；各欄位的名稱 |
| `form.file(name)`, `form.files(name)` | 某個欄位的第一個檔案或 null；全部檔案 |
| `upload.saveTo(path)` | 無；寫入一個新檔案 |
| `upload.open()`, `upload.bytes()`, `upload.size()` | 以串流或在記憶體中取得的內容；它的長度 |
| `upload.fileName()`, `upload.contentType()` | 用戶端的說法。兩者都不要相信 |

- `req.form()` 讀取 `multipart/form-data` 和 `application/x-www-form-urlencoded`。其他型別回傳 415。
- **很長的主體不會占滿記憶體。** 超過 1 MiB 時放在暫存檔案中，請求答覆後即刪除。所有請求的檔案合計最多占用一半的可用磁碟空間。
- `req.open()` 以串流的方式讀取任何主體，`req.size()` 是它的長度。
- 請用您自己選定的名稱保存上傳的檔案。用戶端給出的名稱可能是任何內容。

<!-- en: 311acb82b8 -->
### 很長的回應

`Server::stream` 一點一點地寫出主體，因此不必全部放進記憶體：

```onion
server.get("/numbers.csv") { req ->
  Server::stream("text/csv") { out ->
    foreach i in 1..1000000 { out.write((i + "\n").getBytes("UTF-8")) }
  }
}
```

- 它在處理函式回傳之後才寫出，因此慢的用戶端不會占用處理函式的名額。
- 如果它拋出例外，連線會被切斷。這樣用戶端就能知道主體不完整。
- `out.flush()` 傳送目前已有的內容。

<!-- en: e9a6bab46e -->
### 停止

`stop()` 不再接受新連線，等待正在處理的請求，然後關閉其餘連線。推送和 WebSocket 會最先關閉。

- 它最多等待 5 秒，可用 `server.graceSeconds(n)` 修改。到時仍未完成的會被切斷。
- 處於 `await()` 的伺服器在行程收到 SIGTERM 或 Ctrl-C 時，也以同樣的方式停止。
- `server.onStop { db.close() }` 在這之後執行。多個操作按新增的順序執行，某個操作拋出例外時會記入日誌，不影響其他操作。
- 這個時間要短於系統強制結束行程之前允許的時間：Docker 為 10 秒，Kubernetes 為 30 秒。

<!-- en: 4ce277ea2e -->
### HTTPS

```onion
val server = Server::startHttps(443, Server::certificate("fullchain.pem", "privkey.pem"))
server.redirectHttp(80)          // sends plain HTTP to HTTPS
server.strictTransport(300L)     // tells browsers to use HTTPS only
```

- 檔案是 PEM 格式，與 certbot、acme.sh 和 mkcert 寫出的相同。帶有密碼的金鑰會被拒絕。
- **更新憑證不需要重啟。** 每分鐘檢查一次檔案。新檔案無法讀取時，繼續使用舊憑證，日誌中會說明原因。
- 支援 TLS 1.3，以及使用具有前向保密的加密套件的 TLS 1.2。
- **瀏覽器會自動使用 HTTP/2**，處理函式不需要任何改動。一個連線最多同時承載 100 個請求。`server.http2(false)` 將其關閉。WebSocket 和普通 HTTP 仍使用 HTTP/1.1。
- `redirectHttp` 回傳另一個連接埠上的接聽器，它會隨伺服器一起停止。
- `strictTransport(seconds)` 在時間到期之前無法收回。請從較短的時間開始。
- `req.isSecure()` 回傳用戶端是否使用了 HTTPS，此時 `Sessions` 會把自己的 cookie 標為 `Secure`。
- `metrics()` 中有 `tls_certificate_expires_timestamp_seconds`，可用於在到期前發出警告。
- 多個名稱：`Server::certificate(...) + Server::certificate(...)`。每個用戶端得到它所請求名稱的憑證，沒有時得到第一個。

<!-- en: b4bbf416fb -->
### 來自 Let's Encrypt 的憑證

```onion
val server = Server::startHttps(443, Server::letsEncrypt("you@example.com", ["example.com"], "certificates"))
server.redirectHttp(80)          // needed: Let's Encrypt looks here for the proof
```

伺服器自行取得憑證，並在剩餘時間為三分之一時更新。

- 這些名稱必須已經指向這台機器，而且 80 連接埠必須對網際網路開放。
- 在得到第一份憑證之前（通常幾秒），HTTPS 連線會被拒絕。
- **部署新版本時要保留這個目錄**（此處為 `certificates`）。其中有帳戶的金鑰和憑證，而 Let's Encrypt 限制了一週內為相同名稱簽發的數量。
- 失敗時日誌會說明原因。15 分鐘後再試，之後間隔越來越長。
- 帶星號的名稱（`*.example.com`）會被拒絕：透過 80 連接埠無法證明它。
- 呼叫它即表示接受 Let's Encrypt 的條款。
- `Server::acme(directoryUrl, email, names, directory)` 使用另一家憑證機構。請先用 Let's Encrypt 的測試環境 `https://acme-staging-v02.api.letsencrypt.org/directory` 試執行。
- 如果一個名稱後面有多台伺服器，請在別處取得憑證，並使用 `Server::certificate`。

<!-- en: 025b4bf048 -->
### 存取日誌

`server.accessLog()` 在每個請求得到答覆後，透過 [`Log`](#log-module) 寫一行：

```text
2026-12-22T09:25:23.120+09:00 INFO  request id=5f0c2a91b3d4e687 method=GET path=/todos/7 status=200 ms=3 bytes=41 client=127.0.0.1
```

- 設定 `ONION_LOG_FORMAT=json` 後每行是一個 JSON 物件，便於日誌收集器使用。
- 狀態碼為 500 或以上時是警告，因此 `ONION_LOG=warn` 只顯示這些行。
- 處理函式拋出的例外是一行錯誤，帶有堆疊追蹤和相同的 `id`。
- `req.id()` 回傳這個 `id`，可以寫在您自己的日誌裡：`Log::info("paid", ["id": req.id()])`。呼叫 `server.behindProxy(true)` 之後，如果有代理的 `X-Request-Id`，就使用它。
- `cut=true` 表示回應傳送完之前用戶端已經離開。`refused` 行表示連線沒有發來有效的請求。
- 查詢、標頭和 cookie 不會寫入，因為其中可能有機密。

<!-- en: ef024d7ddd -->
### 指標

`server.metrics()` 以 Prometheus 讀取的文字格式回傳計數和耗時。請只讓您的監控系統能存取它，例如放在 `localhost` 上的第二個伺服器：

```onion
Server::start("localhost", 9100).get("/metrics") { req -> Server::text(server.metrics()) }
```

| 指標 | 含義 |
|---|---|
| `http_requests_total` | 回應數，按 `method`、`route` 和 `status` 劃分 |
| `http_request_duration_seconds` | 耗時的直方圖，按 `method` 和 `route` 劃分 |
| `http_requests_refused_total`, `http_requests_cut_total` | 格式錯誤或過慢的請求；過早離開的用戶端 |
| `http_requests_in_flight`, `http_requests_waiting` | 目前的請求；其中等待 `maxConcurrent` 的 |
| `http_connections_open`, `http_websockets_open` | 目前的連線 |
| `jvm_heap_used_bytes`, `jvm_heap_max_bytes` | 記憶體 |

`route` 是路由的模式，例如 `/todos/:id`，因此序列數不會超過路由數。檔案為 `(file)`，`spa` 的頁面為 `(app)`，`handleAll` 為 `(other)`，其餘為 `(none)`。

<!-- en: f7dd44497a -->
### 限制

| 限制 | 超過時 |
|---|---|
| 同時執行 64 個處理函式；用 `server.maxConcurrent(n)` 修改 | 後面的請求排隊等待 |
| 10,000 個開啟中的連線 | 新的連線會被關閉 |
| 其中每個用戶端 2500 個；用 `server.maxConnectionsPerClient(n)` 修改 | 新的連線會被關閉 |
| 請求數沒有限制；`server.limitRequests(600, 60L)` 允許一個用戶端每分鐘 600 個 | 帶 `Retry-After` 的 429 |
| 請求行和標頭共 64 KiB | 431 |
| TLS 握手 10 秒 | 連線被關閉 |
| 接收標頭 30 秒，同一連線上兩個請求之間也是 30 秒 | 408，或關閉連線 |
| 主體到達速度低於每秒 1000 位元組（前一分鐘除外） | 408 |
| 正在接收的請求主體占到堆積記憶體的四分之一 | 503 |
| 用戶端在一分鐘內從較長的回應中接收不到 64 KiB | 連線被關閉 |

- 如果處理函式主要在等待資料庫或其他服務，請調大 `maxConcurrent`。
- 慢的用戶端會占用一個連線，但絕不會占用處理函式的名額。
- **在 Java 24 或更高版本上，同時有數千個連線的成本也很低：** 它們使用虛擬執行緒。
  - 短的處理函式也在虛擬執行緒上執行。至少有一個處理器始終不執行處理函式，因此長時間的計算不會耽誤任何人。
  - 當其他地方（例如 `Future::async`）的計算占用了所有處理器時，伺服器會在大約半秒內增加執行緒。
  - `ONION_JAVA_OPTS=-Donion.server.virtualThreads=false` 將其關閉。在 Java 21 到 23 上，`=true` 將其開啟，但這時 `Future::async` 中的計算可能會耽誤伺服器。
- 用戶端按一個 IPv4 位址或一個 IPv6 /64 網路計算。一個辦公室或行動網路可能共用一個位址，因此請留些餘量。
- 呼叫 `server.behindProxy(true)` 之後，不再按用戶端統計連線數，`limitRequests` 則依據 `X-Forwarded-For`。
- 除非您自己設定，否則連線數限制不適用於本機。

<!-- en: 5a48f7bf29 -->
### 回應

| 函式 | 回應 |
|---|---|
| `Server::text`, `Server::json`, `Server::html` | 200，內容為該型別的文字 |
| `Server::bytes(content, contentType)` | 200，內容為位元組 |
| `Server::file(path)` | 200，內容為一個從磁碟傳送的檔案 |
| `Server::notFound()` | 404 |
| `Server::status(code, body)` | 其他任何內容 |
| `throw Server::failure(code, message)` | 錯誤，在處理函式的任何深處都能使用，以 problem JSON 回傳 |

`Server::file` 提供的正是傳給它的路徑。要讓用戶端選擇檔案，請使用 `files`。

回應是不可變的，因此 `withStatus`、`withHeader` 和 `withCookie` 回傳新的回應：

```onion
val r = Server::json("{\"a\":1}").withStatus(201).withHeader("X-Test", "yes")
```

建立回應不涉及socket，因此可以單獨測試處理函式：用 `status()`、`body()`、`bytes()` 和 `header(name)` 讀取答覆。

<!-- en: fbaa30d251 -->
### Cookie

```onion
val signedIn = Server::text("hi").withCookie("sid", token)
val forAnHour = Server::text("hi").withCookie(Server::cookie("sid", token).maxAgeSeconds(3600).secure(true))
val signedOut = Server::text("bye").withoutCookie("sid")
```

- 預設情況下，cookie 保留到瀏覽器關閉，適用於所有路徑，並且是 `HttpOnly` 和 `SameSite=Lax`。
- `Server::cookie` 回傳 `Server.Cookie`。可用的步驟有 `maxAgeSeconds`、`path`、`domain`、`secure`、`httpOnly` 和 `sameSite`。
- 不回傳 `Response` 的處理函式用 `req.setCookie(cookie)` 設定 cookie。
- 值可以是任意文字。cookie 不能包含的字元會做百分號編碼，`req.cookie` 會將其解碼。

<!-- en: f1042f4b6c -->
### WebSocket

`server.webSocket(path) { socket -> ... }` 為雙方都能隨時傳送的連線設定路由：

```onion
server.webSocket("/rooms/:id") { socket ->
  if !rooms.contains(socket.param("id")) { throw Server::failure(404, "no such room") }
  socket.send("welcome")
  socket.onText { text -> socket.send("you said " + text) }
  socket.onClose { println("gone") }
}
```

| 方法 | 作用 |
|---|---|
| `send(text)`, `send(bytes)` | 傳送一條訊息並立即回傳；跟不上的慢用戶端會被斷開 |
| `onText { text -> }`, `onBytes { bytes -> }` | 對每條訊息依次執行 |
| `onClose { }` | 無論連線怎樣結束，都執行一次 |
| `close()`, `isOpen()` | 結束連線；是否仍接受訊息 |
| `request()`, `param(name)` | 開啟這個連線的請求 |

- 處理函式在連線開啟之前執行，可以拋出 `Server::failure` 來拒絕。
- 其他來源的頁面會以 403 拒絕，因為使用者的瀏覽器會連同 cookie 一起傳送。
- 一條訊息的長度不能超過 `maxBodySize` 允許的大小。
- 要向頁面推送具型別的值，請使用 `WebApi` 的 `events`，它會替您完成這一切。

<!-- en: ce1baec548 -->
### 過濾器

`server.use { req, next -> ... next.handle(req) ... }` 在每個請求的外圍執行。最先新增的在最外層。過濾器可以自己作答，也可以修改 `next` 的答覆。

<!-- en: f798451c45 -->
### WebApi

`server.api("/api")` 回傳 `WebApi`，即處理函式以記錄為單位的 JSON API：

```onion
val api = server.api("/api")
api.get("/todos").returns(Todo::doc().list()) { req -> store.all() }
api.post("/todos").takes(Draft::doc()).returns(Todo::doc()) { req, draft -> store.add(draft) }
api.delete("/todos/:id").runs { req -> store.remove(req.longParam("id")) }
```

| 方法 | 作用 |
|---|---|
| `get`, `post`, `put`, `patch`, `delete` | 開始一條路由；用 `takes`、`returns` 和 `runs` 完成 |
| `query(shape)` | 接在 `get(path)` 等之後：把查詢參數作為記錄交給處理函式 |
| `events(path, shape)` | 推送；`send(value)` 發給每個正在接聽的頁面，`listeners()` 回傳其數量。末尾的 `{ req -> ... }` 可以拋出例外來拒絕接聽者 |
| `events(path, shape, query)` | 同上，用於傳送具型別查詢參數的頁面；檢查寫成 `{ req, query -> ... }` |
| `feed.send(value) { page -> ... }` | 只推送給條件選中的頁面，例如根據 `page.param("id")` |
| `feed.onOpen { page -> ... }`, `feed.onClose { page -> ... }` | 在頁面開始接聽時，以及離開後執行；`page.send(value)` 只發給該頁面，`page.request()` 是它的請求 |
| `typescript()`, `javascript()` | 瀏覽器的用戶端，具型別和不具型別 |
| `allowOrigin(origin)` | 允許由其他來源提供的應用呼叫該 API |

用戶端也會以 `client.js` 的名稱在該前綴下提供。指南見 [Web 應用](../guide/web-apps.md)。

<!-- en: 9937bd624b -->
### Sessions

`Sessions[T]` 用 cookie 記住誰已登入。`T` 是工作階段保存的內容，例如使用者的 id：

```onion
val logins = new Sessions[String]()
logins.start(req, "ali")                 // signs in, and sets the cookie
val name: String? = logins.find(req)     // null when nobody is signed in
val sure: String = logins.require(req)   // or answers 401
logins.end(req)                          // signs out
```

| 方法 | 設定 |
|---|---|
| `lifetimeSeconds(n)` | 未使用的工作階段保留多久；不設定時為兩週 |
| `cookieName(name)` | cookie 的名稱；不設定時為 `sid` |
| `secure(true)` | 總是給 cookie 加上 `Secure`，而不只是在 HTTPS 之後 |

如果沒有指定儲存位置，工作階段保存在記憶體中：

- `new Sessions[String](Sessions::database(db))` 把工作階段保存在資料庫中，因此重啟後仍然有效。
- `Sessions::database(db, shape)` 保存記錄；第三個引數指定表名。
- 您自己編寫的 `Sessions.Store` 可以把工作階段保存在任何其他地方。

<!-- en: 45b6797439 -->
### RateLimit

`new RateLimit(times, seconds)` 限制某件事可以嘗試的頻率，按鍵分別計數：

| 方法 | 作用 |
|---|---|
| `take(key)` | 計一次嘗試；超出時回傳帶 `Retry-After` 的 429 |
| `tryTake(key)` | 同上，但改為回傳 `false` |
| `clear(key)` | 讓該鍵重新開始計數 |

`req.clientAddress()` 適合作為鍵。呼叫 `server.behindProxy(true)` 之後，它是代理報告的位址，而不是代理自己的位址。

---

<!-- en: b4431a7a99 -->
## Archive

zip 和 gzip（`onion.Archive`）。不支援 tar。

```onion
Archive::zip("out.zip", ["a.txt", "b.txt"])
Archive::zipDir("site.zip", "site")          // keeps paths relative to "site"
val names = Archive::entries("out.zip")      // without extracting
val written = Archive::unzip("out.zip", "extracted")

Archive::gzipFile("big.log", "big.log.gz")   // streams, rather than reading it all in
Archive::gunzipFile("big.log.gz", "big.log") // and the reverse
val bytes = Archive::gunzip(Archive::gzip(text.getBytes()))
```

- **`unzip` 不會在目標目錄之外寫入任何內容。** 遇到名為 `../../.ssh/authorized_keys` 的項目（「zip slip」攻擊）時會拋出例外，訊息中會指出該項目。
- 即使 `targetDir` 是相對路徑，`unzip` 也回傳絕對路徑。
- 項目的時間是固定的，因此相同的檔案總是得到相同的位元組，歸檔可以計算校驗和，也可以快取。

---

<!-- en: c0aaf2d667 -->
## Concurrent

執行緒，以及執行緒之間安全地分擔工作所需的部件（`onion.Concurrent`）。

執行緒池有固定數量的普通執行緒，用來限制同時執行的數量。如果有很多主要在等待的任務，請使用 [`Future::async`](#future-module)。

<!-- en: 711b488ebb -->
### 同時處理多個元素

`parallelMap` 就是 `map`，只是同時處理多個元素：

```onion
val thumbs = files.parallelMap { f -> resize(f) }          // one for each processor
val pages = urls.parallelMap(16) { u -> Http::get(u) }     // at most 16; good for work that waits
```

- 結果按清單的順序排列。
- 函式拋出例外時，不再開始處理新的元素，該例外會傳給呼叫者。

<!-- en: defc5db665 -->
### Pool

```onion
val pool = Concurrent::pool(4)                     // or Concurrent::pool() for one per CPU
val bodies = pool.mapAll(urls, (u) -> Http::get(u))
pool.close()
```

- 無論哪個先完成，`mapAll` 都**按輸入的順序**回傳結果。某個元素失敗時，它會等其他元素完成，然後拋出例外。
- 用完後請關閉執行緒池。忘記關閉的執行緒池不會妨礙程式結束。

完整 API：

- `Concurrent::cpus()`：這台機器可用的處理器數量（不帶引數的 `Concurrent::pool()` 就採用這個大小）
- `pool.size()`：這個執行緒池的執行緒數
- `pool.submit(f)`：在工作執行緒上執行 `f`，回傳 `Future`
- `pool.mapAll(items, f)`：見上文
- `pool.close()`：不再接受工作，並中斷正在執行的工作
- `pool.awaitClose(timeoutMillis)`：不再接受工作，並等待正在執行的工作；回傳是否全部在時限內完成

<!-- en: 93c890d766 -->
### 重複執行的工作

```onion
val cleanup = Concurrent::every(60000L) { store.purge() }   // now, then a minute after each run ends
cleanup.close()                                             // waits for the run in progress
```

- 所有執行都在同一個執行緒上進行，因此不會有兩次重疊。
- 拋出例外的那一次會作為錯誤記入日誌，下一次照常執行。
- `close()` 從不中斷正在進行的執行。`awaitClose(timeoutMillis)` 最多等待指定的時間，並回傳工作是否已經結束。
- 區塊自己也可以呼叫 `close()`，那麼這一次就是最後一次。
- `isClosed()` 回傳是否已經關閉。該執行緒是背景執行緒（daemon），不會讓程式保持執行。

<!-- en: c7f51a8fe6 -->
### Counter、Lock、Channel

```onion
val hits = Concurrent::counter()
hits.increment()

val lock = Concurrent::lock()
lock.withLock { /* … */ }         // releases even if the body throws

val chan: Concurrent.Channel[String] = Concurrent::channel(16)   // bounded on purpose
chan.send("work")                   // chan.send(42) is a compile error
val item = chan.receiveTimeout(1000) // a String?, null rather than blocking forever
```

- 請優先使用 `withLock`，而不是 `acquire` 和 `release`。如果兩者之間的程式碼拋出例外，鎖會一直被占用，其他執行緒將永遠等待。
- 通道總是有容量上限，因此傳送得再快也不會占滿記憶體。它拒絕 `null`，因為 `null` 表示「什麼也沒收到」。

完整 API：

- `Concurrent::counter()` / `Concurrent::counter(initial)`
- `counter.get()` / `counter.increment()` / `counter.decrement()` / `counter.add(delta)` / `counter.set(next)`
- `counter.compareAndSet(expected, next)`：僅當值仍等於 `expected` 時才設定
- `Concurrent::lock()`
- `lock.withLock(body)`：見上文
- `lock.acquire()` / `lock.release()`：手動取得和歸還鎖
- `lock.tryAcquire()`：僅當鎖空閒時取得；回傳是否取得
- `lock.isHeld()`：鎖目前是否被占用
- `Concurrent::channel(capacity)`：回傳 `Channel[T]`；用宣告的型別（`val c: Concurrent.Channel[String] = ...`）或 `Concurrent::channel[String](capacity)` 指定 `T`。不指定時，通道接受任何值，`receive()` 回傳 `Object`
- `chan.send(item)` / `chan.trySend(item)`：已滿時，前者等待，後者回傳 false
- `chan.receive()` / `chan.receiveTimeout(timeoutMillis)`：前者等到有內容到達（通道已關閉且取空後為 null），後者逾時後回傳 null
- `chan.size()` / `chan.isEmpty()`
- `chan.close()` / `chan.isClosed()`：拒絕之後的傳送，包括正在等待空位的傳送；已在佇列中的內容仍可接收，之後 `receive()` 回傳 null
- `chan.drain()`：取出目前佇列中的全部內容，使通道變空

---

<!-- en: 6094fc3998 -->
## Retry

對偶爾失敗的操作（例如網路呼叫）進行重試（`onion.Retry`）。

```onion
val page = new Retry(3).run { download(url) }        // three tries at most
```

- 最後一次也失敗時，拋出那次的例外。
- 第二次嘗試前等待 200 毫秒，之後每次加倍，但不超過 30 秒。
- 每次等待會隨機縮短，最多縮短一半，因此許多程式不會在同一時刻一起重試。
- `new Retry(5, 100L)` 從 100 毫秒開始。`new Retry(5, 100L, 2000L)` 最多等待兩秒。

`onlyIf` 指定哪些例外值得重試。其他例外會立即拋出：

```onion
val text = new Retry(3).onlyIf((e) -> e is java.io.IOException).run { download(url) }
```

`runUntil` 用於以回傳值表示失敗的呼叫。最後一次嘗試後，它回傳得到的結果：

```onion
val reply = new Retry(3).runUntil(() -> Http::request("GET", url).send()) { r -> r.isOk() }
```

只重試可以安全執行兩次的操作。即使沒有收到回答，訂單也可能已經送達。

<!-- en: 83ca616e75 -->
## Cache

保存取得較慢的結果（`onion.Cache`），有項目數量上限和保存時限。

```onion
val users = new Cache[Long, String](1000, 60000L)    // 1000 entries, each for a minute
val name = users.get(42L) { loadName(42L) }          // loads it only when it is not there
```

- 多個執行緒可以共用一個快取。多個執行緒同時請求一個不存在的鍵時，由一個執行緒載入，其他執行緒等待它的結果。
- 快取已滿時，淘汰最久沒有使用的項目。
- 不指定時間的 `new Cache[K, V](1000)` 會一直保存項目，直到它被擠出。
- 載入時拋出例外的話不會保存結果，因此下一次 `get` 會重新嘗試。

| 方法 | 作用 |
|---|---|
| `cache.get(key) { ... }` | 該值；不存在或已過期時會先載入 |
| `cache.find(key)` | 該值；不存在時為 `null` |
| `cache.put(key, value)` | 保存一個值 |
| `cache.remove(key)`, `cache.clear()` | 忘記一個鍵，或全部 |
| `cache.size` | 其中有多少項目 |

<!-- en: 01a17a5ecd -->
## Db

透過 JDBC 使用 SQL。驅動不隨附，由專案自己宣告：

```toml
[dependencies]
"org.postgresql:postgresql" = "42.7.3"
```

```onion
val db = Db::connect("jdbc:postgresql://localhost/app", "user", "secret")

val rows = db.query("SELECT id, name FROM users WHERE age > ?", 18)
val one  = db.queryOne("SELECT * FROM users WHERE id = ?", 7)   // Map[String, Object]?: null when nothing matches
val n    = db.queryValue("SELECT COUNT(*) FROM users")          // Object?: first column of first row, null when none or SQL NULL
db.update("INSERT INTO users VALUES (?, ?)", 8, "ada")
val id   = db.insert("INSERT INTO notes(title) VALUES (?)", "x") // the generated key, a Long

db.transaction((conn) -> {
  conn.update("UPDATE accounts SET balance = balance - ? WHERE id = ?", 100, 1)
  conn.update("UPDATE accounts SET balance = balance + ? WHERE id = ?", 100, 2)
})

db.isClosed()   // false until db.close() is called
db.close()
```

對於不需要登入資訊的資料庫（SQLite、H2），`Db::connect(url)` 還有隻帶一個引數的形式：`Db::connect("jdbc:sqlite:local.db")` 就是 `Db::connect(url, null, null)`。

值總是**繫結**的，從不串接到 SQL 中，因此 `WHERE name = ?` 對任何名稱都是安全的，也不會不小心拼出 SQL 字串。

- List 可以填入 `in (?)`：`db.query("... WHERE id IN (?)", ids)` 會變成 `IN (?, ?, ?)`。空 List 不符合任何一列。對 `not in (?)` 使用空 List，或在其他任何位置使用 List，都是錯誤。
- 列舉常數按其名稱寫入，`queryAs` 也按名稱讀回。

區塊回傳時交易提交，拋出例外時交易復原並重新拋出。它回傳區塊的回傳值：`val id = db.transaction { t -> t.insert("...") }`。回傳 `Result.Err` 的區塊也會復原，呼叫回傳該 `Err`。沒有可能忘記配對的 `begin`/`commit`：如果手動配對之間的程式碼拋出例外，連線會留著未結束的交易，之後無關的陳述式就會加入其中。

一列是從欄標籤到值的 `Map`，按查詢的順序排列。用的是標籤，因此 `SELECT x AS y` 得到 `y`。兩個欄標籤相同會報錯，而不是悄悄丟掉一欄；請用 `AS` 為其中一欄取別名。欄名不區分大小寫：H2 對 `select id` 報告 `ID`，`row["id"]` 仍能讀取。

<!-- en: dfe5e761c4 -->
### 把資料列讀成記錄

`queryAs` 把每一列讀入記錄，`queryOneAs` 讀取第一列，沒有時回傳 null：

```onion
record User(id: Long, name: String, age: Int?, createdAt: java.time.LocalDate)

val users: List[User] = db.queryAs(User::class, "SELECT * FROM users")
val one: User?        = db.queryOneAs(User::class, "SELECT * FROM users WHERE id = ?", 7)
```

- 組成部分讀取同名的欄，忽略大小寫和 `_`：`createdAt` 讀取 `created_at`。其他欄會被忽略。
- 沒有對應欄的組成部分取其預設值：`tags: List[String] = []`。
- 以下情況是錯誤，並會指出欄和組成部分：既沒有這樣的欄，也沒有預設值；不是 `T?` 的組成部分遇到 NULL；值與型別不符（`Int` 遇到 3000000000）。
- 組成部分可以是數字、`String`、`Boolean`（0 和 1 也可以，用於 SQLite）、按名稱讀取的列舉、`LocalDate`、`LocalDateTime`、`Instant`，或驅動自己的型別。

<!-- en: 406eb23575 -->
### 連線池

一個 `Conn` 只屬於一個執行緒。伺服器或任何在多個執行緒上執行的程式碼，請使用連線池：

```onion
val db = Db::pool("jdbc:postgresql://localhost/app", "user", "secret", 20)   // at most 20 connections

db.query("SELECT * FROM users")                    // borrows a connection for this call
db.transaction { conn -> conn.update("...") }      // one connection for the whole body
val n = db.withConnection { conn -> conn.queryValue("SELECT 1") }
db.close()
```

- 在 `transaction` 或 `withConnection` 的區塊中，請使用傳入的連線。在那裡對連線池進行呼叫會取得第二個連線，而且在交易之外。
- 如果所有連線連續 30 秒都在使用中，呼叫就會失敗。
- 不指定大小時，`Db::pool(url)` 和 `Db::pool(url, user, password)` 最多保存 10 個連線。

<!-- en: 87d5b6dded -->
### 資料庫結構遷移

遷移是擴充 `Migration` 的類別。專案在 `db/migrate` 的每個檔案中放一個，由 [`onion db:migrate`](../tools/project-cli.md#onion-generate-migration-onion-db) 執行。[資料庫指南](../guide/database.md#change-the-schema)從頭講起。

```onion
class CreateOrders extends Migration {
public:
  override def change(): void {
    createTable("orders") { t ->
      t.string("code", limit = 20, nullable = false, unique = true)
      t.decimal("total", precision = 12, scale = 2, default = 0)
      t.references("user", foreignKey = true)
      t.timestamps()
    }
    addIndex("orders", ["user_id", "created_at"])
  }
}
```

`createTable` 會自動加入鍵欄 `id`，`createTableWithoutId` 則不會。

| 在 `createTable` 的區塊中 | 欄 |
|---|---|
| `string`（`limit`，預設 255）、`text` | 文字 |
| `integer`, `bigint`, `float`, `decimal` (`precision`, `scale`) | 數字 |
| `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` | 資料庫自己對應的型別 |
| `column(name, "tsvector")` | 按資料庫的寫法指定的型別 |
| `references("user")` | `user_id` 及其索引；`foreignKey = true` 會檢查該使用者是否存在 |
| `timestamps()` | `created_at` 和 `updated_at`，插入資料列時設定 |
| `index(["a", "b"])` | 索引，不是欄 |
| `foreignKey("boss_id", "users")` | 上面某一欄的外部索引鍵 |
| `primaryKey(["a", "b"])` | 用 `createTableWithoutId` 建立的表的鍵 |

- 每種欄都可以帶 `nullable = false`，大多數可以帶 `default = ...`；預設值寫成 `sql("...")` 時是 SQL。
- `string`、`integer`、`bigint`、`uuid` 和 `column` 可以帶 `unique = true`。

| 在 `change` 中 | 復原時 |
|---|---|
| `createTable`, `createTableWithoutId` | 刪除表 |
| `renameTable`, `renameColumn` | 恢復舊名稱 |
| `addColumn(table, name, type, ...)`, `addTimestamps(table)` | 刪除欄 |
| `addIndex(table, columns)`, `addReference(table, name)`, `addForeignKey(table, toTable)` | 將其刪除 |
| `removeIndex`, `removeReference`, `removeForeignKey` | 按給出的選項重新新增 |
| `removeColumn(table, name, type, ...)`, `dropTable(table) { t -> ... }` | 重新建立，但沒有資料 |
| `changeColumnNull(table, name, nullable)`, `changeColumnDefault(table, name, from, to)` | 設回舊值 |
| `reversible { dir -> dir.up { ... }; dir.down { ... } }` | 執行 `down` |
| `removeColumn(table, name)`, `dropTable(table)`, `changeColumn`, `execute(sql)`, `db()` | 是錯誤，在做出任何更改之前就會報告 |

對於表中最後一列的情況，請用 `up` 和 `down` 代替 `change`，或使用 `reversible`。`db()` 是連線，可用來讀取或修改資料列。

- **每個遷移是一個交易。** 失敗時，PostgreSQL 和 SQLite 會全部撤銷。MySQL、MariaDB 和 H2 無法撤銷結構更改：在這些資料庫上，一個遷移只放一項更改。
- **不能在交易中執行的陳述式**，例如 PostgreSQL 的 `CREATE INDEX CONCURRENTLY`，請放在單獨的遷移中，並寫上 `override def transactional(): Boolean = false`。
- **表 `schema_migrations`** 記錄已執行的版本。合併分支帶來的、比最後一個更早的遷移仍會執行。
- **SQLite 不能修改欄**，也不能給已存在的表加入外部索引鍵。在那裡 `changeColumn`、`changeColumnNull`、`changeColumnDefault` 和 `addForeignKey` 都是錯誤。MySQL 沒有 `changeColumnNull`：請使用 `changeColumn`。

程式可以執行建置時附帶的遷移，也可以執行自己持有的遷移：

```onion
db.migrate()                                                    // the project's, on a Conn or a Pool
db.migrate(["20261223093000_create_orders": new CreateOrders()])

val migrations = new Migrations(conn)                           // or new Migrations(conn, [...])
migrations.onProgress { line -> Log::info(line) }
migrations.migrate()                                            // the names of what ran
migrations.rollback(2)
migrations.redo()
migrations.migrateTo("20261223093000")
migrations.status()                                             // up(), version() and name() of each
```

<!-- en: 5283c1715b -->
### 資料庫結構與種子資料

`db/schema.on` 中是擴充 `Schema` 的類別 `DbSchema`。`onion db:migrate`、`db:rollback` 和 `db:migrate:redo` 根據資料庫中的表寫出它。`db/seeds.on` 中是您的類別 `DbSeeds`，它擴充 `Seeds`。

```onion
db.loadSchema()                            // the tables of db/schema.on, on a Conn or a Pool
db.migrate()                               // only what is newer than the schema
db.seed()                                  // db/seeds.on

new Migrations(conn).schema()              // the source of db/schema.on, from the tables now
```

- **`loadSchema` 需要空的資料庫。** 它從不刪除表。
- **種子資料是一個交易。** 在 `run` 中，`db()` 是連線；`insertOnce(table, key, others)` 會加入一列，除非已有一列具有 `key` 中的各個值。
- **結構中包含：** 表、欄、鍵、外部索引鍵和索引，帶條件或運算式的索引也包含在內。不包含檢視、觸發程序、檢查條件約束、計算欄位，以及 PostgreSQL 的列舉和擴充。需要這些的專案應改為執行遷移：`onion db:migrate --no-dump`。
- **請載入與來源同類的資料庫。** Onion 沒有對應名稱的型別，會按該資料庫的寫法寫出。

<!-- en: d4f8d0d53b -->
### 兩者通用的型別

`Db.Session` 是 `Conn` 和 `Pool` 共同的介面：在只執行陳述式的類別中接收 `Db.Session`，測試時就可以傳入單個連線。

---

<!-- en: 089c53ed06 -->
## Regex

正規表示式工具。

<!-- en: 7d6132c571 -->
### 比對

```
Regex::matches(input, pattern): Boolean   // Entire string matches
Regex::find(input, pattern): Boolean      // Pattern found anywhere
```

<!-- en: f854518a7e -->
### 擷取

```
Regex::findAll(input, pattern): List[String]
Regex::findFirst(input, pattern): String
Regex::groups(input, pattern): List[String]   // First match groups
Regex::groupsAll(input, pattern): List[List[String]]  // All matches groups
```

<!-- en: c784f67561 -->
### 替換

```
Regex::replace(input, pattern, replacement): String
Regex::replaceFirst(input, pattern, replacement): String
```

`replacement` 不是普通文字，而是遵循 `java.util.regex.Matcher` 的替換語法：`$1`、`$2` 等會插入擷取組，而字面的 `$` 必須以 `\$` 的形式傳給 Java。在 Onion 的字串字面值中，這個反斜線本身需要跳脫，所以請寫 `\\$`。（只寫 `"\$"` 是編譯錯誤：不支援 `\$` 這種跳脫。）

```
Regex::replace("2024-05", "(\\d+)-(\\d+)", "$2/$1")   // "05/2024"
Regex::replace("a.b", ".", "\\$")                      // "$$$"  -- literal dollar signs
```

用函式計算每次替換的內容。它接收比對到的各個組，索引 0 是整個比對結果，回傳的結果原樣插入：

```
Regex::replace("a1b22", re"\d+") { g -> "<" + g[0].length() + ">" }        // "a<1>b<2>"
Regex::replace("x **b** y", re"\*\*(.+?)\*\*") { g -> "<b>" + g[1] + "</b>" }   // "x <b>b</b> y"
```

<!-- en: 202d2c88b3 -->
### 分割

```
Regex::split(input, pattern): List[String]   // trailing empty fields are kept: ("x;y;;", ";") is 4 fields
Regex::split(input, pattern, limit): List[String]
```

<!-- en: d4c4cdd840 -->
### 其他工具

```
Regex::quote(literal): String    // Escape special characters
Regex::isValid(pattern): Boolean
```

<!-- en: 6ace1c672b -->
### 在字串上呼叫

`Regex` 不給字串新增方法：請寫 `Regex::findAll(s, p)`，而不是 `s.findAll(p)`。Java 的 `String` 有四個方法與這裡的函式同名，但行為不同：

| 在值上呼叫 | 作用 | `Regex::` 形式 |
|---|---|---|
| `s.replace(a, b)` | 把 `a` 當作普通文字 | 把 `a` 當作正規表示式 |
| `s.split(p)` | 回傳 `String[]`，丟棄末尾的空欄位 | 回傳 `List`，保留空欄位 |
| `s.matches(p)`, `s.replaceFirst(p, r)` | `s` 來自 Java 且為 `null` 時拋出 `NullPointerException` | 回傳 `false` 和 `""` |

```
"a1b22c333".replace("\\d+", "-")          // "a1b22c333": there is no text \d+ in it
Regex::replace("a1b22c333", "\\d+", "-")  // "a-b-c-"
```

<!-- en: 46cc5f0e26 -->
### 整體比對

```
Regex::matchGroups(input, pattern): List[String]
```

**整個** `input` 相符時回傳各個組，否則回傳 `null`。索引 0 是第 1 組，沒有參與比對的組是 `""`。模式 `case re"..." (a, b) =>` 使用的就是它。

```
Regex::captureGroup(input, pattern, group): String?
```

單個組的文字，或者 `null`。第一個組的編號是 1。輸入不相符時為 `null`，模式的那一部分不存在時也為 `null`，因此可以區分「不存在」和「為空」。`record ... from re"..."` 的 `T?` 組成部分使用的就是它。

<!-- en: d0e52ee92d -->
### 接受 Pattern 字面值的多載

`re"..."` 字面值是 `java.util.regex.Pattern`。上面的每個方法都可以用它代替文字：

```
Regex::matches(input, pattern: Pattern): Boolean
Regex::find(input, pattern: Pattern): Boolean
Regex::findAll(input, pattern: Pattern): List[String]
Regex::findFirst(input, pattern: Pattern): String
Regex::groups(input, pattern: Pattern): List[String]
Regex::groupsAll(input, pattern: Pattern): List[List[String]]
Regex::replace(input, pattern: Pattern, replacement): String
Regex::replaceFirst(input, pattern: Pattern, replacement): String
Regex::split(input, pattern: Pattern): List[String]
Regex::split(input, pattern: Pattern, limit): List[String]
```

```
val p = re"[\w.]+@[\w.]+";
val emails: List[String] = Regex::findAll("alice@example.com", p);
```

<!-- en: a7547721c6 -->
### 範例

```
val text: String = "Email: alice@example.com, bob@test.org";
val emails: List[String] = Regex::findAll(text, "[\\w.]+@[\\w.]+");
// ["alice@example.com", "bob@test.org"]

val masked: String = Regex::replace(text, "@[\\w.]+", "@***");
// "Email: alice@***, bob@***"

if (Regex::matches("hello123", "[a-z]+\\d+")) {
  IO::println("Pattern matched!");
}
```

---

<!-- en: 909e920b00 -->
## Map 的方法

`Map` 在 `java.util.Map` 自己的方法之外擁有的方法，以及兩個用來建立 map 的 `List` 方法。它們在 prelude 中用 Onion 寫成，無需匯入。接收者不能是 `null`。它們取代了 `onion.Maps` 類別，見[遷移到 1.0](../migration/pre-1.0.md)。

<!-- en: 325e0125f8 -->
### 建立

```onion
val m: Map[String, Int] = ["a": 1, "b": 2]   // a LinkedHashMap: insertion order, mutable
val empty: Map[String, Int] = [:]            // empty, mutable
```

<!-- en: 0877de1944 -->
### 存取

| 呼叫 | 結果 |
|------|--------|
| `m.getOrElse("x") { compute() }` | 該鍵的值；只有鍵不存在時才執行區塊 |
| `m.getOrPut("x") { make() }` | 該鍵的值；沒有時執行區塊，並把結果存入。區塊可以使用這個 map 本身，遞迴的記憶化就是這樣做的 |
| `m.keys()` | 按順序排列的鍵的 `List`；它是與 map 無關的快照 |
| `m.toList()` | 按順序排列的項目 `List[Map.Entry[K, V]]` |
| `m.getOrDefault("x", 0)` | `java.util.Map` 自己的方法 |
| `m.values()` | `java.util.Map` 自己的方法：map 的即時檢視，不是快照 |

<!-- en: 0dba842083 -->
### 轉換

結果 map 保持接收者的迭代順序。

```onion
m.mapValues((v: Int) -> v * 2)                 // same keys, new values; mutable
m.mapKeys((k: String) -> k.toUpperCase())      // new keys; mutable. Equal new keys: the later entry wins
m.filter((k: String, v: Int) -> v > 0)         // the accepted entries; mutable
m.filterKeys((k: String) -> k.startsWith("a")) // by key; mutable
m.filterValues((v: Int) -> v > 0)              // by value; mutable
m.invert()                                     // keys and values swapped; mutable
m.sortedByKey()                                // in the order of the keys; mutable
m.mapMap((e) -> new AbstractMap.SimpleEntry[Int, String](e.getValue(), e.getKey()))   // a new Map of what f makes of each entry; mutable
m.map((k: String, v: Int) -> k + "=" + v)      // one value per entry, as a mutable List
m.toList((k: String, v: Int) -> k + "=" + v)   // the same as map
m.forEach((k: String, v: Int) -> println(k))   // java.util.Map's own method
```

尾隨 lambda 不需要參數型別：`m.map { k, v -> k + "=" + v }`。

<!-- en: dd34263ba5 -->
### 查詢

```onion
m.count((k: String, v: Int) -> v > 0)          // how many entries are accepted
m.anyEntry((k: String, v: Int) -> v < 0)       // true if at least one is accepted
m.allEntries((k: String, v: Int) -> v >= 0)    // true if every one is accepted (true when empty)
m.any((k: String, v: Int) -> v < 0)            // `any`, `all` and `none`, as on a list
m.all((k: String, v: Int) -> v >= 0)
m.none((k: String, v: Int) -> v < 0)
m.contains("a")                                // true if the map has the key; also `"a" in m`
```

<!-- en: a02ae82f24 -->
### 由清單建立

```onion
xs.groupBy((x: Item) -> x.category())   // Map[K, List[Item]]; the map and its lists are mutable
xs.countBy((x: Item) -> x.category())   // Map[K, Int] of frequencies; mutable
xs.addFirst(item)                       // these four change xs itself
xs.addLast(item)
xs.removeFirst()                        // gives the element; NoSuchElementException when xs is empty
xs.removeLast()
xs.getOrNull(9)                         // null outside the list, where xs[9] throws
foreach i in xs.indices() { ... }       // the positions, 0..<xs.size
xs.lastIndex()                          // the last position; -1 for an empty list
```

鍵按首次出現的順序排列。兩者也都能用於陣列。

<!-- en: 52e528e4fd -->
### 合併

每個方法都回傳可以修改的新 map，接收者保持不變。

```onion
m.merge(other)                                 // other's value wins for a key in both
m + other                                      // the same; also m.plus(other), and m += other for a var
m.mergeWith(other, (x: Int, y: Int) -> x + y)  // a key in both gets combine(m's, other's)
m.maxBy((k: String, v: Int) -> v)              // the entry with the greatest value; null for an empty map
m.minBy((k: String, v: Int) -> v)              // the entry with the smallest
m.sumBy((k: String, v: Int) -> v)              // the sum over the entries
m.sortedBy((k: String, v: Int) -> -v)          // a copy in that order; mutable
m.update("a", (v: Int) -> v + 1)               // one value replaced; a plain copy when the key is absent
```

有三個引數的 `m.merge(key, value, f)` 是 `java.util.Map` 自己的方法，它會修改 `m`。

---

<!-- en: a59d3c15c1 -->
## Set 的方法

`Set` 在 `java.util.Set` 自己的方法之外擁有的方法。它們在 prelude 中用 Onion 寫成，無需匯入。接收者不能是 `null`。它們取代了 `onion.Sets` 類別，見[遷移到 1.0](../migration/pre-1.0.md)。

<!-- en: 6b62b8521f -->
### 建立

```onion
val a = Set::of(1, 2, 3)               // unmodifiable (java.util.Set)
val b = new HashSet[Int]()             // empty, mutable
val c = [1, 1, 2, 3].toSet()           // distinct, first-seen order, mutable
a.toList()                             // back to a List: mutable, iteration order
```

<!-- en: e01a39acf5 -->
### 集合運算

結果集合保持接收者的迭代順序。

| 呼叫 | 結果 |
|------|--------|
| `a.union(b)`, `a + b`, `a.plus(b)` | 任一集合中的所有元素；可以修改 |
| `a.intersection(b)` | 兩個集合共有的元素；可以修改 |
| `a.difference(b)`, `a - b`, `a.minus(b)` | 在 `a` 中而不在 `b` 中的元素；可以修改 |
| `a.symmetricDifference(b)` | 只在其中一個集合中的元素；可以修改 |
| `a.isSubsetOf(b)` | `a` 的每個元素都在 `b` 中時為 `true` |
| `a.isSupersetOf(b)` | `b` 的每個元素都在 `a` 中時為 `true` |
| `a.isDisjoint(b)` | 兩個集合沒有共同元素時為 `true` |
| `a.containsAll(b)` | `java.util.Set` 自己的方法；引數為 `null` 時拋出 `NullPointerException` |

<!-- en: ba79cbbc59 -->
### 函式式操作

```onion
a.map((x: Int) -> x * 2)               // Set of the distinct results; mutable
a.filter((x: Int) -> x > 1)            // Set of the accepted elements; mutable
a.count((x: Int) -> x > 1)             // how many elements are accepted
a.any((x: Int) -> x > 2)               // true if at least one is accepted
a.all((x: Int) -> x > 0)               // true if every one is accepted (true when empty)
a.find((x: Int) -> x > 2)              // the first accepted element, or null
a.forEach((x: Int) -> println(x))      // java.lang.Iterable's own method
```

`map` 和 `filter` 把結果收集到 `LinkedHashSet` 中，因此保持元素首次產生的順序。

---

<!-- en: 24a9b9c84c -->
## 下一步

- [語言規格](specification.md)：正式的語言規格
- [編譯器架構](compiler-architecture.md)：編譯器的內部結構
- [與 Java 互操作](../guide/java-interop.md)：使用 Java 函式庫
