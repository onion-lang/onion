<!-- en: 1e31a587ce -->
# 标准库

Onion 的标准库由内置的模块和接口组成，提供常用的功能。

<!-- en: f43d8bf1f8 -->
## 模块一览

| 领域 | 模块 |
|------|---------|
| **输入输出与系统** | `IO`（控制台）、`Files`（文件和路径）、`FileResource`（`file"…"` 字面量）、`Resources`（让 `file"…"`/`http"…"`/`re"…"` 字面量也能写成普通函数）、`System`、`Proc`（子进程）、`Args`（命令行）、`Cli`（自动命令行的运行时） |
| **网络** | `Http`（HTTP 客户端）、`HttpResource`（`http"…"` 字面量）、`Net`（TCP 套接字）、`Server`（HTTP 服务器）、`WebApi`（面向单页应用的带类型 JSON API）、`Sessions`（谁已登录）、`RateLimit`（某件事可以尝试多少次） |
| **数据存储** | `Db`（通过 JDBC 使用 SQL） |
| **归档** | `Archive`（zip、gzip） |
| **并发** | `Future`、`Concurrent`（线程池、重复执行、计数器、锁、通道） |
| **集合** | [集合的方法](#collection-methods)（map/filter/fold、chunked/windowed、sumBy/maxBy）、[`Iterable` 的方法](#iterable-methods)、[`Map` 的方法](#map-methods)、[`Set` 的方法](#set-methods)、`Range`（`a..b`/`a..<b` 字面量的类型）、`Pair`（两个各有类型的值） |
| **文本** | `Strings`（大小写、分割、填充、解析）、`Text`（折行/缩进/表格）、`Regex` |
| **数值** | [数值的方法](#number-methods)（`n.abs()`、`d.round(2)`）、`Math`、`OnionMath`（双曲函数、`clamp`、`hypot`）、`Stats`（总和/平均值/中位数/标准差）、`Format`（千位分隔、字节数、时长） |
| **数据格式** | `Json`、`Yaml`、`Toml`、`Xml`、`Csv`、`Config`（用点号路径读取配置） |
| **编码** | `Codec`（base64/hex/url）、`Hash`（md5/sha256/…） |
| **函数式** | `Option`、`Result`、`Future`、`Outcome` + `Defect`（读取外部数据） |
| **位置** | `Origin`（一个值来自原文的哪个位置） |
| **边界** | `Shape` + `Shapes`（文本 <-> 带类型的值）、`Scalars`、`Lossless` + `Residue`（建立在无损 shape 上、可以原样写回的 lens） |
| **日期与随机数** | `DateTime`、`Rand`（choice/shuffle/sample/uuid） |
| **测试与计时** | `Assert`, `Timing` |
| **日志** | `Log`（级别、时间、文本行或 JSON 行） |

大多数辅助函数不仅可以写成静态的 `Module::` 调用，也可以写成方法链：集合（`list.filter { ... }.map { ... }`、`m.mapValues { ... }`）、字符串（`"s".capitalize()`）、哈希和编码（`"pw".sha256()`、`"x".base64Encode()`）、文本排版（`text.wrap(40)`）、数值汇总（`nums.sum()`、`nums.average()`）以及数字格式化（`(1536L).bytes()`、`(21L).ordinal()`）。

<!-- en: 2bafa4604c -->
## IO 模块

控制台的输入和输出。

标准输入是管道或文件时，在任何 JDK 上都按 UTF-8 解码；Windows 控制台则按它自己的代码页解码（见[控制台编码](../getting-started/installation.md#console-encoding-windows)）。

<!-- en: 39ad26599b -->
### IO::println

向标准输出打印一行：

```onion
IO::println("Hello, World!")
IO::println("Value: " + value)
IO::println()                          // an empty line
```

<!-- en: 7369e3ff67 -->
### IO::print

打印但不换行：

```onion
IO::print("Enter name: ")
val name: String = IO::readln()
```

<!-- en: 25a8c9f1e5 -->
### IO::readln

读取用户输入的一行：

```onion
val name: String = IO::readln("What's your name? ")
IO::println("Hello, " + name)
```

`IO::input(prompt)` 是同一个操作的另一个名字，`readln(prompt)` 就是用它实现的：

```onion
val name: String = IO::input("What's your name? ")
```

<!-- en: 3b065dfa09 -->
### IO::readLine

从标准输入读取一行，到达输入末尾时返回 `null`。不带提示的 `IO::readln()` 是它的别名：

```onion
val line: String? = IO::readLine()
```

<!-- en: 2420f4df18 -->
### IO::readAll

把标准输入剩余的全部内容读成一个字符串：

```onion
val everything: String = IO::readAll()
```

<!-- en: 996f79017c -->
### 格式化输出

```onion
IO::printf("%s is %d\n", "age", 30)
val s: String = IO::format("%.2f", 3.14159)
```

<!-- en: 5370d55985 -->
### 错误输出（stderr）

```onion
IO::eprint("warning: ")
IO::eprintln("disk almost full")
IO::eprintf("failed after %d retries\n", 3)
```

<!-- en: fbb924f535 -->
### 类型安全的输入

读取一行并解析成指定的类型，输入无效时抛出异常。每个函数都有先打印提示的重载：

```onion
val age: Int = IO::readInt("Age: ")
val price: Long = IO::readLong("Price: ")
val ratio: Double = IO::readDouble("Ratio: ")
val ok: Boolean = IO::readBoolean("Continue? ")  // accepts true/yes/1, false/no/0
```

<!-- en: 11de23a8dc -->
### 安全的输入

与上面类型安全的读取函数相同，但输入无效或到达末尾时返回 `null`，而不是抛出异常：

```onion
val n: Int? = IO::tryReadInt("N: ")
val d: Double? = IO::tryReadDouble("D: ")
val l: Long? = IO::tryReadLong("L: ")
```

<!-- en: 07a1cb0ca9 -->
### 按行输入输出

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

<!-- en: 3ab4d7333a -->
## System 模块

通过 Java 的 `System` 类使用系统级的操作。

<!-- en: 22479f92d5 -->
### System::out

标准输出流：

```onion
System::out.println("Direct system output")
System::out.print("No newline")
```

<!-- en: 0382e99349 -->
### System::in

标准输入流：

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

取得当前时间（毫秒）：

```onion
val time: Long = System::currentTimeMillis()
IO::println("Current time: " + time)
```

<!-- en: 0aec2e9e43 -->
### System::getProperty

取得系统属性：

```onion
val os: String = System::getProperty("os.name")
val user: String = System::getProperty("user.name")
val home: String = System::getProperty("user.home")
```

<!-- en: 9be5228b6f -->
### System::exit

退出程序：

```onion
System::exit(0)  // Success
System::exit(1)  // Error
```

<!-- en: 3574ea9dc5 -->
## Math 模块

通过 Java 的 `Math` 类进行数学运算。

<!-- en: b89dd99611 -->
### Math::random

生成 0.0 到 1.0 之间的随机数：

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

绝对值：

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

取整函数：

```onion
val floor: Double = Math::floor(3.7)  // 3.0
val ceil: Double = Math::ceil(3.2)    // 4.0
val round: Long = Math::round(3.5)    // 4
```

<!-- en: 6efee13ef6 -->
### Math::sin / Math::cos / Math::tan

三角函数（弧度）：

```onion
val sine: Double = Math::sin(Math::PI / 2)    // 1.0
val cosine: Double = Math::cos(0.0)           // 1.0
val tangent: Double = Math::tan(Math::PI / 4) // 1.0
```

<!-- en: 8c5fb05fb7 -->
### Math 的常量

```onion
val pi: Double = Math::PI       // 3.14159...
val e: Double = Math::E         // 2.71828...
```

<!-- en: 4512678e15 -->
## 数值的方法 {: #number-methods }

`Int`、`Long` 和 `Double` 把常用的算术运算提供为方法，因此可以写成方法链。

```onion
(-3).abs()              // 3
10.max(3)               // 10, also min
120.clamp(0, 100)       // 100, the nearest value of the range
2.pow(10)               // 1024, an Int
255.toRadix(16)         // "ff"
2.345.round(2)          // 2.35, a half away from zero
2.5.round()             // 3, a Long
2.0.sqrt()              // 1.4142135623730951, also floor, ceil, pow
2.9.toInt()             // 2, also toLong, toDouble
```

- `Int` 或 `Long` 的 `abs` 和 `pow` 在结果放不下时抛出 `ArithmeticException`。
- 两种类型之间的 `min` 和 `max` 返回较宽的类型：`5.max(2.5)` 是 `Double`。
- `-3.abs()` 等于 `-(3.abs())`。请给负数字面量加上括号。
- `toInt` 和 `toLong` 去掉小数部分，类型放不下该值时抛出 `ArithmeticException`。`(n as Int)` 从不抛出异常：它返回最接近的值或回绕后的值。
- 处理金额请使用 `BigDecimal`：`round(2)` 得到的仍然是二进制的 `Double`。

<!-- en: dc00fb8fd5 -->
## OnionMath 模块

与 JDK 的 `Math` 不同的 `onion.*` 数值模块，提供双曲函数、安全的取整和范围限制，以及随机的 `Double`。要得到某个范围内的随机 `Int`，请使用 `Rand::nextInt(min, max)`。它与标准库的其他部分一样默认导入，无需显式导入。

<!-- en: c582da3262 -->
### OnionMath::sin / OnionMath::cos / OnionMath::tan / OnionMath::asin / OnionMath::acos / OnionMath::atan / OnionMath::atan2

三角函数和反三角函数（弧度）：

```onion
val sine: Double = OnionMath::sin(OnionMath::PI / 2)     // 1.0
val angle: Double = OnionMath::atan2(1.0, 1.0)           // pi/4
```

<!-- en: ffb5ceb401 -->
### OnionMath::sinh / OnionMath::cosh / OnionMath::tanh

双曲函数：

```onion
val h: Double = OnionMath::sinh(1.0)
```

<!-- en: 535e2ac67c -->
### OnionMath::exp / OnionMath::log / OnionMath::log10

指数和对数：

```onion
val e2: Double = OnionMath::exp(1.0)     // e
val l: Double = OnionMath::log(OnionMath::E)   // 1.0
val l10: Double = OnionMath::log10(100.0)      // 2.0
```

<!-- en: 5daa5fdadd -->
### OnionMath::pow / OnionMath::sqrt / OnionMath::cbrt

乘方和开方：

```onion
val cube: Double = OnionMath::pow(2.0, 3.0)  // 8.0
val root: Double = OnionMath::sqrt(16.0)     // 4.0
val croot: Double = OnionMath::cbrt(27.0)    // 3.0
```

<!-- en: 823bd1e65e -->
### OnionMath::abs / OnionMath::absFloat / OnionMath::absInt / OnionMath::absLong

各基本类型的绝对值：

```onion
val a1: Double = OnionMath::abs(-3.14)
val a2: Int = OnionMath::absInt(-10)      // 10
val a3: Long = OnionMath::absLong(-10L)   // 10
```

<!-- en: 49afda629a -->
### OnionMath::min / OnionMath::minInt / OnionMath::minLong / OnionMath::max / OnionMath::maxInt / OnionMath::maxLong

各基本类型的最小值和最大值：

```onion
val lo: Int = OnionMath::minInt(10, 20)   // 10
val hi: Int = OnionMath::maxInt(10, 20)   // 20
```

<!-- en: b06231bf12 -->
### OnionMath::floor / OnionMath::ceil / OnionMath::round / OnionMath::roundFloat

取整函数：

```onion
val f: Double = OnionMath::floor(3.7)     // 3.0
val c: Double = OnionMath::ceil(3.2)      // 4.0
val r: Long = OnionMath::round(3.5)       // 4
val rf: Int = OnionMath::roundFloat(3.5f) // 4
```

<!-- en: 688d0a61ab -->
### OnionMath::random

随机的 `Double`，效果检查器把它记为 `Rand` 效果。要得到某个范围内的随机 `Int`，请使用下面的 `Rand::nextInt(min, max)`，它的 `max` 不包含在内。

```onion
val r: Double = OnionMath::random()          // [0.0, 1.0)
val n: Int = Rand::nextInt(1, 11)            // 1 to 10
```

<!-- en: 09882c8a58 -->
### OnionMath::signum / OnionMath::signumFloat

数的符号（`-1.0`、`0.0` 或 `1.0`）：

```onion
val s: Double = OnionMath::signum(-5.0)   // -1.0
```

<!-- en: d6ff0e3f1b -->
### OnionMath::toRadians / OnionMath::toDegrees

角度单位换算：

```onion
val rad: Double = OnionMath::toRadians(180.0)  // pi
val deg: Double = OnionMath::toDegrees(OnionMath::PI)  // 180.0
```

<!-- en: e6af130688 -->
### OnionMath::clamp / OnionMath::clampInt

把值限制在一个范围内：

```onion
val c1: Double = OnionMath::clamp(15.0, 0.0, 10.0)  // 10.0
val c2: Int = OnionMath::clampInt(-5, 0, 10)        // 0
```

上下界颠倒（`min > max`）时抛出 `IllegalArgumentException`。

<!-- en: deff618c53 -->
### OnionMath::hypot

斜边长度，中间过程不会上溢或下溢：

```onion
val h: Double = OnionMath::hypot(3.0, 4.0)  // 5.0
```

<!-- en: 7281490c57 -->
### OnionMath 的常量

```onion
val pi: Double = OnionMath::PI  // 3.14159...
val e: Double = OnionMath::E    // 2.71828...
```

<!-- en: 2902c252b1 todo -->
## Origin

Where a value came from, in the text it was read out of — the runtime counterpart to the compiler's own source locations. A parser that knows it failed on line 12 can say so, instead of returning a bare `null`.

`source` is free-form: a file path, a URL, `"<stdin>"`, `"<literal>"`. Line and column are 1-based. A column of `0` means the position is known only to the line, which is what a line-oriented parser can honestly report.

```onion
import { onion.Origin; }

val o = Origin::at("access.log", 12, 5)
println(o.describe())          // access.log:12:5

val lineOnly = Origin::atLine("data.json", 4)
println(lineOnly.describe())   // data.json:4
println(lineOnly.hasColumn())  // false
```

<!-- en: b882656f32 todo -->
### Origin::at / Origin::atLine / Origin::spanning

`at(source, line, column)` spans a single character; `atLine(source, line)` records a line with no column; `spanning(source, line, column, span)` covers `span` characters.

<!-- en: 3380ebb6b3 todo -->
### origin.onLine / origin.inSource

Parsing a document line by line means each sub-parse reports positions relative to its own line. `onLine` lifts one back into the whole document; `inSource` retargets it.

```onion
Origin::at("log.txt", 1, 3).onLine(40).describe()   // log.txt:40:3
```

<!-- en: c4a7bd078d todo -->
### origin.describe

`file:line:column`, or `file:line` when only the line is known — the form every compiler and editor already knows how to parse. `toString` returns the same.

<!-- en: 5cbb1dbc18 -->
## Pair

`onion.Pair[A, B]` 是由两个值组成的记录，每个值有自己的类型：`record Pair[A, B](first: A, second: B)`。`xs.zip(ys)` 返回它的列表。

```onion
def minMax(xs: List[Int]): Pair[Int, Int] = new Pair(xs.min(), xs.max())

val (low, high) = minMax([3, 1, 2])
println(high - low)                              // 2

foreach (name, age) in ["Ann", "Bob"].zip([30, 25]) {
  println(name + " " + (age + 1))                // Ann 31, Bob 26
}
```

如果两个值各有含义，请声明一个记录，为它们命名。

<!-- en: 9db94cb914 todo -->
## Outcome and Defect

The result of reading external data: either a value, or **every** reason it could not be read. `Defect` is one thing that was wrong; `Outcome[T]` is a value or a list of them. `isOk()`/`isBad()` say which case it is.

A `Defect` answers three questions a caller actually has — where in the text (`origin`, which may be absent), where in the value (`path`), and what was expected against what was found. `hasOrigin()` says whether a position is known at all, before `origin()` is read.

```onion
import { onion.Outcome; onion.Defect; onion.Origin; }

val d = Defect::at(Origin::atLine("config.json", 4), "port", "Int", "\"http\"")
println(d.describe())     // config.json:4: port: expected Int, found "http"
println(d.hasOrigin())    // true -- it knows where in config.json

val missing = Defect::of("name", "String", "absent")
println(missing.describe())     // name: expected String, found absent
println(missing.hasOrigin())    // false -- a missing key has no position to point at
```

<!-- en: a36b02bfc6 todo -->
### Why not Result?

Because of `zip`. `Result` is monadic: `bind` short-circuits, so the first bad field hides the rest. A record with three malformed fields should report three defects in one pass.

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

`bind` still short-circuits, because it must — the second computation may depend on the first's value. Both are available, and `do[Outcome]` uses `bind`.

<!-- en: 08e88dbb0d todo -->
### Reading many values

`all` is all-or-nothing and accumulates every defect. When a partial result is still worth having — a log file where the good lines matter — `values` and `defects` keep both.

```onion
val os: List[Outcome[JInteger]] =
  [Outcome::ok(1), Outcome::bad(Defect::of("a", "Int", "x")), Outcome::ok(3)]

println(Outcome::values(os).size)    // 2
println(Outcome::defects(os).size)   // 1
println(Outcome::all(os).isOk())     // false
```

<!-- en: aeb6d47b07 todo -->
### Positioning a nested or per-line read

`under` prefixes every defect's path; `onLine` lifts positions reported relative to one line back into the whole document.

```onion
o.under("address")     // "city" becomes "address.city"
o.onLine(40)           // a defect at line 1 of a fragment becomes line 40 of the file
```

<!-- en: 1799bb1174 todo -->
## Shape

A partial, potentially bidirectional correspondence between external text and a typed value. `Shape[T]` reads text into a `T` and — when the correspondence is invertible — renders one back.

```onion
import { onion.Shape; onion.Shapes; onion.Outcome; }

val r = pointShape.parse("3,4")
if r.isOk() { println(r.get()) }
println(pointShape.print(pt))
```

<!-- en: 13bc7d3630 todo -->
### Two laws, deliberately kept apart

```
L1  round-trip      parse(print(v)) == Ok(v)     guaranteed wherever print exists
L2  normalization   print(parse(t)) == t         false in general
```

L2 fails for ordinary reasons — `"007"` is a perfectly good `Int` that prints back as `"7"`. A shape satisfying L2 as well is *lossless*, which is rare and is what a lens needs. Most shapes are L1-only, and saying which is the difference between a reversible language and one that claims to be.

<!-- en: 9ff4141b6b todo -->
### canPrint

Not every shape can render. A regex with a `\s+` separator has no unique rendering, so the shape is read-only and `canPrint()` says so before `print` is called — rather than the method silently not existing.

<!-- en: 11eab25cc6 todo -->
### printable

`printable(v)` says whether a value is one the shape can print and read back. The round-trip L1 holds on this domain, not on every value of `T`: a fixed-width shape cannot print a name longer than its column. The default admits every value; override it to state a narrower domain. The build samples values and checks `parse(print(v)) == Ok(v)` for each one `printable` admits; a value that does not come back is **E0114**.

<!-- en: 8acdae80fc todo -->
### describe

`describe()` names what a shape reads, for use in diagnostics — `re"\d+-\d+"` for a regex shape, for instance. It is what an `UnsupportedOperationException` from `print` or `printLossless` quotes to say *which* shape refused, since "this shape is not invertible" is useless on its own.

<!-- en: fd5971dd59 todo -->
### Component failures accumulate

Reading two `Int` components out of `"abc,def"` reports **two** defects, not the first one. That is what `Outcome`'s accumulating `zip` is for.

<!-- en: f11ebf51f7 todo -->
### Lossless shapes and lenses

A shape that also satisfies L2 is *lossless* — `isLossless()` says so, and `parseLossless(text[, origin])` reads a `Lossless[T]` instead of a plain `T`: the value plus the `Residue` of everything around it (comments, spacing, key order, original value spellings). `printLossless(value, residue)` renders back through that residue — unchanged parts reproduce byte for byte, and only deliberately changed values re-render. `Residue` is opaque; hand it back only to the shape that produced it.

`file(p).readLossless(shape)` gives the shape the text without a leading byte order mark (BOM), as `read(shape)` does. `render()` puts the mark back, so the round trip stays byte for byte for every lossless shape, yours included.

`Lossless[T]` is the lens itself: `value()`/`residue()` read the pair, `withValue(v)` swaps the value while keeping the residue, and `edit { v -> ... }` focuses an update. `render()` reassembles the text:

```onion
val r   = file"app.conf".readLossless(configShape).get()
val out = r.edit { v -> v.copy(port = 9090) }.render()
// diff app.conf out  ->  one changed line
```

`Shapes::regex` and `Shapes::json` build the shapes behind `shape name = re"..."` / `shape name = json`, and `Shapes::config` and `Shapes::yaml` build the lossless shapes behind `shape name = config` / `shape name = yaml` -- all four for when you want the `Shape[T]` value directly instead of the sugar.

A `config` text has one `key = value` a line:

- The first `=` splits the line. Spacing around it is free, and a blank line is ignored.
- A line that starts with `#` is a comment. There is no comment after a value: `host = a.com  # main` reads `host` as `"a.com  # main"`.
- A value is trimmed. Double quotes keep the spaces: `name = "  padded  "`. Inside them only `\"` and `\\` are escapes, so `\n` stays two characters.
- `print` puts quotes around a text only when it is padded or starts with `"`.
- A quoted value with no closing `"`, or with a bare `"` inside, is a `Defect`.

<!-- en: c3d6aab479 todo -->
### Structured JSON and JSON Schema

A json shape's components may also be an enum, a `java.time` value, `BigDecimal`, `BigInteger`, `UUID`, `URI`, a nested record that declares a json shape, `List[T]` and `Map[String, T]` of these, and `T?` of any of these (the key may be absent or `null`); a defect inside a structure carries its path (`actions[2].owner`). `Shapes::json(names, tags, nested, build, explode)` is the overload behind that: the tags take `List[K]`, `Map[K]`, `Nested`, a trailing `?` and, for a component with a default, a trailing `=` (see `Shapes::isMissing(part)`), and `nested` holds a `Function0` returning the nested shape for each `Nested` component (`null` for the others). `Shapes::ofClass(type)` is that shape for a class: the one it declares, or a built-in one for an enum, a date and the like.

`hasJsonSchema()` answers whether a shape can describe what it reads as a JSON Schema — true only for a json shape. `jsonSchema()` returns that schema as JSON text: an `object` with one property per component, `required` listing every non-nullable one without a default, and `additionalProperties: false`, recursing into arrays and nested objects — the form an LLM's structured-output mode takes:

```onion
val schema = Json::parse(summaryShape.jsonSchema())   // embed in a request body
```

Any other shape's `jsonSchema()` throws `UnsupportedOperationException`, as does a recursive record's, which has no finite inline schema.

`describe(component, text)` returns a shape whose JSON Schema carries `text` as `component`'s `"description"`; parsing, printing and every other component are unchanged, and calls chain (`s.describe("owner", "...").describe("task", "...")`). It throws the same `UnsupportedOperationException` as `jsonSchema()` when `hasJsonSchema()` is false, and `IllegalArgumentException` for a component the shape does not have (RFC #1960, option 3).

<!-- en: c960135633 todo -->
### Combinators

- `eachLine(text[, origin])` — one `Outcome[T]` per line, keeping both the lines that read and the defects of the ones that didn't (`Outcome::values`/`Outcome::defects` split them apart). Use this over `lines()` when a partial result is meaningful, as in a log file where most lines parse.
- `lines()` — a `Shape[List[T]]` reading one value per line, all or nothing.
- `sepBy(separator)` — a `Shape[List[T]]` split on a literal separator, all or nothing.
- `list()` — a `Shape[List[T]]` over a JSON array, for a JSON shape only.
- `xmap(forward, backward)` — transports a shape along an isomorphism; both directions are required so `print` isn't silently destroyed.
- `orElse(other)` — this shape, or `other` when it doesn't read; reports both shapes' defects when neither does. Prints with this shape.

<!-- en: 97d4cc3915 todo -->
## Scalars Module

Strict scalar parsing for boundary derivations, used by `record ... from re"..."`/`shape` generated code (and callable directly) wherever the JDK's own parser is too lenient to serve as one.

<!-- en: 61ef91f83b todo -->
### Why not `Boolean::parseBoolean`?

Every `java.lang.X.parseX` rejects malformed input by throwing — except `Boolean::parseBoolean`, which maps everything that isn't `"true"` to `false`. That is the one failure mode a parser must never have: `"maybe"`, `"yes"` and `"1"` would all silently become `false` with nothing to indicate the data was wrong.

```onion
Scalars::toBoolean("TRUE")     // true
Scalars::toBoolean("false")    // false
Scalars::toBoolean("yes")      // throws IllegalArgumentException
Scalars::isBoolean("yes")      // false -- check before you call toBoolean
```

`toBoolean` throws `IllegalArgumentException`, the supertype of the `NumberFormatException` the numeric parsers throw, so a derivation catches both the same way.

<!-- en: 09dd7f2719 todo -->
### Scalars::read

Reads `text` as the scalar kind named by `tag` (one of `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`), reporting a positioned `Defect` rather than throwing.

```onion
import { onion.Scalars; onion.Outcome; }

val port: Outcome[Object] = Scalars::read("Int", "8080", null, "port")
println(port.get())                                    // 8080

val bad: Outcome[Object] = Scalars::read("Int", "http", null, "port")
println(bad.defects().get(0).describe())                // port: expected Int, found http
```

`origin` (an `Origin` or `null`) positions the defect in the source text; `path` names where in the value being built this field belongs.

<!-- en: d617987b85 todo -->
### Scalars::coerce

Coerces an already-parsed document value (from `Json`/`Yaml`/...) to the scalar kind named by `tag`. Unlike `read`, the value arrives typed — a JSON number is already a `Number`, so this narrows rather than parses; a value of the wrong shape entirely (a string where an `Int` was required) is a defect, not a silent `null`.

```onion
Scalars::coerce("Int", 8080, null, "port")        // Outcome::ok(8080)
Scalars::coerce("Int", "8080", null, "port")      // Outcome::ok(8080) -- numeric string still parses
Scalars::coerce("Int", [1, 2], null, "port")      // a defect: expected Int, found an array
```

Both `read` and `coerce` speak the same tag vocabulary as the compiler's own scalar conversion table, so a `shape`/`from re"..."` derivation and hand-written code using `Scalars` directly report defects the same way.

<!-- en: fb4e7c0cc6 todo -->
### Scalars::isStrictDecimal and Scalars::integral

The two checks `read` and `coerce` are built on.

```onion
Scalars::isStrictDecimal("1.5e3")   // true: sign, digits, fraction, exponent
Scalars::isStrictDecimal("NaN")     // false, like "Infinity", "1.5f" and "0x1p3"
Scalars::integral(42, 0L, 255L)     // 42
Scalars::integral(42.5, 0L, 255L)   // null: not a whole number
Scalars::integral(300, 0L, 255L)    // null: outside the range
```

- `isStrictDecimal(text)`: true for a plain decimal or scientific-notation number. `null` is false.
- `integral(n, min, max)`: `n` as a `Long` when it is a whole number within `[min, max]`, else `null`. A number never wraps or truncates into a different one.

<!-- en: 799dd66e80 todo -->
## Function Interfaces

Built-in function types for lambdas and closures. Write them as arrows: `Int -> Int`, `(Int, Int) -> Int`, `() -> Int`, and `(Int -> Int)?` for a nullable one. They are the interfaces `onion.Function0` to `Function10` that Java sees. You can call a value with `f(args)` as a shorthand for `f.call(args)`.

<!-- en: 4f105d636d todo -->
### Function0

Function with no parameters:

```onion
val func: () -> Int = () -> { return 42; }
val result: Int = func()
```

<!-- en: c262a3065c todo -->
### Function1

Function with one parameter:

```onion
val double: Int -> Int = (x: Int) -> { return x * 2; }
val result: Int = double(5)
```

<!-- en: cfe8a39d0b todo -->
### Function2

Function with two parameters:

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val result: Int = add(3, 7)
```

<!-- en: ca6227d2c9 todo -->
### Function3 through Function10

Functions with 3 to 10 parameters follow the same pattern.

<!-- en: 2ca7db7426 todo -->
## Wrapper Classes

Java wrapper classes for primitives (accessed with `J` prefix in some contexts).

<!-- en: 59ee7071bd todo -->
### JInteger

Integer operations:

```onion
val i: Int = JInteger::parseInt("42")
val s: String = JInteger::toString(42)
val max: Int = JInteger::MAX_VALUE
val min: Int = JInteger::MIN_VALUE
```

<!-- en: 2b119dbffa todo -->
### JLong

Long operations:

```onion
val l: Long = JLong::parseLong("1234567890")
val s: String = JLong::toString(1234567890L)
```

<!-- en: 0ac454b1e9 todo -->
### JDouble

Double operations:

```onion
val d: Double = JDouble::parseDouble("3.14")
val s: String = JDouble::toString(3.14)
```

<!-- en: 99c111638e todo -->
### JBoolean

Boolean operations:

```onion
val b: Boolean = JBoolean::parseBoolean("true")
val s: String = JBoolean::toString(true)
```

<!-- en: 019b45d330 todo -->
## Common Java Classes

Frequently used Java standard library classes.

<!-- en: cd55abbab6 todo -->
### String

String operations (automatically available):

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

<!-- en: d88112b478 todo -->
### StringBuilder

Efficient string building:

```onion
import { java.lang.StringBuilder; }

val builder: StringBuilder = new StringBuilder()
builder.append("Hello")
builder.append(" ")
builder.append("World")
val result: String = builder.toString()
```

<!-- en: 58f7c59c99 todo -->
### ArrayList

Dynamic arrays:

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

<!-- en: 7a23a7504c todo -->
### HashMap

Key-value maps:

```onion
import { java.util.HashMap; }

val map: HashMap[String, String] = new HashMap[String, String]
map.put("key1", "value1")
map.put("key2", "value2")
val value: Object = map.get("key1")
val has: Boolean = map.containsKey("key1")
val size: Int = map.size()
```

<!-- en: f4f635fdd3 todo -->
### File

File operations:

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

<!-- en: 327916afe8 todo -->
### BufferedReader

Reading text:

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

<!-- en: 4ececc4c8f todo -->
### BufferedWriter

Writing text:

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

区间字面量 `a..b`（含末尾）和 `a..<b`（不含末尾）背后的运行时类型，即 `onion.Range`。它是 `Iterable[Int]`，所以可以直接用在 `foreach` 中，也能使用 [`Iterable` 的方法](#iterable-methods)。它自己还有几个成员：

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

<!-- en: cd2c65da63 -->
## Iterable 的方法

每个 `Iterable` 都有的方法：区间、`Deque`、`m.values()`、`List`、`Set`。它们在 prelude 中用 Onion 写成，无需导入。接收者不能是 `null`。它们取代了 `onion.Iterables` 类，见[迁移到 1.0](../migration/pre-1.0.md)。

```onion
val r = 1..5
r.toList()                                  // [1, 2, 3, 4, 5]; a new mutable List
r.map((x: Int) -> x * 2)                    // [2, 4, 6, 8, 10]; a new mutable List
r.filter((x: Int) -> x % 2 == 0)            // [2, 4]; a new mutable List
r.foldl(0, (acc: Int, x: Int) -> acc + x)   // 15; the start value when there are no elements
r.exists((x: Int) -> x > 4)                 // true if at least one element is accepted
r.forAll((x: Int) -> x > 0)                 // true if every element is accepted (true when empty)
```

- `foldl` 从左到右进行：`f(f(f(init, x1), x2), x3)`。
- `exists` 和 `forAll` 遇到能决定结果的第一个元素就停止。
- 在 `filter`、`exists` 和 `forAll` 中，返回 `null` 的谓词算作 `false`。
- 也可以使用尾随 lambda：`r.map { x -> x * 2 }`、`r.foldl(0) { acc, x -> acc + x }`。

<!-- en: a54bf51daa -->
### 分组、排序及其他

它们的作用与 `List` 的同名方法相同。接收者保持不变。

```onion
val r = 1..5
r.groupBy(x -> x % 2)                               // {1=[1, 3, 5], 0=[2, 4]}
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
r.zip(["a", "b"]).size                              // 2 pairs: Pair(1, a), Pair(2, b)
r.zip(["a", "b"], (n, s) -> s + n)                  // [a1, b2]
r.withIndex()                                       // {0=1, 1=2, ...}
r.mapIndexed((i, x) -> i * x)                       // [0, 2, 6, 12, 20]
r.forEachIndexed((i, x) -> println(i + ": " + x))
r.indexOfFirst(x -> x > 3)                          // 3
r.reverse()                                         // [5, 4, 3, 2, 1]
r.distinct()                                        // [1, 2, 3, 4, 5]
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

`maxBy`、`minBy`、`find`、`first`、`last` 和 `reduce` 在这里返回 `T?`：没有这样的元素时为 null。`take`、`takeWhile` 和 `first` 只读取必要的部分。

具有自然顺序的元素可以排序，数值可以求平均值。没有元素时，`min` 和 `max` 抛出 `NoSuchElementException`，`average` 为 `0.0`：

```onion
val r = 1..5
r.sorted()              // [1, 2, 3, 4, 5]
r.sortedDescending()    // [5, 4, 3, 2, 1]
r.min()                 // 1
r.max()                 // 5
r.minOrNull()           // 1
r.maxOrNull()           // 5
r.average()             // 3.0
```

<!-- en: 649832d2be -->
### List 或 Set 上的 `map`、`filter` 和 `toList`

`List` 和 `Set` 有自己的 `map`、`filter` 或 `toList`。调用的是哪一个，取决于接收者声明的类型：

| 声明的类型 | `map`, `filter` | `toList` |
|---------------|-----------------|----------|
| `Set`、`HashSet`、`TreeSet` 或其他 Set 类 | 新的 `Set` | 新的 `List` |
| 其他所有类型：`List`、`ArrayList`、`Range`、`ArrayDeque`、`Iterable` 等 | 新的 `List` | 新的 `List` |

<!-- en: e20263a5ab -->
### 集合的方法返回可以修改的新集合

在值上调用的所有集合方法都是如此：`xs.take(2)`、`m.keys()`、`s.union(t)`。接收者从不改变。嵌套的结果（`groupBy`、`partition`、`zip`、`chunked`）也是新的，并且可以修改。

```onion
val xs: List[Int] = [1, 2, 3]
val ys = xs.map { x -> x * 2 }
ys.add(8)                           // ys is [2, 4, 6, 8]; xs is unchanged
```

- **Java 自己的不可变工厂是例外。** 它们返回的集合不能修改。
- **需要只读的结果时，**请包装它：`java.util.Collections::unmodifiableList(xs.take(2))`。

`exists`、`forAll` 和 `foldl` 对所有接收者都相同。

<!-- en: d371f72d27 -->
### `fold`、`reduce` 和 `foldl` 从你给的值开始

`xs.fold(init, f)`、`xs.reduce(init, f)` 和 `foldl` 的结果是初始值，或者 `f` 返回的值。初始值是非 null 的基本类型，并且 lambda 只返回基本类型时，结果不会是 null，把它赋给 `Int` 不会出现 `[W0015]`：

```onion
val total: Int = xs.fold(0) { a, b -> a + b }        // no warning
val t: Int = keys.fold(0) { a, k -> m.get(k) }      // [W0015]: Map.get can return null
```

返回 `null` 的 lambda 仍会得到 `[W0012]`，可为 null 的初始值（`Int?`）仍是 `E0070`。lambda 返回 `m.get(k)` 之类的 Java 值时、函数值不是 lambda 时，以及使用 `Objects::requireNonNullElse` 等其他泛型静态方法时，`[W0015]` 仍会出现。

<!-- en: d9ec230867 -->
### 对 List 排序

```onion
val xs: List[Int] = [3, 1, 2]
xs.sort()                             // [1, 2, 3]; a new mutable List, xs is unchanged
xs.sort((a, b) -> b - a)              // xs is now [3, 2, 1]: java.util.List's own method, in place
val ys = xs.sort((a, b) -> a - b)     // [E0000]: that method returns void
```

- `xs.sort()` 使用元素的自然顺序。元素必须是 `Comparable`：`[new Object()].sort()` 是编译错误。
- 要按某个键得到排序后的副本，请使用 `xs.sortedBy { x -> key }`。

<!-- en: 6106aa0628 -->
## Option 模块

由 `onion.Option` 提供。

- `Option::some(value)` / `Option::none()` / `Option::of(value)`
- `opt.isDefined()` / `opt.isEmpty()` / `opt.get()`：`get()` 对 `None` 抛出 `NoSuchElementException`
- `opt.getOrElse(defaultValue)` / `opt.orElseGet(() -> default)` / `opt.orNull()`
- `opt.orElseThrow()` / `opt.orElseThrow(() -> customException)`
- `opt.orElse(otherOption)`
- `opt.map(f)` / `opt.flatMap(f)` / `opt.filter(predicate)` / `opt.forEach(action)`
- `opt.contains(value)` / `opt.exists(predicate)`
- `opt.fold(() -> ifEmpty, v -> ifPresent)`：归结为一个值
- `opt.toList()`：没有元素或只有一个元素的列表

<!-- en: b644eb2294 -->
## Result 模块

由 `onion.Result` 提供。

- `Result::ok(value)` / `Result::err(error)`
- `Result::ofNullable(value, errorIfNull)` / `Result::trying(operation)`
- `res.isOk()` / `res.isErr()` / `res.get()` / `res.getError()`：`get()` 对 `Err` 抛出异常，`getError()` 对 `Ok` 抛出异常
- `res.map(f)` / `res.mapError(f)` / `res.flatMap(f)` / `res.toOption()`
- `res.getOrElse(default)` / `res.orElseGet(() -> default)` / `res.orNull()`
- `res.getOrThrow()` / `res.getOrThrow(e -> customException)`：抛出其中的错误（不是 `Throwable` 时会先包装），或者抛出映射后的异常
- `res.forEach(action)` / `res.forEachError(action)`
- `res.fold(e -> ifErr, v -> ifOk)`：归结为一个值
- `res.recover(e -> value)` / `res.recoverWith(e -> otherResult)`：从 `Err` 恢复
- `res.exists(predicate)` / `res.toList()`
- 按情形匹配：`case o: Result.Ok` / `case e: Result.Err`，然后用 `o.value()` / `e.error()` 取值，类型实参与被匹配的值相同。包含这两个 case 的 `match` 就是穷尽的（见[匹配嵌套的 Java 类型](../guide/control-flow.md#matching-nested-java-types)）。`Option.Some`/`Option.None` 和 `Outcome.Ok`/`Outcome.Bad` 的匹配方式相同。

<!-- en: fd906bcfc4 -->
## Future 模块

由 `onion.Future` 提供，表示异步计算。

<!-- en: 53885aa99e -->
### 创建 Future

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

延迟为零或负数时立即完成，因此即使期限已过，`Future::delay(deadline - Timing::millis())` 也是安全的。

**在 Java 21 或更高版本上，`Future::async` 的每个任务都有一个虚拟线程。** 可以有数万个任务同时等待，任务也可以 `await` 由它启动的其他任务。

- 在 Java 21 之前，任务共用线程，每个核心一个。在这种环境中，请减少互相等待的任务，或者使用 `Concurrent::pool`。
- `ONION_JAVA_OPTS=-Donion.future.virtualThreads=false` 会恢复使用共用线程。
- 在任何版本上，`Future::delay` 等待时都不占用线程。

<!-- en: b949229f49 -->
### 变换方法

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
### 错误处理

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
### 回调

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

<!-- en: aa8c88ab94 -->
### 查询状态

```onion
f.isCompleted()  // true if done (success or failure)
f.isSuccess()    // true if completed successfully
f.isFailure()    // true if completed with error
```

这些方法是**非阻塞的**，报告的是 future *当前*的状态。因此，仍在运行的 future 的 `isSuccess()` 和 `isFailure()` 都是 `false`。要等待结果，请使用 `await()`/`getOrElse()`（或 `onSuccess`/`onFailure`/`recover`），不要轮询 `isFailure()`。

<!-- en: 26d48025a3 -->
### 组合多个 Future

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
Future::first(f1, f2, f3)
```

<!-- en: 1458b55daf -->
### 转换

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
### 对 do 记法的支持

Future 可以与 do 记法一起使用，按顺序组合异步操作：

```onion
val result: Future[Int] = do[Future] {
  x <- Future::async { fetchA() }
  y <- Future::async { fetchB(x) }
  yield x + y
}
```

<!-- en: 9a0e5bb037 -->
## Rand 模块

生成随机数的工具，由 `onion.Rand` 提供。

<!-- en: fd0b8e8a06 -->
### Rand::nextInt / nextLong / nextDouble / nextBoolean

生成随机数：

```onion
val randomInt: Int = Rand::nextInt()            // Random Int
val randomLong: Long = Rand::nextLong()         // Random Long
val randomDouble: Double = Rand::nextDouble()   // 0.0 to 1.0
val randomBool: Boolean = Rand::nextBoolean()   // Random Boolean
```

<!-- en: 260ca54a1c -->
### Rand::nextInt（指定范围）

生成某个范围内的随机整数：

```onion
val dice: Int = Rand::nextInt(6) + 1      // 1 to 6
val percent: Int = Rand::nextInt(100)     // 0 to 99
val d20: Int = Rand::nextInt(1, 21)       // 1 to 20 (min, exclusive max)
```

`max` 不包含在内，与 `a..<b`、Java 的 `ThreadLocalRandom` 和 Kotlin 的 `Random.nextInt(from, until)` 相同。因此 `Rand::nextInt(0, xs.size)` 是 `xs` 的有效下标。`OnionMath` 中 `max` 包含在内的 `randomInt` 已被移除（见 `docs/migration/pre-1.0.md`）。

<!-- en: 5ccd910845 -->
### Rand::nextLong（指定范围）

生成某个范围内的随机 Long：

```onion
val bigId: Long = Rand::nextLong(1000000L)   // 0 to 999999
```

<!-- en: 5ef452e222 -->
### Rand::nextDouble（指定范围）

```onion
val small: Double = Rand::nextDouble(10.0)         // 0.0 to 10.0
val ranged: Double = Rand::nextDouble(1.0, 2.0)    // 1.0 to 2.0
```

<!-- en: d933328eb5 -->
### Rand::choice

从列表中随机选一个元素：

```onion
val colors: List[String] = ["red", "green", "blue"]
val picked: String = Rand::choice(colors)
```

<!-- en: ad08dd44ae -->
### Rand::shuffle

返回打乱顺序的列表副本：

```onion
val cards: List[String] = ["A", "B", "C", "D"]
val shuffled: List[String] = Rand::shuffle(cards)
```

<!-- en: f6c4bafab7 -->
### Rand::sample

从列表中不放回地随机选出 `n` 个不同的元素：

```onion
val deck: List[String] = ["A", "B", "C", "D", "E"]
val hand: List[String] = Rand::sample(deck, 3)   // 3 distinct cards
```

<!-- en: 125e1f55e5 -->
### Rand::uuid

生成随机的 UUID 字符串：

```onion
val id: String = Rand::uuid()   // e.g. "3fa85f64-5717-4562-b3fc-2c963f66afa6"
```

<!-- en: 439935e02b -->
### Rand::token

生成无人能猜到的密文，用于重置链接或 API 密钥：

```onion
val token: String = Rand::token()      // 43 characters, safe in a URL; 256 random bits
val short: String = Rand::token(16)    // from 16 random bytes, the least it accepts
```

<!-- en: a84aa96b84 -->
## Assert 模块

测试用的断言，由 `onion.Assert` 提供。失败时抛出 `AssertionError`。

<!-- en: 281ddcbb66 -->
### 基本断言

```onion
Assert::isTrue(x > 0)
Assert::isFalse(list.isEmpty())
Assert::equals(expected, actual)
Assert::notEquals(a, b)
```

每个断言都有一个重载，最后一个参数是自定义的失败消息：

```onion
Assert::isTrue(x > 0, "x must be positive")
Assert::isFalse(hasErrors, "must not have errors")
Assert::equals(expected, actual, "expected and actual should match")
Assert::notEquals(a, b, "a and b should differ")
```

`Assert::equals` 比较多行文本时，会显示哪些行不同：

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
### 关于 null 的断言

```onion
Assert::notNull(result)
Assert::isNull(errorMessage)
```

它们也接受自定义的失败消息：

```onion
Assert::notNull(result, "result must not be null")
Assert::isNull(errorMessage, "errorMessage should be null")
```

<!-- en: 444763b0ee -->
### 主动失败

```onion
if invalidState {
  Assert::fail("Should not reach here")
}
```

<!-- en: 88e3f657bb -->
## Timing 模块

测量时间的工具，由 `onion.Timing` 提供。

<!-- en: a906f44dcf -->
### 取得当前时间

```onion
val startNanos: Long = Timing::nanos()     // High-precision (System.nanoTime)
val startMillis: Long = Timing::millis()   // Wall clock (System.currentTimeMillis)
```

<!-- en: 1c33f4b282 -->
### 测量经过的时间

```onion
val start: Long = Timing::nanos()
// ... some operation ...
val elapsedNs: Long = Timing::elapsedNanos(start)      // Elapsed in nanoseconds
val elapsedMs: Double = Timing::elapsedMs(start)       // Elapsed in milliseconds (double, sub-ms precision)
val elapsedMillis: Long = Timing::elapsedMillis(start) // Elapsed in milliseconds since a Timing::millis() start
```

<!-- en: 8e9a6bc8b7 -->
### 格式化时间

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

时长为零或负数时立即返回，因此即使期限已过，`Timing::sleep(deadline - Timing::millis())` 也是安全的。

<!-- en: 21faf9bec4 -->
### 测量函数的执行时间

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
## Log 模块

向标准错误输出日志行，每行带有时间和级别（`onion.Log`）。

```onion
Log::info("listening", ["port": 8080])
Log::warn("slow answer", ["ms": 1240, "path": path])
Log::error("could not save " + id, e)      // the stack trace follows
Log::debug("cache: " + cache)              // hidden unless asked for
```

```text
2026-12-22T09:25:23.120+09:00 INFO  listening port=8080
```

每个级别都接受一条消息，或者一条消息加上由字段组成的 `Map`。`warn` 和 `error` 还接受异常；`error` 可以同时接受字段和异常。

显示什么由环境变量决定，不需要修改程序：

| 变量 | 取值 | 默认值 |
|---|---|---|
| `ONION_LOG` | `debug`, `info`, `warn`, `error`, `off` | `info` |
| `ONION_LOG_FORMAT` | `text`、`json`（每行一个对象） | `text` |

- 在程序中，`Log::setLevel("debug")` 和 `Log::setFormat("json")` 的作用相同，并且优先。
- `Log::isEnabled("debug")` 告诉你某一行是否会显示。可以用它跳过代价高的处理。
- 消息或字段中的换行会写成 `\n`，因此来自外部的文本无法伪造日志行。
- 在 JSON 中，日志行自己的键是 `time`、`level`、`message` 和 `error`。与它们同名的字段写成 `field.<name>`。

<!-- en: fab0c436ff -->
## Strings 模块

字符串工具（`onion.Strings`，自动导入）：

```onion
Strings::split("a,b,c", ",")          // List[String] ["a","b","c"]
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
Strings::contains(s, sub)
Strings::padLeft(s, 8, '0')
Strings::padRight(s, 8, ' ')
Strings::repeat(s, 3)
```

大小写和检查：

```onion
Strings::capitalize("hello")             // "Hello"
Strings::decapitalize("Hello")           // "hello"
Strings::capitalizeWords("a b c")        // "A B C"
Strings::equalsIgnoreCase(a, b)
Strings::containsIgnoreCase(s, sub)
Strings::count("banana", "a")            // 3
Strings::isEmpty("")  // true
Strings::isBlank("   ")  // true
Strings::reverse("abc")                  // "cba"
Strings::lines("a\nb\r\nc")              // List[String] ["a","b","c"]
```

字符有自己的检查方法：`c.isDigit()`、`c.isLetter()`、`c.isLetterOrDigit()`、`c.isWhitespace()`、`c.isUpperCase()`、`c.isLowerCase()`、`c.toUpperCase()`、`c.toLowerCase()`，以及 `c.digit()`：它把 `'7'` 的值作为 `Int` 返回（不是数字时为 -1）。

整形与拆分：

```onion
Strings::removePrefix("unhappy", "un")   // "happy"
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

解析，输入无效时抛出 `NumberFormatException`（`"not an integer: \"abc\""`）。规则与下面 null 安全的形式相同，也可以写成 `"42".toInt()`：

```onion
Strings::toInt("42")
Strings::toLong("100")
Strings::toDouble("3.14")
```

null 安全的解析（返回 `null` 或备用值，而不是抛出异常）：

```onion
Strings::toIntOrNull("42")               // 42, or null if not an int
Strings::toLongOrNull("100")
Strings::toDoubleOrNull("3.14")
Strings::toIntOr("nope", 0)              // 0
```

`toDoubleOrNull` 只接受普通的十进制数或科学记数法（`3.14`、`-2.5e10`）；`1d`、`0x1p3`、`NaN`、`Infinity` 等 Java 字面量形式返回 `null`。

其中大多数也是字符串的方法：`s.capitalize()`、`s.padLeft(8, '0')`。Java 的 `String` 有一些同名的方法，在值上调用时运行的是 Java 的方法：

| 在值上调用 | 作用 | `Strings::` 形式 |
|---|---|---|
| `s.split(",")` | 参数是正则表达式，返回 `String[]`，丢弃末尾的空字段 | 参数是普通文本，返回 `List`，保留空字段 |
| `s.substring(10)` 超出末尾 | 抛出异常 | 返回 `""` |
| `s.lines()`, `s.chars()` | 返回 Java 的流 | 返回 `List` |
| `s.repeat(-1)` | 抛出异常 | 返回 `""` |
| `s.isBlank()` | 把所有 Unicode 空格都算作空白，例如 U+2003 | 只把 `trim()` 会去掉的字符算作空白 |
| `s.isEmpty()`, `s.trim()`, `s.contains(x)`, `s.startsWith(x)`, `s.endsWith(x)`, `s.indexOf(x)`, `s.lastIndexOf(x)`, `s.replace(a, b)`, `s.equalsIgnoreCase(x)` | `s` 来自 Java 且为 `null` 时抛出 `NullPointerException` | 把 `null` 当作空文本或不存在的文本 |

`parts.join("-")` 把 `null` 元素写成 `null`。`Strings::join(parts, "-")` 遇到它会抛出 `NullPointerException`。

<!-- en: ca51fe9223 -->
## Files 模块

文件读写（`onion.Files`）。在任何 JDK 和平台上，文本都按 UTF-8 读写。要使用其他编码，请给 `Files::readText(path, charset)` 和 `Files::writeText(path, content, charset)` 传入 `java.nio.charset.Charset`：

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

处理路径：文件名、父目录、拼接和扩展名：

```onion
Files::getFileName("a/b/c.txt")        // "c.txt"
Files::getParent("a/b/c.txt")          // "a/b"
Files::getAbsolutePath("a/b/c.txt")    // absolute path resolved against the cwd
Files::joinPath("a/b", "c.txt")        // "a/b/c.txt"
Files::ext("report.txt")               // "txt"   (extension, keyword-safe name)
Files::stem("report.txt")              // "report"
Files::withExtension("report.txt", "md")   // "report.md"
```

<!-- en: 9ea39eaaa2 -->
## Resources 模块

Onion 带前缀的字符串字面量背后的函数（`onion.Resources`）。它们在默认的静态导入列表中，所以这三个工厂函数不加限定就能调用，与对应的字面量完全一样：

```onion
Resources::file(path)                  // same as file"path" / file(path), a FileResource
Resources::http(url)                   // same as http"url" / http(url), an HttpResource
Resources::re(pattern)                 // same as re"pattern" / re(pattern), a compiled Pattern
```

`file"x"` 会改写成不加限定的调用 `file("x")`；路径是变量时，直接使用函数形式（`file(pathVariable)`）。字面量和函数完全等价。`http"…"` / `http(url)` 和 `re"…"` / `re(pattern)` 也是如此。

<!-- en: f6463ae8a4 -->
## FileResource

`file"…"` 字面量（动态形式为 `file(path)`）背后的对象，由 `onion.Resources::file` 返回。它把一个路径和这个文件的读写操作放在一起，调用哪个读取方法，就决定了怎样解析：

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

上面固定的读取方法只能把文件读成那几种形式，`read(shape)` 则没有这个限制：怎样解析由你传入的 `Shape[T]` 决定。读取失败时，得到的 `Defect` 会带上这个文件的路径，因此能看出是*哪个文件*：

```onion
val o: Outcome[Config] = file"app.json".read(shape)     // Outcome[T], not an exception
```

`readLossless(shape)` 是对应的无损版本，也就是配置 lens 的读取部分。它与 `Lossless::edit`/`render` 配合，就地改写一个值，同时保留注释、空格和键的顺序：

```onion
val lossless: Outcome[Lossless[Config]] = file"app.conf".readLossless(shape)
```

`eachLine(shape)` 每行读取一个值，既保留解析成功的行，也保留失败的行的 `Defect`，每个 `Defect` 都标明它在文件中的行：

```onion
val results: List[Outcome[Row]] = file"data.log".eachLine(shape)
```

<!-- en: 3c6d2b71f4 -->
## Json 模块

解析和生成 JSON（`onion.Json`）。中间表示是普通的 Java `Map`/`List`/标量（`String`/`Long`/`Double`/`Boolean`/`null`）：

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

`getString`/`getInt`/`getLong`/`getDouble`/`getFloat`/`getBoolean`/`getShort`/`getByte` 返回装箱的值，键不存在或类型不符时为 `null`。把它直接赋给非 null 的基本类型会抛出 `NullPointerException`。`getStringOr`/`getIntOr`/`getLongOr`/`getDoubleOr`/`getFloatOr`/`getBooleanOr(obj, key, default)` 则返回基本类型，并带有明确的备用值：

```onion
val obj = Json::parse("{}")
Json::getIntOr(obj, "missing", 42)     // 42, no NPE
Json::getStringOr(obj, "name", "anon") // "anon"
```

对 `Json::value` 的包装值来说，键不存在或下标越界时得到的是装着 null 的 `Value`，而不是异常。因此 `v["users"][99]["name"]` 这样的链在转换之前都是安全的，最后的 `asString()`/`asInt()` 等返回 `null`/`0`/`false`。遇到小数（`3.7`）或超出类型范围的数时，`asInt()`/`asLong()` 也返回 `0`，绝不会返回截断或回绕的值。`Value` 还有 `isNull()`（内部的值是否为 `null`）、`size()`（数组或对象的元素数，其他情况为 `0`）和 `raw()`（内部的 `Map`/`List`/标量/`null`）。

`Json::parseOrNull(json)` 与 `Json::parse(json)` 相同，但输入格式有误时返回 `null`，而不是抛出 `Json.JsonParseException`。适合把解析失败当作“没有值”、而不必单独处理的情况：

```onion
val obj = Json::parseOrNull("not json")   // null, no exception
```

嵌套最多 512 层。更深的输入会引发 `Json.JsonParseException`（"Nesting too deep"），因此 `parseOrNull` 对它返回 `null`。

需要处理格式有误的输入时，`Json.JsonParseException` 除了通常的 `message()`，还有 `getPosition()`，即解析停止处的字符偏移量：

```onion
try {
  Json::parse("{bad json")
} catch e: Json.JsonParseException {
  IO::println(e.message() + " at offset " + e.getPosition())
}
```

`Json::asObject(obj)` 和 `Json::asArray(obj)` 是对普通 `Map`/`List` 表示的类型安全转换：运行时类型相符时返回转换为 `Map`/`List` 的参数，否则返回 `null`。`Json::get`、`Json::parse` 或 `Json::parseOrNull` 返回 `Object` 之后，要把它当作 Map/List 遍历时很方便：

```onion
val obj = Json::parse("{\"tags\": [\"a\", \"b\"]}")
val tags = Json::asArray(Json::get(obj, "tags"))   // List, or null if "tags" wasn't an array
```

<!-- en: 136aa54834 todo -->
## Yaml Module

Reads and writes YAML 1.2 as configuration files use it (`onion.Yaml`). The values are those of `Json`: a mapping is a `LinkedHashMap`, a sequence an `ArrayList`, and scalars map to the same Java types.

| It reads | Example |
|---|---|
| Nested mappings and sequences | `services:` with `web:` below it, `- name: a` |
| Collections in brackets, over several lines too | `[a, b]`, `{x: 1}`, and so JSON |
| Block texts | `run: \|` keeps line breaks, `>` joins lines; `-` and `+` after them work |
| Anchors, aliases and merges | `&base`, `*base`, `<<: *base` |
| Several documents in one stream | `Yaml::parseAll` |

What it does not read is an error with its line, never lost data: a tag (`!!str 5`, `!Ref x`), an anchor on a key, a mapping or a sequence as a key, a key written twice, and a document that is one scalar.

<!-- en: 3da172a88b todo -->
### Yaml::parse

```onion
val data = Yaml::parse("name: Alice\nage: 30\ntags: [admin, dev]\n") as Map[String, Object]
println(data["age"])                     // 30, a Long
println(data["tags"])                    // [admin, dev], an ArrayList
val text = Yaml::parse(Files::readText("compose.yaml"))
val same = file"compose.yaml".yaml()     // the same, shorter
```

`Yaml::parse` reads one document; a second one is an error. An empty text gives an empty map. `Yaml::parseAll(text)` reads them all into a `List`, and leaves out a document with nothing in it:

```onion
val manifests = Yaml::parseAll("kind: Service\n---\nkind: Deployment\n")   // two maps
```

Scalar type inference rules (identical to `Json`, plus two YAML-only cases):
- `""`, `null`, or `~` → `null`
- `true` / `false` → `Boolean`
- Bare integer (matches `-?\d+`) → `Long`
- Floating-point pattern or number containing `.`/`e`/`E` → `Double`
- Double-quoted `"..."` → `String` (YAML 1.2 escapes such as `\n`, `\xe9` and `\u00e9` are read, no further coercion)
- Single-quoted `'...'` → `String` (`''` is a literal `'`, no backslash escapes, no further coercion)
- Anything else → `String`

A trailing ` #...` comment (a `#` at the start of the value, or preceded by whitespace) is stripped before this inference runs, unless it is inside a `"..."` or `'...'` quoted value: `a: 1 # note` parses `a` as the `Long` `1`, and `b: 'q # no'` keeps the `#` as part of the string `q # no`.

A key may be quoted the same two ways, and is unquoted by the same rules: `'k': 1` and `"k": 1` both give the key `k`, and `'a: b': 1` gives the key `a: b`.

Throws `Yaml.YamlParseException` on malformed input; `derive!(Yaml)`'s `fromYaml` catches this and returns `null` instead.

`Yaml::parseOrNull(text)` behaves like `Yaml::parse(text)` but returns `null` on malformed input instead of throwing `Yaml.YamlParseException` — the same "absent" convenience `Json::parseOrNull` gives JSON, and what `fromYamlList` (below) uses internally.

When you do want to handle a malformed-input failure, `Yaml.YamlParseException` carries `getLine()` — the 1-based line number where parsing gave up — in addition to the usual `message()`:

```onion
try {
  Yaml::parse("no colon here")
} catch e: Yaml.YamlParseException {
  IO::println(e.message() + " at line " + e.getLine())
}
```

<!-- en: 395609b69d todo -->
### Yaml::stringify

Write a `Map` or a `List`. A nested one goes two columns deeper, and an empty one is `{}` or `[]`:

```onion
val service: Map[String, Object] = ["image": "nginx", "ports": ["80:80"], "env": ["DEBUG": true]]
println(Yaml::stringify(service))
// image: nginx
// ports:
//   - "80:80"
// env:
//   DEBUG: true
```

A key or a text that would read back as something else is quoted: one with a `:` or a `#`, one that looks like a number or a boolean, one that starts with an indicator such as `[` or `*`. A top-level scalar, `null`, a NaN or an infinity throws `IllegalArgumentException`.

<!-- en: 26f6938d29 todo -->
### Round-trip guarantee

For any `Map` or `List` produced by `Yaml::parse`, `Yaml::parse(Yaml::stringify(m))` returns an equal value. Equivalently, for any record annotated with `derive!(Yaml)`, `fromYaml(toYaml(v)) == v` holds for all scalar-component values.

<!-- en: dcf94ce29f todo -->
### Usage with `derive!(Yaml)`

`derive!(Yaml)` synthesizes `fromYaml` and `toYaml` on any scalar-component record, plus `fromYamlList(s: String): List[R]` reading a top-level YAML sequence the same way `derive!(Json)`'s `fromJsonList` reads a JSON array — skipping (not failing on) any element that isn't a mapping or doesn't convert, with malformed input or a non-sequence top level yielding an empty list; see [Records — derive!](specification.md#derive-record-serde-derivation) for the full contract.

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val cfg = new ServerConfig("localhost", 8080, false)
val yaml = cfg.toYaml()
// "host: localhost\nport: 8080\ndebug: false\n"

val cfg2 = ServerConfig::fromYaml(yaml)   // ServerConfig? — null on parse/convert failure
```

`derive!(Json, Yaml)` is also valid; both formats share the internal `toMap` / `fromMap` core, so there is no duplication:

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

val u = new User("ko", 3)
val viaJson = User::fromJson(u.toJson())   // == u
val viaYaml = User::fromYaml(u.toYaml())  // == u
```

<!-- en: b30db183f3 todo -->
## Toml Module

Reads and writes TOML 1.0, the format of `onion.toml`, `Cargo.toml` and `pyproject.toml` (`onion.Toml`). What TOML 1.1 adds is read too, such as an inline table over several lines.

| TOML | Onion |
|---|---|
| table, inline table | `LinkedHashMap[String, Object]` |
| list, `[[tables]]` | `ArrayList[Object]` |
| text, integer, float, boolean | `String`, `Long`, `Double`, `Boolean` |
| date, time, both, both with an offset | `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime` |

```onion
val data = Toml::parse("title = \"x\"\n[server]\nport = 8080\n")
val server = data["server"] as Map[String, Object]
println(server["port"])                     // 8080, a Long
val project = file"onion.toml".toml()       // reads a file
```

- A text that is not TOML throws `Toml.TomlParseException`; `getLine()` is the line. `Toml::parseOrNull(text)` gives `null` instead.
- To read a file into records, with every mistake reported, use [`shape doc = toml`](../guide/shapes.md).

`Toml::stringify(table)` writes a `Map`. Nested maps become `[tables]`, and lists of maps `[[tables]]`:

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

TOML has no null. An entry whose value is `null` is left out, and a `null` in a list throws `IllegalArgumentException`.

<!-- en: dc1c197032 todo -->
## Xml Module

Reads and writes XML (`onion.Xml`), such as a feed, an invoice or a `pom.xml`.

```onion
val feed = Xml::parse("<feed><item id=\"1\"><title>First</title></item></feed>")
foreach item in feed.all("item") {
  println("" + item.attribute("id") + ": " + item.textOf("title"))     // 1: First
}
val pom = file"pom.xml".xml()                   // reads a file, in the encoding it names
```

`Xml::parse` gives the root, an `Xml.Element`:

| Method | What it gives |
|---|---|
| `e.name()` | The name, with its prefix, as in `svg:rect` |
| `e.attribute(name)`, `e.attributes()` | One attribute (or `null`), or a `Map` of all |
| `e.child(name)` | The first element directly inside with this name, or `null` |
| `e.children()`, `e.children(name)` | The elements directly inside, all or with this name |
| `e.all(name)` | Every element with this name inside, however deep |
| `e.text()` | All the text inside |
| `e.textOf(name)` | The text of `child(name)`, or `null` |
| `e.nodes()` | Elements and texts directly inside, in order |

To write XML, build elements. An attribute or a node may be any value; `&` and `<` are escaped:

```onion
val order = new Xml.Element("order", ["id": 7], [new Xml.Element("note", ["fast & safe"])])
println(Xml::stringify(order))      // <order id="7"><note>fast &amp; safe</note></order>
println(Xml::pretty(order))         // the same over several lines
```

- XML from a stranger is safe to read. `Xml::parse` never opens a file or an address that the text names, and refuses entities that the text defines.
- A text that is not XML throws `Xml.XmlParseException`; `getLine()` is the line. `Xml::parseOrNull(text)` gives `null` instead.
- `Xml::parseBytes(bytes)` reads bytes in the encoding that the document names, such as Shift_JIS.
- `Xml::escape(text)` escapes a text for XML that a program puts together itself.
- Comments and processing instructions are left out.

<!-- en: 8858437631 todo -->
## Config Module

Configuration loading and dot-notation access over parsed JSON (`onion.Config`). Builds on `Json::parse`, so the same object/array/scalar shape applies; nothing here is YAML- or `.env`-aware — it's JSON plus dotted-path lookups and environment-variable overrides.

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

Paths are dot-separated and walk both objects and arrays — a numeric segment indexes into an array:

```onion
val config = Config::parseJson("{\"users\": [{\"name\": \"Alice\"}, {\"name\": \"Bob\"}]}")
Config::getString(config, "users.0.name", "unknown")   // "Alice"
```

The config can be any `Map` and `List`, not only parsed JSON. A map built with a map literal or a Java `HashMap` works the same way.

A missing key, an out-of-range array index, or a value that can't convert to the requested type all fall back to the supplied default instead of throwing; the numeric getters accept the stored value as either a JSON number or a numeric string. `hasPath` checks presence without needing a default:

```onion
Config::hasPath(config, "database.host")   // true / false
```

Environment variables round out configuration — `getEnv` reads one directly, and `getWithEnvOverride` reads a config path but lets an environment variable take precedence when set, which is useful for overriding a checked-in config value at deploy time:

```onion
Config::getEnv("PORT", "3000")
Config::getWithEnvOverride(config, "database.host", "DB_HOST", "localhost")
```

`Config::env` reads several variables into a record, by its JSON shape:

```onion
record Settings(databaseUrl: String, workers: Int = 4) { shape doc = json }

val settings = Config::env(Settings::doc())   // DATABASE_URL and WORKERS
```

- The record's fields are scalars. Only a `T?` or one with a default may be left out, and an empty variable counts as not set.
- An `IllegalStateException` names every variable that is missing or does not fit.
- `Config::env(shape, variables)` reads a map instead, for a test.

<!-- en: 3779ad846f -->
## Csv 模块

自带的 RFC 4180 CSV 解析与生成（`onion.Csv`，自动导入），支持带引号的字段、字段内的逗号和换行，以及双写的引号。带引号的字段没有结束时，会抛出 `IllegalArgumentException` 并指出引号开始的行，而不会把剩余的输入都吞进去。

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

<!-- en: 0b59d9f643 -->
## Hash 模块

加密哈希与校验和（`onion.Hash`）。每个函数对字符串的 UTF-8 字节求哈希，返回小写的十六进制摘要。

```onion
Hash::sha256("password")   // 64-char hex
Hash::sha512(text)         // 128-char hex
Hash::md5(text) / Hash::sha1(text)   // checksums / interop (not collision-safe)
```

要对字节原样求哈希（例如文件的内容），请使用 `...Bytes` 版本。即使文件不是 UTF-8 文本，摘要也与 `sha256sum` 一致：

```onion
Hash::sha256Bytes(Files::readBytes("photo.jpg"))   // 64-char hex
Hash::md5Bytes(bytes) / Hash::sha1Bytes(bytes) / Hash::sha512Bytes(bytes)
```

对于密码，请改用下面两个函数。它们故意做得很慢，并且为每个密码加盐：

```onion
val stored = Hash::password("open sesame")       // the text to keep
Hash::checkPassword("open sesame", stored)       // true; false when stored is null
```

像 webhook 那样用共享密钥给消息签名时，请使用 `Hash::hmacSha256(key, text)`。比较签名请使用 `Hash::same`，无论两段文本在哪里不同，它花费的时间都一样：

```onion
def isFromPartner(body: String, signature: String, key: String): Boolean =
  Hash::same(Hash::hmacSha256(key, body), signature)
```

`Hash::hmacSha256Bytes(key, bytes)` 用原始字节的密钥给原始字节签名。

每个摘要函数也是 `String` 的内置扩展方法，因此可以写成方法链，而不是静态调用：

```onion
"password".sha256()        // same as Hash::sha256("password")
"x".base64Encode().sha256().substring(0, 8)   // chains with Codec below
```

`Hash::sha256(text)` 和其他摘要函数把 `null` 文本当作空文本。

<!-- en: 9a4294e10d -->
## Codec 模块

文本的编码与解码（`onion.Codec`）：Base64、十六进制和 URL（百分号）形式。

```onion
val enc = Codec::base64Encode("Hello")    // "SGVsbG8="
Codec::base64Decode(enc)                  // "Hello"
Codec::hexEncode("Hi")
Codec::hexDecode("4869")
Codec::urlEncode("a b&c")
Codec::urlDecode(s)
Codec::base64UrlEncode("a?b>")            // "YT9iPg", as in a JWT; Codec::base64UrlDecode reads it
```

对于图片等字节数据，每种形式都有一对以 `Bytes` 结尾的函数：

| 字节转文本 | 文本转字节 |
|---|---|
| `Codec::base64EncodeBytes(bytes)` | `Codec::base64DecodeBytes(text)` |
| `Codec::base64UrlEncodeBytes(bytes)` | `Codec::base64UrlDecodeBytes(text)` |
| `Codec::hexEncodeBytes(bytes)` | `Codec::hexDecodeBytes(text)` |

- `base64Decode` 会跳过空白，因此文件末尾的换行或 `base64` 每 76 列的换行都可以直接解码。开头的字节顺序标记（以“UTF-8 with BOM”保存的文件）也会跳过。
- 解码器遇到无效输入时抛出 `IllegalArgumentException` 并说明问题，例如 `invalid Base64 character '!' at index 10`（不可见字符或非 ASCII 字符显示为 `U+00A0`）或 `invalid % escape at index 3 in "100%zz"`。

它们也是 `String` 的内置扩展方法：

```onion
"Hello".base64Encode().base64Decode()   // "Hello"
"Hi".hexEncode()
"4869".hexDecode()
"a b&c".urlEncode()
s.urlDecode()
```

<!-- en: b5a6d5288a -->
## Crypt 模块

用双方都持有的密钥加密文本或字节（`onion.Crypt`，AES-256-GCM）。

```onion
val key = Crypt::newKey()                       // make it once, keep it in the environment
val hidden = Crypt::encrypt(key, "4111-1111")   // "v1.l40MPCTK..."
Crypt::decrypt(key, hidden)                     // "4111-1111"
```

- 密钥不同，或者文本有一个字符被改动时，`Crypt::decrypt` 返回 `null`。
- 每次调用 `Crypt::encrypt` 得到的文本都不同，因此两个相同的秘密看起来并不相同。
- 结果只包含字母、数字、`.`、`-` 和 `_`，可以放进 cookie、URL 或数据库的列。
- 对于字节，请使用 `Crypt::encryptBytes(key, bytes)` 和 `Crypt::decryptBytes(key, hidden)`。
- 不是密钥的文本会抛出 `IllegalArgumentException`。
- 对于用户登录的密码，请使用 `Hash::password`。它无法还原。

<!-- en: 6dd386f006 -->
## Stats 模块

对数值列表的汇总（`onion.Stats`）。`sum` 按元素类型精确计算；其他汇总接受 `List[Int]`、`List[Long]` 或 `List[Double]`，以双精度计算。

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.sum()             // 100   (an Int; Stats::sum(xs) is the same call)
Stats::average(xs)   // 25.0       Stats::median(xs)   // 25.0
Stats::min(xs) / Stats::max(xs)    // 10.0 / 40.0
Stats::variance(xs) / Stats::stddev(xs)
```

`sum` 适用于 `Int`、`Long`、`Double`、`Float`、`BigInteger` 和 `BigDecimal` 的列表（通过 `onion.typeclass.Numeric`）。`Int` 和 `Long` 溢出时抛出 `ArithmeticException`，`BigDecimal` 是精确的，`null` 元素会被跳过。其他元素类型（`Short`、`Number`）的列表是 E0119，请写 `xs.sumBy { x -> x.doubleValue() }`。要以 `Double` 得到 `Int` 列表的总和，请写 `(xs.sum() as Double)`。

`xs.min()` 和 `xs.max()` 是另外的方法，属于列表自己。它们返回元素类型，列表为空时抛出 `NoSuchElementException`。`Stats::min` 和 `Stats::max` 返回 `Double`，列表为空时返回 `0.0`：

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.min()             // 10   (Int — the list's own min, not onion.Stats::min)
Stats::min(xs)       // 10.0 (Double, and 0.0 rather than a throw for [])
```

<!-- en: 032e277f3c -->
## Format 模块

与区域设置无关、便于阅读的格式化（`onion.Format`）：千位分隔、小数、大小和时长。整数的千位分隔请使用 `Format::integer`；`Format::number` 对 `Double` 分隔千位，并舍入到固定的小数位数。

```onion
Format::integer(1234567)          // "1,234,567"  (thousands separator / digit grouping)
Format::number(1234.5678, 2)      // "1,234.57"
Format::fixed(3.14159, 2)         // "3.14"
Format::percent(0.756, 1)         // "75.6%"
Format::bytes(1536)               // "1.5 KB"  (1024-based)
Format::duration(3661)            // "1h 1m 1s"
Format::ordinal(21)               // "21st"
Format::format(java.time.LocalDate::of(2026, 12, 24), "d MMM yyyy")   // "24 Dec 2026"; any java.time value; also date.format("...")
```

每个函数也是对应数值类型的内置扩展方法（`integer`/`bytes`/`duration`/`ordinal` 属于 `Long`，`number`/`fixed`/`percent` 属于 `Double`）：

```onion
(1536L).bytes()                   // "1.5 KB"
(3661L).duration()                // "1h 1m 1s"
(21L).ordinal()                   // "21st"
(0.756).percent(1)                // "75.6%"
(3.14159).fixed(2)                // "3.14"
```

<!-- en: 9afda27306 -->
## Text 模块

控制台的文本排版（`onion.Text`）：折行、缩进和对齐的表格。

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

`wrap` 和 `table` 按终端的列数计算宽度：全角字符（日文、中文、韩文）算两列。`wrap` 在空格处折行，也在全角字符之间折行，因此没有空格的文本也能折行：

```onion
Text::wrap("吾輩は猫である。名前はまだ無い。", 10)
// ["吾輩は猫で", "ある。名前", "はまだ無", "い。"]
```

收尾标点（`。`、`」`）不会出现在行首，起始括号（`「`）不会出现在行尾。韩文用空格分隔单词，所以韩文单词不会被拆开：`Text::wrap("나는 학교에 갑니다", 10)` 是 `["나는", "학교에", "갑니다"]`。

每个函数也是对应类型的内置扩展方法（`wrap`/`indent`/`dedent` 属于 `String`，`table` 属于 `List`）：

```onion
"a long sentence ...".wrap(40)    // List of wrapped lines
"a\nb".indent("> ")                // "> a\n> b"
[["Name", "Dept"], ["Alice", "Eng"]].table()
```

<!-- en: f1900b0b6f todo -->
## Proc Module

Process execution for scripting (`onion.Proc`):

```onion
val r = Proc::capture("git", "status")  // r.status() / r.stdout() / r.stderr() / r.succeeded() / r.failed()
Proc::run("ls", "-la")                  // stdout as String (throws on failure)
Proc::exec("make", "build")             // exit code, output passes through
Proc::run(["git", "log"] + options)     // each of them also takes the command as a List
Proc::captureIn("/tmp", "ls")           // ...In variants set the working directory
Proc::runIn("/tmp", "ls")               // like run, but in the given working directory
Proc::execIn("/tmp", "make", "build")   // like exec, but in the given working directory
```

Each command runs directly, with no shell: a single string containing pipes, redirection or `&&` is passed to the OS literally, not interpreted. For shell syntax, run a shell explicitly: `Proc::capture("sh", "-c", "ls | wc -l")`.

`Proc::command` builds a command that needs more than its arguments:

```onion
val sorted = Proc::command("sort", "-r")
  .input("b\na\n")              // its standard input; without it, the input is empty
  .env("LC_ALL", "C")           // on top of the inherited variables; null removes one
  .dir("/tmp")                  // working directory
  .timeoutSeconds(5)            // or timeoutMillis(n)
  .run()                        // or capture() or exec(), as above
```

- Each step returns a new command, so one can be kept and run again.
- A command that passes its time limit is stopped, together with the processes it started. `run()` and `exec()` then throw. `capture()` returns a result whose `timedOut()` is true.

<!-- en: a8fa4fa521 todo -->
## Args Module

Command-line argument parsing (`onion.Args`):

```onion
val parsed = Args::parse(args)
parsed.flag("verbose")                  // --verbose
parsed.option("out", "a.out")           // --out path (with default)
parsed.option("out")                    // --out path, or null if absent
parsed.intOption("level", 3)              // default only when absent; "--level x" throws
parsed.positional()                     // List of non-option arguments
```

Call `flag`/`option` before `positional()`: `--name value` is an option or a flag plus a positional, and it is decided when asked. A `positional()` read earlier lacks that value.

<!-- en: f40ef2d932 todo -->
## Cli Module

What a top-level `def main(...)` and a `tool` use to read their arguments (`onion.Cli`; see [Tools, capabilities and effects](../guide/tools.md)). To read arguments by hand, use `Args` above. `Cli` is for a script that wants the same rules as the generated code:

```onion
import { onion.Cli; }

// spec entries: "name" (positional), "name=" (--name VALUE), "name?" (--name switch)
val args: String[] = Cli::parse(rawArgs, "path,top=,verbose?")

Cli::parseInt("count", "5")             // typed conversion; exits with a usage
Cli::parseLong("size", "100")           // message (not an exception) on a bad value
Cli::parseDouble("ratio", "3.14")
Cli::parseBoolean("loud", "true")       // accepts true/false only, unlike Boolean::parseBoolean

Cli::rest(rawArgs, 2)                   // trailing positionals from index 2 on, for a String[] rest param
Cli::requireArgs(rawArgs, 1, "<name> [more...]")  // usage-and-exit if fewer than 1 argument given

Cli::kebab("makeSample")                // "make-sample": the flag spelling usage shows
```

A flag entry matches both its own name and its kebab-case spelling, so `"makeSample?"` accepts `--make-sample` and `--makeSample`.

`Cli::tryParse(args, specString)` returns an `Outcome[String[]]`. It neither prints nor exits.

<!-- en: 1c2b7da04e -->
## 集合的方法

列表、集合（Set）、映射和数组无需导入就有这些方法：

```onion
xs.map { x -> x * 2 }.filter { x -> x > 0 }
people.sortedBy { p -> p.age() }        // a new List, youngest first
```

<!-- en: c6b033e6dc -->
### 创建集合

| 要创建 | 写法 |
|---|---|
| 列表 | `[1, 2, 3]`，或声明了类型的 `[]` |
| 映射 | `["a": 1]`，或声明了类型的 `[:]` |
| 集合（Set） | `[1, 2].toSet`，或 `new HashSet[Int]()` |
| 连续的整数 | `0..<5`（要列表时写 `(0..<5).toList`） |
| 有步长的整数 | `(0..<10).step(2)`，即 `[0, 2, 4, 6, 8]` |
| 映射的条目 | `new AbstractMap.SimpleEntry[String, String]("name", "Alice")` |
| 由数组得到的列表 | `args.toList` |
| 不能修改的列表 | `Collections::unmodifiableList(xs)` |

没有可以调用的 `Colls::` 类。`Colls::map(xs, f)` 是 E0003，请写 `xs.map(f)`。

<!-- en: 9dff79cf4e -->
### 列表、集合和映射的工具

每一个都可以接成流水线：

```onion
xs.concat(ys)                     // elements of xs followed by elements of ys
xs + ys                           // same as concat (also xs.plus(ys), xs += ys); a new List
xs.associateBy { x -> key(x) }    // Map key -> element; a later element wins a shared key
xs.associateWith { x -> f(x) }    // Map element -> f(element), in order
xs.indexOfFirst { x -> x > 6 }    // index of the first match, or -1
xs.maxOrNull()  // like max()/min(), but null for an empty list
xs.minOrNull()
foreach (i, x) in xs.withIndex() { ... }   // withIndex(): ordered Map index -> element
xs.mapNotNull { x -> f(x) }       // map, without the nulls f gives
xs.mapIndexed { i, x -> x + i }   // map with each element's index
xs.forEachIndexed { i, x -> ... } // forEach with each element's index
[[1, 2], [3, 4]].flatten()        // [1, 2, 3, 4] - one level of nesting removed
xs.flatMap { x -> [x, x] }        // maps each element to a list, then flattens one level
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
```

`contains`、`isEmpty`、`size`、`get`、`containsKey` 和 `forEach` 是集合自己的 Java 方法。如果列表来自 Java 并且可能为 `null`，请写 `xs?.forEach(action)`。

<!-- en: d7d4f5d98b -->
### 分批、滑动窗口与按选择器汇总

这些也可以接成流水线：

```onion
xs.chunked(3)                     // [[1,2,3],[4,5,6],[7]] - batches of at most 3, last may be smaller
xs.windowed(3)                    // [[1,2,3],[2,3,4],[3,4,5]] - sliding windows, one step at a time
ps.sumBy((p) -> p.age())          // Int - sum of the selector, typed by it as sum is (Long, Double, ...)
ps.averageBy((p) -> p.age())      // Double - average of the selector, 0.0 if empty
ps.maxBy((p) -> p.age())          // the element with the greatest key, null if empty
ps.minBy((p) -> p.born())         // the element with the smallest key: a number, a date, an amount, a string

xs.chunked(2).map { b -> (b as List).size() }   // chains like any other pipeline stage
```

<!-- en: 1895f1992e todo -->
## Http

HTTP client utilities (uses Java 11+ HttpClient).

<!-- en: badaf40bdc todo -->
### GET Requests

```
Http::get(url): String
Http::get(url, headers): String    // headers: ["Name1", "Value1", ...]
```

<!-- en: 65b7cc1e2b todo -->
### POST Requests

```
Http::post(url, body): String
Http::postJson(url, jsonBody): String    // Sets Content-Type: application/json
Http::post(url, body, headers): String   // headers: as for get
```

<!-- en: 3cc72fd353 todo -->
### Response Object

```
Http::getResponse(url): Response                  // status/body/headers, instead of just the body
Http::getResponse(url, headers): Response         // headers: as for get
Http::postResponse(url, body): Response
Http::postResponse(url, body, headers): Response
```

`Response` has `status(): Int`, `body(): String` and `headers(): List` accessors (`r.status` with no parentheses calls the same method), plus `isOk(): Boolean` (2xx) and `isError(): Boolean` (4xx/5xx) helpers, and `header(name): String?` (the first value of that header, any case) — use these when the status code or headers matter, not just the body.

<!-- en: 77893e94cb todo -->
### Request Builder

For any method, custom headers, a body and a timeout, build the request and `send()` it. `send()` returns a `Result[Http.Response, Http.HttpFailure]` (see the Result Module above), which keeps two outcomes apart:

- **`Ok(response)`**: the server answered, *whatever the status*. A 404 or a 500 is an `Ok` too; check `status`, `isOk()` or `isError()` on the `Response`.
- **`Err(failure)`**: no response arrived. The `Http.HttpFailure` says why.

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

The two outcomes can also be matched by case. The bindings are typed from the `Result`'s type arguments, so `ok.value()` is an `Http.Response` and `no.error()` an `Http.HttpFailure`, and the `match` needs no `case _`:

```
Http::request("GET", url).send() match {
  case ok: Result.Ok => IO::println("HTTP #{ok.value().status}")
  case no: Result.Err => IO::println("no response (#{no.error().kind()})")
}
```

The usual `Result` combinators apply. `fold` collapses both outcomes, `map` reaches into the response, and `do[Result]` chains requests and stops at the first one that got no response:

```
val line = r.fold((f) -> "no response: #{f.kind()}", (res) -> "HTTP #{res.status}")
val body = r.map { res -> res.body }.getOrElse("")
val both = do[Result] {
  a <- Http::request("GET", urlA).send()
  b <- Http::request("GET", urlB).send()
  yield a.status + b.status
}
```

For a script where "no response" should simply stop the program, use `sendOrThrow()`. It returns the `Response` and rethrows the original exception: `java.net.http.HttpTimeoutException`, or another `java.io.IOException`. `send().getOrThrow()` would instead wrap the failure's text in a `RuntimeException`.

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

- `kind` is one of:
  - `"timeout"`: the per-request timeout elapsed.
  - `"connect"`: no connection was made. That covers refused, unknown host, unreachable, the 30-second connect timeout, and a failed TLS handshake.
  - `"io"`: the connection broke while sending or receiving.
- Connecting is bounded at 30 seconds with or without a per-request timeout.
- A `Request` is immutable: every step returns a new one, so a base request with authentication headers can be shared and extended.
- Programming errors are not outcomes, so they still throw `IllegalArgumentException` at the step that names them, not at `send()`. That covers:
  - a malformed URL or method
  - a null header name or value
  - a header the JDK client manages itself (`Host`, `Content-Length`, ...)
  - a non-positive timeout
- A URL from outside the program, such as a user's input, is not a programming error. Check it first: `if !Http::isUrl(text) { ... }`. This looks at the text only, so the host may still be one inside your own network.
- Effects: building is pure. `send()`/`sendOrThrow()` are `net`, and `download` is `net` and `write`. `--plan` follows the builder steps back to a literal URL and shows its host (`net api.example.com`).

<!-- en: 8762da3d53 todo -->
### Binary Bodies and Downloads

```
Http::getBytes(url): byte[]
Http::download(url, path): Long          // streams to disk; returns the size in bytes
response.bytes(): byte[]                 // on any Http.Response
```

- `getBytes` and `download` throw `IOException` on a status other than 2xx. An error page is never saved as the file.
- `download` never holds the whole body in memory. The file appears only once all of it has arrived, so a lost connection leaves the old file as it was.
- For a download that needs a header, use the builder: `Http::request("GET", url).header("Authorization", "Bearer t").download("report.pdf")`.
- `response.body()` decodes with the charset the server names, and UTF-8 when it names none.

<!-- en: 304bc77c80 todo -->
### Other Methods

```
Http::put(url, body): String
Http::delete(url): String
```

<!-- en: c27a663dfd todo -->
### URL Utilities

```
Http::isUrl(str): Boolean                // an absolute http or https URL
Http::encodeUrl(str): String
Http::decodeUrl(str): String            // same as Codec::urlDecode
Http::buildQuery(params): String        // params: alternating keys and values
Http::buildUrl(baseUrl, params): String // appends "?"/"&" + buildQuery(params)
```

<!-- en: 696d5ce6dd -->
### 示例

```
val response: String = Http::get("https://api.example.com/data");
val data: Object = Json::parse(response);

val postResponse: String = Http::postJson(
  "https://api.example.com/users",
  "{\"name\": \"Bob\"}"
);
```

<!-- en: 3cc1c0c1a1 todo -->
## HttpResource

The object behind the `http"…"` literal (dynamic form: `http(url)`), returned by `onion.Resources::http`. It bundles a URL with the request methods for that one endpoint, so a fetch-and-parse pipeline is one expression:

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

`read(shape)` GETs the endpoint and parses the body through the `Shape[T]` you pass — the parse step comes from the shape, and a failure (transport or parse) carries this URL into the resulting `Defect` (so it says *which endpoint*):

```onion
val o: Outcome[Config] = http"https://api.example.com/config".read(shape)   // Outcome[T], not an exception
```

`eachLine(shape)` GETs the endpoint and reads one value per line of the response body, keeping both the lines that parsed and the `Defect`s for the ones that didn't — each positioned on its own line of the response. A transport failure is a single defect, not an exception:

```onion
val results: List[Outcome[Row]] = http"https://api.example.com/feed".eachLine(shape)
```

`request(method)` escalates to `Http::request`'s full builder, seeded with this resource's own URL, for anything the fixed verb methods above don't cover — a header, a timeout, a body on any method, or the response status:

```onion
val res = http"https://api.example.com/x".request("GET")
  .header("Authorization", "Bearer t")
  .timeoutSeconds(5)
  .send()                                // Result[Http.Response, Http.HttpFailure]
```

---

<!-- en: 6d1a0c8fca -->
## DateTime

使用纪元毫秒的日期和时间工具。

<!-- en: 0a1db92965 -->
### 当前时间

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

`parse(isoString)` 接受 `2026-11-11`、`2026-11-11T10:00[:00]`（本地时区），以及带 `Z` 或时差的值（`2026-11-11T10:00:00+09:00`），后者表示确切的时刻。

<!-- en: 86885d20b2 -->
### 格式化

```
DateTime::format(epochMillis): String
DateTime::format(epochMillis, pattern): String
```

<!-- en: 2e46e64276 -->
### 组成部分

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
### 计算

```
DateTime::addDays(epochMillis, days): Long
DateTime::addHours(epochMillis, hours): Long
DateTime::addMinutes(epochMillis, minutes): Long
DateTime::addSeconds(epochMillis, seconds): Long
DateTime::addMonths(epochMillis, months): Long
DateTime::addYears(epochMillis, years): Long
```

`addDays`、`addMonths` 和 `addYears` 移动日历日期并保持当地时间，即使跨越夏令时的变更也是如此。`addHours`、`addMinutes` 和 `addSeconds` 增加的是实际经过的时间。

<!-- en: 453bd32ab3 -->
### 比较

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
### 创建

```
DateTime::of(year, month, day): Long
DateTime::of(year, month, day, hour, minute, second): Long
DateTime::today(): Long                 // = startOfDay(now())
DateTime::startOfDay(epochMillis): Long
DateTime::endOfDay(epochMillis): Long
```

<!-- en: d7fed8272b -->
### 示例

```
val now: Long = DateTime::now();
IO::println("Today: " + DateTime::format(now, "yyyy-MM-dd"));

val tomorrow: Long = DateTime::addDays(now, 1);
IO::println("Tomorrow: " + DateTime::format(tomorrow));

val birthday: Long = DateTime::of(1990, 5, 15);
val age: Int = DateTime::diffDays(now, birthday) / 365;
```

---

<!-- en: 37ba999a73 todo -->
## Net

TCP sockets. `Http` makes requests; this speaks any protocol, and accepts connections.

<!-- en: 76959cd1ea todo -->
### Net::connect

```onion
val conn = Net::connect("example.com", 80)
conn.writeLine("GET / HTTP/1.0")
conn.writeLine("Host: example.com")
conn.writeLine("")
IO::println(conn.readAll())
conn.close()
```

`Net::connect(host, port, timeoutMillis)` gives up rather than waiting for the OS default, which on a dropped packet can be a minute or more.

A connection reads with `readLine()` (null at end of stream), `readAll()` (UTF-8, until the peer closes) and `readBytes()`; it writes with `write(text)`, `writeLine(text)` (appends CRLF, which is what line-oriented protocols expect) and `writeBytes(bytes)`. Every write flushes, so nothing sits in a buffer unsent. `timeout(millis)` bounds a blocking read, `closeWrite()` half-closes to signal EOF while still reading, `close()` is idempotent, and `conn.isClosed()` reports whether it already has been.

<!-- en: 9b6c3e30e0 todo -->
### Net::listen

```onion
val listener = Net::listen("localhost", 0, 4)   // 0 asks the OS for a free port
IO::println("listening on " + listener.port())

val peer = listener.accept()
peer.writeLine("hello " + peer.remoteAddress())
peer.close()
listener.close()
```

Port 0 asks the OS for a free port, and `port()` reports the one it chose — that is what makes a server testable without picking a number and hoping. Binding `"localhost"` keeps it off the network; passing `null` as the host binds every local address. Closing the listener is how to unblock a thread parked in `accept()`, and `listener.isClosed()` reports whether that has happened.

`Net::listen(port)` is the shorthand for that last case: it binds every local address with a default backlog of 50, equivalent to `Net::listen(null, port, 50)`.

Failures carry the address that failed, so a `catch` in Onion names the host rather than just saying "connection refused".

---

<!-- en: 1568392534 todo -->
## Server

An HTTP/1.1 and WebSocket server, written in Onion — no dependency.

<!-- en: 1151ded1ef todo -->
### Server::start

```onion
val server = Server::start("localhost", 8080)
server.get("/hello/:name") { req -> Server::text("hi " + req.param("name")) }
server.await()
```

`Server::start(port)` binds every local address; `Server::start(host, port)` binds one. Port 0 asks the OS for a free port, which `port()` then reports. `await()` blocks until the process ends. `stop()` stops the server; see [Stopping](#stopping).

<!-- en: 728911f4e7 todo -->
### Routing

A route is a method and a path. A segment written `:name` matches any one segment, and `req.param("name")` returns it, decoded:

```onion
server
  .get("/todos/:id") { req -> Server::text("todo " + req.param("id")) }
  .post("/todos") { req -> Server::text(req.body()).withStatus(201) }
  .delete("/todos/:id") { req -> Server::status(204, "") }
```

| Method | Routes |
|---|---|
| `get`, `post`, `put`, `delete`, `patch` | that HTTP method; `get` also answers HEAD |
| `route(method, path, handler)` | any other method, such as `"OPTIONS"` |
| `handle(path, handler)` | every method |
| `files(prefix, directory)` | the files under a directory (see below) |
| `spa(directory)` | a single-page app: its files, and `index.html` for the addresses it routes itself |
| `handleAll(handler)` | whatever nothing else matched |

- **The more literal route wins.** `/todos/new` is chosen over `/todos/:id`, in whatever order they were added.
- **Without `handleAll`**, a known path with another method is a 405 with an `Allow` header, and an unknown path is a 404.
- **A handler that throws** is a 500. The server keeps running.

`handleAll` is also the place to route with `match`, when paths need a pattern:

```onion
server.handleAll((req) -> req.path() match {
  case re"/users/(\d+)" (id) => Server::json("{\"id\":" + id + "}")
  case "/health" => Server::text("ok")
  case _ => Server::notFound()
})
```

<!-- en: 30ab5ba745 todo -->
### Static files

```onion
server.files("/assets", "public")      // GET /assets/app.css is public/app.css
```

- The content type comes from the extension.
- A directory answers with its `index.html`.
- Files are sent from disk, so a large one does not fill the memory.
- Nothing outside the directory is served: not through `..`, and not through a symbolic link.
- A name that starts with a dot, such as `.env`, is a 404. `.well-known` is the exception.

`files`, `spa` and `Server::file` send no more than the client needs:

| The client | Gets |
|---|---|
| has the file already (`If-None-Match`, `If-Modified-Since`) | a 304 without the content |
| asks for a part (`Range`), as a video player or `curl -C -` does | a 206 with that part, or a 416 if there is none |
| asks for several parts at once | the whole file |

- A file carries an `ETag` and `Last-Modified`, made from its time and size.
- It is sent with `Cache-Control: no-cache`: a browser keeps it, but asks each time whether it changed.
- A file dated before 1981 gets none of these. Repeatable builds give every file such a date, so it says nothing about the version.

For files whose name changes with their content, as in a Vite build, save even the question:

```onion
server.use { req, next ->
  val answer = next.handle(req)
  if req.path().startsWith("/assets/") && answer.status() == 200 {
    answer.withHeader("Cache-Control", "public, max-age=31536000, immutable")
  } else { answer }
}
```

<!-- en: 12063746ae todo -->
### Compression

Text, JSON, scripts, SVG and WebAssembly go out as gzip to clients that take it. That holds for files, handlers and a `WebApi` alike. Answers under 1 KiB are sent as they are.

- `server.compress(false)` turns it off.
- `withHeader("Cache-Control", "no-transform")` leaves one answer as it is. Do that where one answer holds both a secret and text that a stranger can choose: its compressed length tells something about the secret.
- A handler that sets `ETag` or `Last-Modified` on a 200 gets the 304 as well.

<!-- en: 08b380d1cc todo -->
### Request

| Method | Returns |
|---|---|
| `method()`, `path()` | the path is without the query string |
| `param(name)` | what `:name` matched; an error if the route has no such name |
| `longParam(name)` | the same as a `Long`; anything but a whole number is a 404 |
| `params(shape)` | the query parameters as a record, by its `json` shape; what does not fit is a 422 |
| `params()`, `query()` | the query parameters as a `Map`; the raw query string, `""` when absent |
| `body()`, `bytes()` | the body as UTF-8 text, or as it was sent |
| `header(name)`, `headers()` | one header or null; all of them as a `Map` |
| `cookie(name)`, `cookies()` | one cookie or null; all of them as a `Map` |

The body is read in full before the handler runs. A body over 10 MiB is a 413 and reaches no handler. `server.maxBodySize(bytes)` changes the limit, and `server.maxBodySize("/videos", bytes)` that of one path.

<!-- en: 9b7ca06022 todo -->
### Forms and uploads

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

| Method | Returns |
|---|---|
| `form.value(name)`, `form.values(name)`, `form.names()` | the first text of a field or null; all of them; the fields' names |
| `form.file(name)`, `form.files(name)` | the first file of a field or null; all of them |
| `upload.saveTo(path)` | nothing; writes a new file |
| `upload.open()`, `upload.bytes()`, `upload.size()` | the content as a stream or in memory; its length |
| `upload.fileName()`, `upload.contentType()` | what the client says. Do not trust either |

- `req.form()` reads `multipart/form-data` and `application/x-www-form-urlencoded`. Anything else is a 415.
- **A long body does not fill the memory.** Over 1 MiB it waits in a temporary file, which is deleted once the request is answered. The files of all requests take at most half of the free disk space.
- `req.open()` reads any body as a stream, and `req.size()` is its length.
- Save an upload under a name you chose. The client's name may be anything.

<!-- en: 311acb82b8 todo -->
### Long answers

`Server::stream` writes a body bit by bit, so it never has to fit in memory:

```onion
server.get("/numbers.csv") { req ->
  Server::stream("text/csv") { out ->
    foreach i in 1..1000000 { out.write((i + "\n").getBytes("UTF-8")) }
  }
}
```

- It is written after the handler returned, so a slow client takes no handler's turn.
- If it throws, the connection is cut. The client can then tell that the body is not whole.
- `out.flush()` sends what there is so far.

<!-- en: e9a6bab46e todo -->
### Stopping

`stop()` accepts no more connections, waits for the requests in flight, and then closes the rest. Feeds and WebSockets are closed first.

- It waits at most 5 seconds. `server.graceSeconds(n)` changes that. What is not done by then is cut off.
- A server in `await()` stops the same way when the process gets SIGTERM or Ctrl-C.
- `server.onStop { db.close() }` runs once that is done. Several actions run in the order they were added, and one that throws is logged and does not hold up the others.
- Keep the time below what the system allows before it kills the process: 10 seconds under Docker, 30 under Kubernetes.

<!-- en: 4ce277ea2e todo -->
### HTTPS

```onion
val server = Server::startHttps(443, Server::certificate("fullchain.pem", "privkey.pem"))
server.redirectHttp(80)          // sends plain HTTP to HTTPS
server.strictTransport(300L)     // tells browsers to use HTTPS only
```

- The files are PEM, as certbot, acme.sh and mkcert write them. A key with a passphrase is refused.
- **A renewed certificate needs no restart.** The files are looked at every minute. While the new ones cannot be read, the old certificate stays, and the log says why.
- It speaks TLS 1.3, and TLS 1.2 with ciphers that have forward secrecy.
- **Browsers use HTTP/2 by themselves**, and nothing changes for your handlers. One connection carries up to 100 requests at once. `server.http2(false)` turns it off. WebSockets, and plain HTTP, stay on HTTP/1.1.
- `redirectHttp` returns the listener on the other port, which stops with the server.
- `strictTransport(seconds)` cannot be taken back until the time is over. Start with a short one.
- `req.isSecure()` tells whether the client used HTTPS, and `Sessions` then marks its cookie `Secure`.
- `metrics()` has `tls_certificate_expires_timestamp_seconds`, to be warned before it ends.
- Several names: `Server::certificate(...) + Server::certificate(...)`. Each client gets the certificate for the name it asks for, and the first one if there is none.

<!-- en: b4bbf416fb todo -->
### Certificates from Let's Encrypt

```onion
val server = Server::startHttps(443, Server::letsEncrypt("you@example.com", ["example.com"], "certificates"))
server.redirectHttp(80)          // needed: Let's Encrypt looks here for the proof
```

The server gets the certificate by itself, and renews it when a third of its time is left.

- The names must already lead to this machine, and port 80 must be open to the internet.
- Until the first certificate is there, some seconds as a rule, HTTPS connections are refused.
- **Keep the directory**, here `certificates`, from one deployment to the next. It holds the account's key and the certificate, and Let's Encrypt limits how many it gives for the same names in a week.
- When it fails, the log says why. It tries again after 15 minutes, then less and less often.
- A name with a star (`*.example.com`) is refused: port 80 cannot prove it.
- Calling this accepts the terms of Let's Encrypt.
- `Server::acme(directoryUrl, email, names, directory)` uses another authority. Try yours first with Let's Encrypt's staging one, `https://acme-staging-v02.api.letsencrypt.org/directory`.
- With several servers behind one name, get the certificate elsewhere, and use `Server::certificate`.

<!-- en: 025b4bf048 todo -->
### Access log

`server.accessLog()` writes a line through [`Log`](#log-module) for every request, once it is answered:

```text
2026-12-22T09:25:23.120+09:00 INFO  request id=5f0c2a91b3d4e687 method=GET path=/todos/7 status=200 ms=3 bytes=41 client=127.0.0.1
```

- `ONION_LOG_FORMAT=json` makes each line a JSON object, for a log collector.
- A status of 500 or more is a warning, so `ONION_LOG=warn` shows only those.
- An exception from a handler is an error line with its stack trace and the same `id`.
- `req.id()` gives the `id`, to put on your own lines: `Log::info("paid", ["id": req.id()])`. After `server.behindProxy(true)` it is the proxy's `X-Request-Id`, if there is one.
- `cut=true` means that the client was gone before the answer was out. A `refused` line is a connection that sent no valid request.
- The query, the headers and the cookies are left out, since they may hold secrets.

<!-- en: ef024d7ddd todo -->
### Metrics

`server.metrics()` returns counts and timings as the text Prometheus reads. Serve it where only your monitoring can reach it, such as a second server on `localhost`:

```onion
Server::start("localhost", 9100).get("/metrics") { req -> Server::text(server.metrics()) }
```

| Metric | Says |
|---|---|
| `http_requests_total` | answers, by `method`, `route` and `status` |
| `http_request_duration_seconds` | a histogram of how long they took, by `method` and `route` |
| `http_requests_refused_total`, `http_requests_cut_total` | malformed or slow requests; clients gone too early |
| `http_requests_in_flight`, `http_requests_waiting` | requests now; those waiting for `maxConcurrent` |
| `http_connections_open`, `http_websockets_open` | connections now |
| `jvm_heap_used_bytes`, `jvm_heap_max_bytes` | memory |

`route` is the route's pattern, such as `/todos/:id`, so there are never more series than routes. Files are `(file)`, the pages of `spa` `(app)`, `handleAll` `(other)`, and everything else `(none)`.

<!-- en: 3f8d9e45c5 todo -->
### Limits

| Limit | What happens past it |
|---|---|
| 64 handlers at once; `server.maxConcurrent(n)` changes it | further requests wait their turn |
| 10,000 open connections | a new one is closed |
| 2500 of them for one client; `server.maxConnectionsPerClient(n)` changes it | a new one is closed |
| no limit on requests; `server.limitRequests(600, 60L)` allows a client 600 a minute | 429 with `Retry-After` |
| 64 KiB of request line and headers | 431 |
| 10 s for the TLS handshake | the connection is closed |
| 30 s for the headers, and between requests on one connection | 408, or the connection is closed |
| a body that arrives slower than 1000 bytes a second, after a minute's grace | 408 |
| request bodies being received that fill a quarter of the heap | 503 |
| a client that takes less than 64 KiB of a longer answer in a minute | the connection is closed |

- Raise `maxConcurrent` when handlers mostly wait for a database or another service.
- A slow client holds a connection, but never a handler's turn.
- **On Java 24 or later, thousands of connections at once cost little:** they get virtual threads.
  - Short handlers run on them too. At least one processor is always kept free of handlers, so a long calculation holds up nobody.
  - When calculations elsewhere, such as in `Future::async`, take all processors, the server adds threads within about half a second.
  - `ONION_JAVA_OPTS=-Donion.server.virtualThreads=false` turns them off. On Java 21 to 23, `=true` turns them on, which helps with hundreds of busy connections; calculations in `Future::async` can then hold up the server.
- A client is an IPv4 address, or an IPv6 /64 network. An office or a phone network may share one address, so leave some room.
- After `server.behindProxy(true)`, connections are not counted by client, and `limitRequests` goes by `X-Forwarded-For`.
- The limit on connections spares this machine itself, unless you set it.

<!-- en: 5a48f7bf29 todo -->
### Response

| Function | Response |
|---|---|
| `Server::text`, `Server::json`, `Server::html` | 200 with text of that type |
| `Server::bytes(content, contentType)` | 200 with bytes |
| `Server::file(path)` | 200 with one file, sent from disk |
| `Server::notFound()` | 404 |
| `Server::status(code, body)` | anything else |
| `throw Server::failure(code, message)` | an error, from however deep in a handler, as problem JSON |

`Server::file` serves exactly the path it is given. To let a client choose the file, use `files`.

Responses are immutable, so `withStatus`, `withHeader` and `withCookie` hand back a new one:

```onion
val r = Server::json("{\"a\":1}").withStatus(201).withHeader("X-Test", "yes")
```

Building a response touches no socket, so a handler can be tested on its own: read the answer back with `status()`, `body()`, `bytes()` and `header(name)`.

<!-- en: fbaa30d251 todo -->
### Cookies

```onion
val signedIn = Server::text("hi").withCookie("sid", token)
val forAnHour = Server::text("hi").withCookie(Server::cookie("sid", token).maxAgeSeconds(3600).secure(true))
val signedOut = Server::text("bye").withoutCookie("sid")
```

- By default a cookie lasts until the browser closes, covers every path, and is `HttpOnly` and `SameSite=Lax`.
- `Server::cookie` returns a `Server.Cookie`. Its steps are `maxAgeSeconds`, `path`, `domain`, `secure`, `httpOnly` and `sameSite`.
- `req.setCookie(cookie)` sets one from a handler that returns no `Response`.
- The value may be any text. What a cookie cannot hold is percent-encoded, and `req.cookie` decodes it.

<!-- en: f1042f4b6c todo -->
### WebSocket

`server.webSocket(path) { socket -> ... }` routes a connection on which both sides send whenever they like:

```onion
server.webSocket("/rooms/:id") { socket ->
  if !rooms.contains(socket.param("id")) { throw Server::failure(404, "no such room") }
  socket.send("welcome")
  socket.onText { text -> socket.send("you said " + text) }
  socket.onClose { println("gone") }
}
```

| Method | Does |
|---|---|
| `send(text)`, `send(bytes)` | sends a message and returns at once; a client too slow to keep up is disconnected |
| `onText { text -> }`, `onBytes { bytes -> }` | runs for each message, one after another |
| `onClose { }` | runs once, however the connection ended |
| `close()`, `isOpen()` | ends it; whether it still takes messages |
| `request()`, `param(name)` | the request that opened it |

- The handler runs before the connection opens, and may refuse it by throwing `Server::failure`.
- A page of another origin is refused with 403, since its browser would send the user's cookies along.
- A message is at most as long as `maxBodySize` allows.
- To push typed values to a page, use `events` of `WebApi`, which does all this for you.

<!-- en: ce1baec548 todo -->
### Filters

`server.use { req, next -> ... next.handle(req) ... }` runs around every request. The first one added is the outermost. A filter may answer by itself, or change what `next` answered.

<!-- en: f798451c45 todo -->
### WebApi

`server.api("/api")` returns a `WebApi`, a JSON API whose handlers deal in records:

```onion
val api = server.api("/api")
api.get("/todos").returns(Todo::doc().list()) { req -> store.all() }
api.post("/todos").takes(Draft::doc()).returns(Todo::doc()) { req, draft -> store.add(draft) }
api.delete("/todos/:id").runs { req -> store.remove(req.longParam("id")) }
```

| Method | Does |
|---|---|
| `get`, `post`, `put`, `patch`, `delete` | starts a route; `takes`, `returns` and `runs` finish it |
| `query(shape)` | after `get(path)` and the like: hands the query parameters to the handler as a record |
| `events(path, shape)` | a feed; `send(value)` pushes to every page listening, `listeners()` counts them. A trailing `{ req -> ... }` may refuse a listener by throwing |
| `events(path, shape, query)` | the same, for pages that send typed query parameters; the check is `{ req, query -> ... }` |
| `feed.send(value) { page -> ... }` | pushes only to the pages the condition picks, by `page.param("id")` for one |
| `feed.onOpen { page -> ... }`, `feed.onClose { page -> ... }` | runs when a page starts to listen, and once it is gone; `page.send(value)` sends to that page only, `page.request()` is its request |
| `typescript()`, `javascript()` | the browser's client, with and without types |
| `allowOrigin(origin)` | lets an app served from another origin call the API |

The client is also served as `client.js` under the prefix. The guide is [Web Apps](../guide/web-apps.md).

<!-- en: 9937bd624b todo -->
### Sessions

`Sessions[T]` remembers who is signed in, by a cookie. `T` is what a session holds, such as a user's id:

```onion
val logins = new Sessions[String]()
logins.start(req, "ali")                 // signs in, and sets the cookie
val name: String? = logins.find(req)     // null when nobody is signed in
val sure: String = logins.require(req)   // or answers 401
logins.end(req)                          // signs out
```

| Method | Sets |
|---|---|
| `lifetimeSeconds(n)` | how long an unused session lasts; two weeks unless set |
| `cookieName(name)` | the cookie's name; `sid` unless set |
| `secure(true)` | `Secure` on the cookie always, not only behind HTTPS |

Sessions are kept in memory unless a store is given:

- `new Sessions[String](Sessions::database(db))` keeps them in a database, so they outlive a restart.
- `Sessions::database(db, shape)` keeps a record; a third argument names the table.
- A `Sessions.Store` of your own keeps them anywhere else.

<!-- en: 45b6797439 todo -->
### RateLimit

`new RateLimit(times, seconds)` limits how often something may be tried, counted for each key:

| Method | Does |
|---|---|
| `take(key)` | counts a try; one too many is a 429 with `Retry-After` |
| `tryTake(key)` | the same, returning `false` instead |
| `clear(key)` | starts the key over |

`req.clientAddress()` makes a good key. After `server.behindProxy(true)` it is the address the proxy reports, not the proxy's own.

---

<!-- en: 5757284868 todo -->
## Archive

Zip and gzip. Tar is not here: it needs a dependency, and these two are what the JDK can do on its own.

```onion
Archive::zip("out.zip", ["a.txt", "b.txt"])
Archive::zipDir("site.zip", "site")          // keeps paths relative to "site"
val names = Archive::entries("out.zip")      // without extracting
val written = Archive::unzip("out.zip", "extracted")

Archive::gzipFile("big.log", "big.log.gz")   // streams, rather than reading it all in
Archive::gunzipFile("big.log.gz", "big.log") // and the reverse
val bytes = Archive::gunzip(Archive::gzip(text.getBytes()))
```

**Extraction refuses to write outside the target directory.** An entry named `../../.ssh/authorized_keys` is the standard "zip slip" attack, and an extractor that resolves entry names naively writes exactly where it is told; this throws instead, naming the entry.

**`unzip` always returns absolute paths**, even when `targetDir` was given as a relative path: it is resolved against the current directory and normalized before any entry is written.

Entries are written with a fixed timestamp, so zipping the same inputs twice produces the same bytes — an artefact that differs run to run cannot be checksummed or cached.

---

<!-- en: aeeaa450f8 todo -->
## Concurrent

Threads, and the pieces needed to use them safely. `Future` could already run one thing off the current thread, but there was no way to bound how many run at once, to share a counter between them, to hold a lock, or to hand work from one to another.

`Concurrent` has no virtual threads on purpose: they need Java 21, and Onion targets 17.

<!-- en: 54cea682c6 todo -->
### Pool

```onion
val pool = Concurrent::pool(4)                     // or Concurrent::pool() for one per CPU
val bodies = pool.mapAll(urls, (u) -> Http::get(u))
pool.close()
```

`mapAll` returns results **in the input's order**, not in the order they finished — output that depends on timing is output you cannot test. A failing element is reported once every task has settled, so one bad input cannot leave workers running behind a caller that has already given up. `submit(f)` returns a `Future` for a single piece of work.

Pool threads are daemons, so a pool someone forgot to close cannot keep the JVM alive after `main` returns. `close()` is still the right thing to call; `awaitClose(millis)` waits for work in flight.

Full API:

- `Concurrent::cpus()` - processors available on this machine (what `Concurrent::pool()`, with no argument, sizes itself to)
- `pool.size()` - how many threads this pool has
- `pool.submit(f)` - runs `f` on a worker, returns a `Future`
- `pool.mapAll(items, f)` - see above
- `pool.close()` - stops accepting work and interrupts what is running; idempotent
- `pool.awaitClose(timeoutMillis)` - stops accepting work and waits for what is running; returns whether everything finished within the timeout

<!-- en: 93c890d766 todo -->
### Repeated work

```onion
val cleanup = Concurrent::every(60000L) { store.purge() }   // now, then a minute after each run ends
cleanup.close()                                             // waits for the run in progress
```

- The runs take place on one thread, so two never overlap.
- A run that throws is logged as an error, and the next one still takes place.
- `close()` never interrupts a run. `awaitClose(timeoutMillis)` waits no longer than the timeout, and returns whether the work has ended.
- The body may call `close()` itself: that run is then the last.
- `isClosed()` tells whether it was closed. The thread is a daemon and does not keep the program alive.

<!-- en: e842fde3a2 todo -->
### Counter, Lock, Channel

```onion
val hits = Concurrent::counter()
hits.increment()

val lock = Concurrent::lock()
lock.withLock { /* … */ }         // releases even if the body throws

val chan: Concurrent.Channel[String] = Concurrent::channel(16)   // bounded on purpose
chan.send("work")                   // chan.send(42) is a compile error
val item = chan.receiveTimeout(1000) // a String?, null rather than blocking forever
```

Prefer `withLock` to `acquire`/`release`: a body that throws between a manual pair leaks the lock and every other thread waits forever. A channel is bounded because an unbounded one hides a producer outrunning its consumer until memory runs out, and it refuses `null`, which would be indistinguishable from an empty receive.

Full API:

- `Concurrent::counter()` / `Concurrent::counter(initial)`
- `counter.get()` / `counter.increment()` / `counter.decrement()` / `counter.add(delta)` / `counter.set(next)`
- `counter.compareAndSet(expected, next)` - sets the value only if it still equals `expected`
- `Concurrent::lock()`
- `lock.withLock(body)` - see above
- `lock.acquire()` / `lock.release()` - the manual pair `withLock` exists to avoid
- `lock.tryAcquire()` - takes the lock only if it is free; returns whether it was taken
- `lock.isHeld()` - whether the lock is currently held
- `Concurrent::channel(capacity)` - a `Channel[T]`; name `T` with the declared type (`val c: Concurrent.Channel[String] = ...`) or `Concurrent::channel[String](capacity)`. Left unnamed, the channel takes any value and `receive()` gives an `Object`
- `chan.send(item)` / `chan.trySend(item)` - blocks while full vs. returns false instead
- `chan.receive()` / `chan.receiveTimeout(timeoutMillis)` - blocks until something arrives (null once the channel is closed and drained) vs. returns null after the timeout
- `chan.size()` / `chan.isEmpty()`
- `chan.close()` / `chan.isClosed()` - refuses further sends, also one that waits for room; what is already queued can still be received, then `receive()` returns null
- `chan.drain()` - everything queued right now, leaving the channel empty

---

<!-- en: 6094fc3998 todo -->
## Retry

Tries again what fails now and then, such as a call over the network (`onion.Retry`).

```onion
val page = new Retry(3).run { download(url) }        // three tries at most
```

- When the last try fails, its exception is thrown.
- It waits 200 ms before the second try, then twice as long each time, but never more than 30 seconds.
- Each wait is up to half shorter at random, so many programs do not come back at the same moment.
- `new Retry(5, 100L)` starts with 100 ms. `new Retry(5, 100L, 2000L)` waits two seconds at most.

`onlyIf` says which exceptions are worth another try. Another one is thrown at once:

```onion
val text = new Retry(3).onlyIf((e) -> e is java.io.IOException).run { download(url) }
```

`runUntil` is for a call that returns its failure. After the last try it gives what came back:

```onion
val reply = new Retry(3).runUntil(() -> Http::request("GET", url).send()) { r -> r.isOk() }
```

Retry only what may safely run twice. An order may have arrived even when its answer did not.

<!-- en: 83ca616e75 todo -->
## Cache

Keeps results that are slow to get (`onion.Cache`), up to a number of entries and for a limited time.

```onion
val users = new Cache[Long, String](1000, 60000L)    // 1000 entries, each for a minute
val name = users.get(42L) { loadName(42L) }          // loads it only when it is not there
```

- Threads may share a cache. When several ask for a missing key at once, one loads and the others wait for its result.
- When it is full, the entry not used for the longest time goes.
- `new Cache[K, V](1000)`, without a time, keeps an entry until it is pushed out.
- A load that throws is not kept, so the next `get` tries again.

| Method | What it does |
|---|---|
| `cache.get(key) { ... }` | The value, loaded when it is missing or too old |
| `cache.find(key)` | The value, or `null` when it is missing |
| `cache.put(key, value)` | Keeps a value |
| `cache.remove(key)`, `cache.clear()` | Forgets one key, or all |
| `cache.size` | How many entries it holds |

<!-- en: 76ba666012 todo -->
## Db

SQL over JDBC. The driver is not bundled — it is whatever the project declares:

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

`Db::connect(url)` also has a credential-less, one-argument form for databases that need none (SQLite, H2): `Db::connect("jdbc:sqlite:local.db")` is `Db::connect(url, null, null)`.

Values are always **bound**, never pasted into the SQL, so `WHERE name = ?` is safe with any name and there is no way to build the string by accident.

A transaction commits when the body returns and rolls back when it throws, then rethrows. It returns what the body returns: `val id = db.transaction { t -> t.insert("...") }`. There is no `begin`/`commit` pair to forget: a body that throws between a manual pair leaves the connection holding an open transaction, and the next unrelated statement joins it.

A row is a `Map` from column label to value, in the order selected — the label, so `SELECT x AS y` gives `y`. Two columns sharing a label is refused rather than silently losing one; alias one with `AS`. A column is found by name in any case: H2 reports `ID` for `select id`, and `row["id"]` still reads it.

<!-- en: 103a72ecc8 todo -->
### Rows as records

`queryAs` reads each row into a record, and `queryOneAs` reads the first one or returns null:

```onion
record User(id: Long, name: String, age: Int?, createdAt: java.time.LocalDate)

val users: List[User] = db.queryAs(User::class, "SELECT * FROM users")
val one: User?        = db.queryOneAs(User::class, "SELECT * FROM users WHERE id = ?", 7)
```

- A component reads the column of the same name, ignoring case and `_`: `createdAt` reads `created_at`. Other columns are ignored.
- These are errors that name the column and the component: no such column, a NULL for a component that is not `T?`, and a value that does not fit the type (3000000000 for an `Int`).
- A component may be a number, `String`, `Boolean` (0 and 1 count, for SQLite), an enum read by name, `LocalDate`, `LocalDateTime`, `Instant`, or the driver's own type.

<!-- en: 406eb23575 todo -->
### Connection pools

A `Conn` belongs to one thread. For a server, or any code on several threads, use a pool:

```onion
val db = Db::pool("jdbc:postgresql://localhost/app", "user", "secret", 20)   // at most 20 connections

db.query("SELECT * FROM users")                    // borrows a connection for this call
db.transaction { conn -> conn.update("...") }      // one connection for the whole body
val n = db.withConnection { conn -> conn.queryValue("SELECT 1") }
db.close()
```

- Inside a `transaction` or `withConnection` body, use the connection it is given. A call on the pool there takes a second connection, outside the transaction.
- When every connection stays in use for 30 seconds, the call fails.
- Without a size, `Db::pool(url)` and `Db::pool(url, user, password)` hold at most 10.

<!-- en: 87d5b6dded todo -->
### Schema migrations

A migration is a class that extends `Migration`. A project keeps one in each file of `db/migrate`, and [`onion db:migrate`](../tools/project-cli.md#onion-generate-migration-onion-db) runs them. The [database guide](../guide/database.md#change-the-schema) starts from the beginning.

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

`createTable` adds the key column `id` itself. `createTableWithoutId` does not.

| In the block of `createTable` | Column |
|---|---|
| `string` (`limit`, 255 by default), `text` | text |
| `integer`, `bigint`, `float`, `decimal` (`precision`, `scale`) | numbers |
| `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` | the database's own type for it |
| `column(name, "tsvector")` | a type written as the database spells it |
| `references("user")` | `user_id` and an index on it; `foreignKey = true` checks that the user exists |
| `timestamps()` | `created_at` and `updated_at`, set when the row is inserted |
| `index(["a", "b"])` | an index, not a column |
| `foreignKey("boss_id", "users")` | a foreign key of a column above |
| `primaryKey(["a", "b"])` | the key of a table made with `createTableWithoutId` |

- Every column takes `nullable = false`. Most take `default = ...`; `sql("...")` as a default is SQL.
- `string`, `integer`, `bigint`, `uuid` and `column` take `unique = true`.

| In `change` | A rollback |
|---|---|
| `createTable`, `createTableWithoutId` | drops the table |
| `renameTable`, `renameColumn` | gives the old name back |
| `addColumn(table, name, type, ...)`, `addTimestamps(table)` | removes the column |
| `addIndex(table, columns)`, `addReference(table, name)`, `addForeignKey(table, toTable)` | removes it |
| `removeIndex`, `removeReference`, `removeForeignKey` | adds it again, with the options given |
| `removeColumn(table, name, type, ...)`, `dropTable(table) { t -> ... }` | makes it again, without its data |
| `changeColumnNull(table, name, nullable)`, `changeColumnDefault(table, name, from, to)` | sets the old one |
| `reversible { dir -> dir.up { ... }; dir.down { ... } }` | runs `down` |
| `removeColumn(table, name)`, `dropTable(table)`, `changeColumn`, `execute(sql)`, `db()` | is an error, before anything changes |

For the last row, write `up` and `down` in place of `change`, or use `reversible`. `db()` is the connection, to read or change rows.

- **Each migration is one transaction.** When it fails, PostgreSQL and SQLite undo all of it. MySQL, MariaDB and H2 cannot undo a schema change: keep one change in a migration there.
- **A statement that refuses a transaction**, such as PostgreSQL's `CREATE INDEX CONCURRENTLY`, goes into a migration of its own with `override def transactional(): Boolean = false`.
- **The table `schema_migrations`** has the versions that ran. A migration older than the last one, which arrives with a merged branch, still runs.
- **SQLite cannot change a column** or add a foreign key to a table that exists. `changeColumn`, `changeColumnNull`, `changeColumnDefault` and `addForeignKey` are errors there. MySQL has no `changeColumnNull`: use `changeColumn`.

A program runs the migrations it was built with, or ones it holds itself:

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

<!-- en: 5283c1715b todo -->
### Schema and seeds

`db/schema.on` holds the class `DbSchema`, which extends `Schema`. `onion db:migrate`, `db:rollback` and `db:migrate:redo` write it from the tables of the database. `db/seeds.on` holds your class `DbSeeds`, which extends `Seeds`.

```onion
db.loadSchema()                            // the tables of db/schema.on, on a Conn or a Pool
db.migrate()                               // only what is newer than the schema
db.seed()                                  // db/seeds.on

new Migrations(conn).schema()              // the source of db/schema.on, from the tables now
```

- **`loadSchema` wants an empty database.** It never drops a table.
- **The seeds are one transaction.** In `run`, `db()` is the connection and `insertOnce(table, key, others)` adds a row unless one with the columns of `key` is there.
- **What the schema has:** tables, columns, keys, foreign keys and indexes, also those with a condition or an expression. It leaves out views, triggers, checks, computed columns, and the enums and extensions of PostgreSQL. A project that needs them runs its migrations instead: `onion db:migrate --no-dump`.
- **Load it into the kind of database it came from.** A type that Onion has no name for is written as that database spells it.

<!-- en: d4f8d0d53b todo -->
### One type for both

`Db.Session` is the interface of both `Conn` and `Pool`: take a `Db.Session` in a class that only runs statements, and a test can pass a single connection.

---

<!-- en: 089c53ed06 -->
## Regex

正则表达式工具。

<!-- en: 7d6132c571 -->
### 匹配

```
Regex::matches(input, pattern): Boolean   // Entire string matches
Regex::find(input, pattern): Boolean      // Pattern found anywhere
```

<!-- en: f854518a7e -->
### 提取

```
Regex::findAll(input, pattern): List[String]
Regex::findFirst(input, pattern): String
Regex::groups(input, pattern): List[String]   // First match groups
Regex::groupsAll(input, pattern): List[List[String]]  // All matches groups
```

<!-- en: c784f67561 -->
### 替换

```
Regex::replace(input, pattern, replacement): String
Regex::replaceFirst(input, pattern, replacement): String
```

`replacement` 不是普通文本，而是遵循 `java.util.regex.Matcher` 的替换语法：`$1`、`$2` 等会插入捕获组，而字面的 `$` 必须以 `\$` 的形式传给 Java。在 Onion 的字符串字面量中，这个反斜杠本身需要转义，所以请写 `\\$`。（只写 `"\$"` 是编译错误：不支持 `\$` 这种转义。）

```
Regex::replace("2024-05", "(\\d+)-(\\d+)", "$2/$1")   // "05/2024"
Regex::replace("a.b", ".", "\\$")                      // "$$$"  -- literal dollar signs
```

用函数计算每次替换的内容。它接收匹配的各个组，下标 0 是整个匹配，返回的结果原样插入：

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
### 在字符串上调用

`Regex` 不给字符串添加方法：请写 `Regex::findAll(s, p)`，而不是 `s.findAll(p)`。Java 的 `String` 有四个方法与这里的函数同名，但行为不同：

| 在值上调用 | 作用 | `Regex::` 形式 |
|---|---|---|
| `s.replace(a, b)` | 把 `a` 当作普通文本 | 把 `a` 当作正则表达式 |
| `s.split(p)` | 返回 `String[]`，丢弃末尾的空字段 | 返回 `List`，保留空字段 |
| `s.matches(p)`, `s.replaceFirst(p, r)` | `s` 来自 Java 且为 `null` 时抛出 `NullPointerException` | 返回 `false` 和 `""` |

```
"a1b22c333".replace("\\d+", "-")          // "a1b22c333": there is no text \d+ in it
Regex::replace("a1b22c333", "\\d+", "-")  // "a-b-c-"
```

<!-- en: 46cc5f0e26 -->
### 整体匹配

```
Regex::matchGroups(input, pattern): List[String]
```

**整个** `input` 匹配时返回各个组，否则返回 `null`。下标 0 是第 1 组，没有参与匹配的组是 `""`。模式 `case re"..." (a, b) =>` 使用的就是它。

```
Regex::captureGroup(input, pattern, group): String?
```

单个组的文本，或者 `null`。第一个组的编号是 1。输入不匹配时为 `null`，模式的那一部分不存在时也为 `null`，因此可以区分“不存在”和“为空”。`record ... from re"..."` 的 `T?` 组件使用的就是它。

<!-- en: d0e52ee92d -->
### 接受 Pattern 字面量的重载

`re"..."` 字面量是 `java.util.regex.Pattern`。上面的每个方法都可以用它代替文本：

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
### 示例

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

`Map` 在 `java.util.Map` 自己的方法之外拥有的方法，以及两个用来构造映射的 `List` 方法。它们在 prelude 中用 Onion 写成，无需导入。接收者不能是 `null`。它们取代了 `onion.Maps` 类，见[迁移到 1.0](../migration/pre-1.0.md)。

<!-- en: 325e0125f8 -->
### 构造

```onion
val m: Map[String, Int] = ["a": 1, "b": 2]   // a LinkedHashMap: insertion order, mutable
val empty: Map[String, Int] = [:]            // empty, mutable
```

<!-- en: 0877de1944 -->
### 访问

| 调用 | 结果 |
|------|--------|
| `m.getOrElse("x") { compute() }` | 该键的值；只有键不存在时才运行代码块 |
| `m.getOrPut("x") { make() }` | 该键的值；没有时运行代码块，并把结果存入。代码块可以使用这个映射本身，递归的记忆化就是这样做的 |
| `m.keys()` | 按顺序排列的键的 `List`；它是与映射无关的快照 |
| `m.toList()` | 按顺序排列的条目 `List[Map.Entry[K, V]]` |
| `m.getOrDefault("x", 0)` | `java.util.Map` 自己的方法 |
| `m.values()` | `java.util.Map` 自己的方法：映射的实时视图，不是快照 |

<!-- en: 32a5d5582d -->
### 变换

结果映射保持接收者的迭代顺序。

```onion
m.mapValues((v: Int) -> v * 2)                 // same keys, new values; mutable
m.mapKeys((k: String) -> k.toUpperCase())      // new keys; mutable. Equal new keys: the later entry wins
m.filter((k: String, v: Int) -> v > 0)         // the accepted entries; mutable
m.filterKeys((k: String) -> k.startsWith("a")) // by key; mutable
m.filterValues((v: Int) -> v > 0)              // by value; mutable
m.invert()                                     // keys and values swapped; mutable
m.mapMap((e) -> new AbstractMap.SimpleEntry[Int, String](e.getValue(), e.getKey()))   // a new Map of what f makes of each entry; mutable
m.map((k: String, v: Int) -> k + "=" + v)      // one value per entry, as a mutable List
m.toList((k: String, v: Int) -> k + "=" + v)   // the same as map
m.forEach((k: String, v: Int) -> println(k))   // java.util.Map's own method
```

尾随 lambda 不需要参数类型：`m.map { k, v -> k + "=" + v }`。

<!-- en: 4aa4b8ba7c -->
### 查询

```onion
m.count((k: String, v: Int) -> v > 0)          // how many entries are accepted
m.anyEntry((k: String, v: Int) -> v < 0)       // true if at least one is accepted
m.allEntries((k: String, v: Int) -> v >= 0)    // true if every one is accepted (true when empty)
```

<!-- en: 6416c9981f -->
### 由列表构造

```onion
xs.groupBy((x: Item) -> x.category())   // Map[K, List[Item]]; the map and its lists are mutable
xs.countBy((x: Item) -> x.category())   // Map[K, Int] of frequencies; mutable
```

键按首次出现的顺序排列。两者也都能用于数组。

<!-- en: 52e528e4fd -->
### 合并

每个方法都返回可以修改的新映射，接收者保持不变。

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

有三个参数的 `m.merge(key, value, f)` 是 `java.util.Map` 自己的方法，它会修改 `m`。

---

<!-- en: a59d3c15c1 -->
## Set 的方法

`Set` 在 `java.util.Set` 自己的方法之外拥有的方法。它们在 prelude 中用 Onion 写成，无需导入。接收者不能是 `null`。它们取代了 `onion.Sets` 类，见[迁移到 1.0](../migration/pre-1.0.md)。

<!-- en: 6b62b8521f -->
### 构造

```onion
val a = Set::of(1, 2, 3)               // unmodifiable (java.util.Set)
val b = new HashSet[Int]()             // empty, mutable
val c = [1, 1, 2, 3].toSet()           // distinct, first-seen order, mutable
a.toList()                             // back to a List: mutable, iteration order
```

<!-- en: e01a39acf5 -->
### 集合运算

结果集合保持接收者的迭代顺序。

| 调用 | 结果 |
|------|--------|
| `a.union(b)`, `a + b`, `a.plus(b)` | 任一集合中的所有元素；可以修改 |
| `a.intersection(b)` | 两个集合共有的元素；可以修改 |
| `a.difference(b)`, `a - b`, `a.minus(b)` | 在 `a` 中而不在 `b` 中的元素；可以修改 |
| `a.symmetricDifference(b)` | 只在其中一个集合中的元素；可以修改 |
| `a.isSubsetOf(b)` | `a` 的每个元素都在 `b` 中时为 `true` |
| `a.isSupersetOf(b)` | `b` 的每个元素都在 `a` 中时为 `true` |
| `a.isDisjoint(b)` | 两个集合没有共同元素时为 `true` |
| `a.containsAll(b)` | `java.util.Set` 自己的方法；参数为 `null` 时抛出 `NullPointerException` |

<!-- en: ba79cbbc59 -->
### 函数式操作

```onion
a.map((x: Int) -> x * 2)               // Set of the distinct results; mutable
a.filter((x: Int) -> x > 1)            // Set of the accepted elements; mutable
a.count((x: Int) -> x > 1)             // how many elements are accepted
a.any((x: Int) -> x > 2)               // true if at least one is accepted
a.all((x: Int) -> x > 0)               // true if every one is accepted (true when empty)
a.find((x: Int) -> x > 2)              // the first accepted element, or null
a.forEach((x: Int) -> println(x))      // java.lang.Iterable's own method
```

`map` 和 `filter` 把结果收集到 `LinkedHashSet` 中，因此保持元素首次产生的顺序。

---

<!-- en: 24a9b9c84c -->
## 下一步

- [语言规范](specification.md)：正式的语言规范
- [编译器架构](compiler-architecture.md)：编译器的内部结构
- [与 Java 互操作](../guide/java-interop.md)：使用 Java 库
