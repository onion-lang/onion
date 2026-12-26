<!-- en: 1e31a587ce -->
# 标准库

Onion 的标准库由内置的模块和接口组成，提供常用的功能。

<!-- en: 614d36526c -->
## 模块一览

| 领域 | 模块 |
|------|---------|
| **输入输出与系统** | `IO`（控制台）、`Terminal`（提问、颜色、进度）、`Files`（文件和路径）、`FileResource`（`file"…"` 字面量）、`Resources`（让 `file"…"`/`http"…"`/`re"…"` 字面量也能写成普通函数）、`System`、`Proc`（子进程）、`Args`（命令行）、`Cli`（自动命令行的运行时） |
| **网络** | `Http`（HTTP 客户端）、`Url`（逐部分处理地址）、`HttpResource`（`http"…"` 字面量）、`Net`（TCP 套接字）、`Server`（HTTP 服务器）、`WebApi`（面向单页应用的带类型 JSON API）、`Sessions`（谁已登录）、`RateLimit`（某件事可以尝试多少次） |
| **数据存储** | `Db`（通过 JDBC 使用 SQL） |
| **归档** | `Archive`（zip、gzip） |
| **并发** | `Future`、`Concurrent`（线程池、重复执行、计数器、锁、通道） |
| **集合** | [集合的方法](#collection-methods)（map/filter/fold、chunked/windowed、sumBy/maxBy）、[`Iterable` 的方法](#iterable-methods)、[`Map` 的方法](#map-methods)、[`Set` 的方法](#set-methods)、`Range`（`a..b`/`a..<b` 字面量的类型）、[`Lazy`](#lazy)（一次一个值）、`Pair`（两个各有类型的值） |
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

<!-- en: 47446c8cba -->
## Terminal 模块

供命令与运行它的人对话：提问、颜色和进度（`onion.Terminal`）。

```onion
val name = Terminal::ask("Project name?", "demo")            // an empty answer is "demo"
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }   // Int; asks again until it is one
val plan = Terminal::choose("Which plan?", ["free", "pro"])  // by number or by text
if Terminal::confirm("Delete 3 files?", false) { println("deleted") }
val key = Terminal::password("API key?")                     // not shown while typing
```

| 提问 | 结果 |
|---|---|
| `Terminal::ask(q)` | 非空的文本 |
| `Terminal::ask(q, preset)` | 输入的文本，或 `preset` |
| `Terminal::ask(q) { s -> ... }` | 代码块给出的值。得到 `null` 或 `IllegalArgumentException` 时会再问一次 |
| `Terminal::confirm(q)`, `Terminal::confirm(q, preset)` | 一个 `Boolean`，由 `y`/`yes`/`n`/`no` 得到 |
| `Terminal::choose(q, choices)`, `Terminal::choose(q, choices) { c -> label }` | 选项之一 |
| `Terminal::password(q)` | 输入的文本，原样返回 |

- 提问和进度写到标准错误，所以 `tool > out.txt` 只保留结果。
- 它们也能从管道读取：`yes | tool`。输入结束时，带预设值的问题采用预设值，其他问题抛出 `UncheckedIOException`。
- 输入或输出是管道或文件时，`Terminal::isInteractive()` 为 false。

<!-- en: 9351fd6a07 -->
### 颜色

```onion
println(Terminal::green("ok") + " " + Terminal::bold("3 files") + " " + Terminal::gray("(1.2 s)"))
println(Text::table([[Terminal::red("failed"), "2"], [Terminal::green("passed"), "40"]]))   // columns still line up
```

- `Terminal::red`、`Terminal::green`、`Terminal::yellow`、`Terminal::blue`、`Terminal::magenta`、`Terminal::cyan`、`Terminal::gray`、`Terminal::bold`、`Terminal::dim`、`Terminal::underline` 接受任何值，返回 `String`。
- 只有在终端上才会着色。`NO_COLOR=1` 关闭颜色，`FORCE_COLOR=1` 在管道中也启用颜色。
- `Terminal::useColor(false)` 供你自己的 `--no-color` 选项使用；`Terminal::useColor(null)` 恢复为由环境决定。`Terminal::usesColor()` 告诉你当前是哪一种。
- `Terminal::plain(text)` 会把颜色去掉。

<!-- en: 6a4e21f2b6 -->
### 进度

```onion
val files = ["a.txt", "b.txt"]
Terminal::progress("Copying", files) { f -> Thread::sleep(10L) }

try (val bar = Terminal::progress("Fetching", files.size)) {
  files.parallelMap(8) { f -> bar.step(); f.length() }
  bar.println("all fetched")              // a line above the bar
}
```

`Terminal::progress` 画出带剩余时间的进度条。没有终端时（例如在 CI 中）什么也不画。多个线程可以同时调用 `step()` 或 `step(n)`。`done()` 是目前的计数。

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

<!-- en: afc061556d -->
## 数值的方法 {: #number-methods }

`Int`、`Long` 和 `Double` 把常用的算术运算提供为方法，因此可以写成方法链。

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

<!-- en: 8828aa5fd1 -->
## Origin

文本中的一个位置（`onion.Origin`），使错误能够说明出在哪里。

- `source` 是任意文本：文件路径、URL、`"<stdin>"`。
- 行和列从 1 开始。列为 `0` 表示只知道行。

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

- `at(source, line, column)`：一个字符
- `atLine(source, line)`：一行，没有列
- `spanning(source, line, column, span)`：`span` 个字符

<!-- en: bbffcf46bf -->
### origin.onLine / origin.inSource

逐行读取文本时，位置是相对于那一行的。`onLine` 把它换成在整个文本中的行，`inSource` 把它换到另一个来源。

```onion
Origin::at("log.txt", 1, 3).onLine(40).describe()   // log.txt:40:3
```

<!-- en: e36b7dfd41 -->
### origin.describe

返回 `file:line:column`；只知道行时返回 `file:line`。编辑器可以据此跳转。`toString` 返回同样的内容。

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

<!-- en: 0c293c152f -->
## Outcome 与 Defect

读取外部数据的结果：一个值，或者无法读取的**全部**原因。`Outcome[T]` 是值或 `Defect`（缺陷）的列表，`isOk()` 和 `isBad()` 说明是哪一种。

`Defect` 说明三件事：

- 在文本中的位置：`origin()`，在 `hasOrigin()` 为 true 时可用
- 在值中的位置：`path()`
- 期望的内容和实际的内容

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
### 为什么不用 Result？

`Result` 在第一个错误处停止。当记录有三个字段出错时，`Outcome` 的 `zip` 会报告全部三个：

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

`bind` 在第一个错误处停止，因为下一步可能需要这个值。`do[Outcome]` 使用 `bind`。

<!-- en: f3f7dd11e0 -->
### 读取多个值

`all` 返回全部的值，或者全部的缺陷。如果读取成功的值本身就有用（例如日志文件），请使用 `values` 和 `defects`：

```onion
val os: List[Outcome[JInteger]] =
  [Outcome::ok(1), Outcome::bad(Defect::of("a", "Int", "x")), Outcome::ok(3)]

println(Outcome::values(os).size)    // 2
println(Outcome::defects(os).size)   // 1
println(Outcome::all(os).isOk())     // false
```

<!-- en: d53554cffa -->
### 嵌套读取与逐行读取的位置

`under` 在每个缺陷的路径前加上前缀。`onLine` 把一行之内的位置换成在整个文本中的行。

```onion
o.under("address")     // "city" becomes "address.city"
o.onLine(40)           // a defect at line 1 of a fragment becomes line 40 of the file
```

<!-- en: de35329e5b -->
## Shape

文本与带类型的值之间的对应关系（`onion.Shape`）。`Shape[T]` 把文本读成 `T`，大多数 shape 还能写回文本。[指南](../guide/shapes.md)从头讲起。

```onion
import { onion.Shape; onion.Shapes; onion.Outcome; }

val r = pointShape.parse("3,4")
if r.isOk() { println(r.get()) }
println(pointShape.print(pt))
```

<!-- en: 4846e113ac -->
### 有意区分的两条定律

```
L1  round-trip      parse(print(v)) == Ok(v)     guaranteed wherever print exists
L2  normalization   print(parse(t)) == t         false in general
```

第二条定律常常不成立：`"007"` 是正确的 `Int`，但写回时是 `"7"`。两条都满足的 shape 称为*无损*的。

<!-- en: 2979458d6c -->
### canPrint

返回 `print` 是否可用。分组之间有 `\s+` 的正则表达式只能读取，因为空白有许多种写法。

<!-- en: 4a5b67dfc0 -->
### printable

`printable(v)` 返回该 shape 能否写出 `v` 并读回同样的值。默认情况下所有值都可以。如果有些值不行，例如比列宽更长的名称，请重写它。

构建时会试用一些 `printable` 接受的样本值。读回后不相同的值是 **E0114**。

<!-- en: 9ea621455a -->
### describe

`describe()` 说明该 shape 读取什么，例如 `re"\d+-\d+"`。错误消息用它来称呼 shape。

<!-- en: 9fab0260a2 -->
### 组件的失败会累积

从 `"abc,def"` 读取两个 `Int` 组件会报告**两个**缺陷，而不只是第一个。

<!-- en: 4ec23a3029 -->
### 无损的 shape 与透镜

无损的 shape 修改文件中的一个值，其他字节全部保持不变。`isLossless()` 返回一个 shape 是否无损。

```onion
val r   = file"app.conf".readLossless(configShape).get()
val out = r.edit { v -> v.copy(port = 9090) }.render()
// diff app.conf out  ->  one changed line
```

| 调用 | 结果 |
|---|---|
| `shape.parseLossless(text)` | `Lossless[T]`：值，以及它周围的 `Residue`（注释、空白、键的顺序） |
| `r.value()`, `r.residue()` | 这两个部分 |
| `r.withValue(v)`, `r.edit { v -> ... }` | 换成另一个值后的结果 |
| `r.render()` | 还原成文本。只有你修改过的部分会重新写出 |
| `shape.printLossless(value, residue)` | 由这两者得到的文本。residue 必须来自同一个 shape |

文件开头的字节顺序标记（BOM）也会保留。

`Shapes::config` 和 `Shapes::yaml` 创建 `shape name = config` 和 `shape name = yaml` 背后的无损 shape。`Shapes::regex` 和 `Shapes::json` 创建 `shape name = re"..."` 和 `shape name = json` 背后的 shape。

`config` 文本每行一个 `key = value`：

- 以第一个 `=` 分开。它两边的空白可以随意，空行会被忽略。
- 以 `#` 开头的行是注释。值后面不能写注释：`host = a.com  # main` 会把 `host` 读成 `"a.com  # main"`。
- 值两端的空白会去掉。双引号可以保留空白：`name = "  padded  "`。引号内只有 `\"` 和 `\\` 是转义，因此 `\n` 仍是两个字符。
- 只有两端带空白或以 `"` 开头的文本，`print` 才会加上引号。
- 缺少结尾的 `"`，或中间有未转义的 `"`，都是 `Defect`。

<!-- en: 20c2177991 -->
### 结构化 JSON 与 JSON Schema

json shape 的组件可以是：

- 标量、枚举、`java.time` 的值、`BigDecimal`、`BigInteger`、`UUID` 或 `URI`
- 声明了 json shape 的记录
- 由以上类型组成的 `List[T]` 或 `Map[String, T]`
- 以上任意类型的 `T?`：键可以不存在，也可以是 `null`

内部的缺陷带有路径，例如 `actions[2].owner`。

`jsonSchema()` 以文本形式给出 json shape 的 JSON Schema。它适用于 LLM 的结构化输出：对象不允许多余的键，`required` 列出既不是 `T?` 也没有默认值的每个组件。

```onion
val schema = Json::parse(summaryShape.jsonSchema())   // embed in a request body
```

- 只有 json shape 的 `hasJsonSchema()` 为 true。其他 shape 的 `jsonSchema()` 抛出 `UnsupportedOperationException`。
- `shape.describe("owner", "Who does it")` 在 schema 中加入一个组件的说明。shape 中没有的名称会得到 `IllegalArgumentException`。
- `Shapes::ofClass(type)` 返回类所声明的 shape，或枚举、日期等的内置 shape。
- `Shapes::json(names, tags, nested, build, explode)` 不用记录就能创建 shape。它供编译器使用。

<!-- en: 5e3c5fd15e -->
### 组合方法

| 调用 | 结果 |
|---|---|
| `shape.eachLine(text)` | 每行一个 `Outcome[T]`，无论好坏。用 `Outcome::values` 和 `Outcome::defects` 分开 |
| `shape.lines()` | 每行一个值的 `Shape[List[T]]`；有一行出错就失败 |
| `shape.sepBy(separator)` | 由分隔符隔开的值的 `Shape[List[T]]`；有一个值出错就失败 |
| `shape.list()` | JSON 数组的 `Shape[List[T]]`，仅用于 json shape |
| `shape.xmap(forward, backward)` | 通过双向的两个函数得到另一种类型的 shape |
| `shape.orElse(other)` | 自己读取失败时用 `other` 读取，写出时用自己 |

<!-- en: adffaadfc7 -->
## Scalars 模块

严格地读取数字和布尔值（`onion.Scalars`）。Onion 为 `from re"..."` 和 `shape` 派生的解析器使用它。

<!-- en: 84b77bd3ee -->
### 为什么不用 `Boolean::parseBoolean`？

`Boolean::parseBoolean` 把 `"true"` 以外的一切都变成 `false`，包括 `"yes"` 和 `"1"`。`Scalars::toBoolean` 则会抛出异常：

```onion
Scalars::toBoolean("TRUE")     // true
Scalars::toBoolean("false")    // false
Scalars::toBoolean("yes")      // throws IllegalArgumentException
Scalars::isBoolean("yes")      // false -- check before you call toBoolean
```

<!-- en: 4fe91e5b29 -->
### Scalars::read

按标签所指的类型读取文本：`String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、`Short` 或 `Byte`。错误的文本得到 `Defect`，而不是异常：

```onion
import { onion.Scalars; onion.Outcome; }

val port: Outcome[Object] = Scalars::read("Int", "8080", null, "port")
println(port.get())                                    // 8080

val bad: Outcome[Object] = Scalars::read("Int", "http", null, "port")
println(bad.defects().get(0).describe())                // port: expected Int, found http
```

第三个参数是文本的 `Origin` 或 `null`。第四个是缺陷中写明的路径。

<!-- en: 276dbd6898 -->
### Scalars::coerce

对已经读取的值（例如来自 `Json` 或 `Yaml`）做同样的事。种类不同的值是缺陷：

```onion
Scalars::coerce("Int", 8080, null, "port")        // Outcome::ok(8080)
Scalars::coerce("Int", "8080", null, "port")      // Outcome::ok(8080) -- numeric string still parses
Scalars::coerce("Int", [1, 2], null, "port")      // a defect: expected Int, found an array
```

<!-- en: fb4e7c0cc6 -->
### Scalars::isStrictDecimal 与 Scalars::integral

`read` 和 `coerce` 所依据的两项检查。

```onion
Scalars::isStrictDecimal("1.5e3")   // true: sign, digits, fraction, exponent
Scalars::isStrictDecimal("NaN")     // false, like "Infinity", "1.5f" and "0x1p3"
Scalars::integral(42, 0L, 255L)     // 42
Scalars::integral(42.5, 0L, 255L)   // null: not a whole number
Scalars::integral(300, 0L, 255L)    // null: outside the range
```

- `isStrictDecimal(text)`：普通十进制数或科学计数法的数为 true。`null` 为 false。
- `integral(n, min, max)`：`n` 是 `[min, max]` 内的整数时，以 `Long` 返回，否则为 `null`。数字绝不会因溢出或截断变成另一个数。

<!-- en: 799dd66e80 -->
## 函数接口

用于 lambda 和闭包的内置函数类型。用箭头书写：`Int -> Int`、`(Int, Int) -> Int`、`() -> Int`，可为 null 时写作 `(Int -> Int)?`。在 Java 看来，它们是接口 `onion.Function0` 到 `Function10`。可以用 `f(args)` 调用，它是 `f.call(args)` 的简写。

<!-- en: 4f105d636d -->
### Function0

没有参数的函数：

```onion
val func: () -> Int = () -> { return 42; }
val result: Int = func()
```

<!-- en: c262a3065c -->
### Function1

有一个参数的函数：

```onion
val double: Int -> Int = (x: Int) -> { return x * 2; }
val result: Int = double(5)
```

<!-- en: cfe8a39d0b -->
### Function2

有两个参数的函数：

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val result: Int = add(3, 7)
```

<!-- en: ca6227d2c9 -->
### Function3 到 Function10

有 3 到 10 个参数的函数也是同样的写法。

<!-- en: 774910e20e -->
## 包装类

Java 中对应基本类型的类，名称以 `J` 开头。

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
## 常用的 Java 类

Java 标准库中经常使用的类。

<!-- en: cd55abbab6 -->
### String

字符串操作（无需导入）：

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

高效地构造字符串：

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

动态数组：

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

键值映射：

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

文件操作：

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

读取文本：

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

写入文本：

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

<!-- en: 50f8371691 -->
### 其他值的区间

两个端点不都是 `Int` 时，得到 `onion.Interval` 的某个类：

| 写法 | 类型 | 用于 `foreach` |
|---|---|---|
| `1L..n`（与 `Long` 并列的 `Int` 会被加宽） | `Interval.Longs` | 可以 |
| `'a'..'z'` | `Interval.Chars` | 可以 |
| `from..to`，两个 `LocalDate` | `Interval.Days` | 可以，一次一天 |
| `0.0..<1.0` | `Interval.Doubles` | 不可以 |
| 任何其他 `Comparable` 的两个值 | `Interval[T]` | 不可以 |

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 01-31, 02-01
(from..<from.plusDays(15)).step(7)      // once a week: a List of 01-30, 02-06, 02-13
(from..<from.plusDays(15)).size         // 15
0.5 in 0.0..<1.0                        // true
"m" in "a".."n"                         // true: any Comparable
```

- 它们都有 `start()`、`end()`、`isInclusive()`、`isEmpty()` 和 `contains(x)`，`in` 调用的就是最后这个。
- 能用于 `foreach` 的还有 `size`、`step(n)` 以及下面的方法。
- 两个端点之间没有顺序时，例如 `1.."x"`，是 E0000。
- 编译器为它们调用 `Interval::longs`、`Interval::doubles`、`Interval::chars`、`Interval::days` 和 `Interval::of`。`Interval::of(a, b, true)` 就是 `a..b`，`false` 则不含末端。

<!-- en: a485820ff8 -->
## Lazy

`xs.lazy` 把任何 `Iterable` 的值一个一个地给出，只在有人要下一个值时才计算（`onion.Lazy`）。当某一步很慢、值很多，或者值没有尽头时，请使用它：

```onion
val hit = (1..1000).lazy.map { id -> id * id }.find { n -> n > 50 }   // 64, after 8 steps
Lazy::iterate(1) { n -> n * 2 }.takeWhile { n -> n < 100 }.toList     // [1, 2, 4, 8, 16, 32, 64]
val fib = Lazy::iterate(new Pair(0, 1)) { (a, b) -> new Pair(b, a + b) }.map { (a, _) -> a }
fib.take(6).toList                                                    // [0, 1, 1, 2, 3, 5]

var page = 0
val rows = Lazy::generate { page++; if page > 3 { null } else { [page, page * 10] } }.flatMap { p -> p }
rows.toList                                                           // [1, 10, 2, 20, 3, 30]
```

- 以下步骤返回另一个 `Lazy`，此时还不做任何工作：`map`、`filter`、`filterNot`、`mapNotNull`、`flatMap`、`take`、`drop`、`takeWhile`、`dropWhile`、`distinct`、`chunked`、`zip`、`onEach`。
- `foreach` 和 `Iterable` 的其他所有方法才真正执行工作，每次都从头开始。`toList` 会保留结果。
- `Lazy::iterate(first) { x -> next }` 没有尽头。`Lazy::generate { ... }` 在第一个 `null` 处结束。`Lazy::of(xs)` 就是 `xs.lazy`。
- 对没有尽头的 Lazy，只能要求有答案的东西：`take(n)`、`find`、`first`、`any`。`toList` 或 `sum` 永远不会返回。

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

<!-- en: 02b1369ce9 -->
### 分组、排序及其他

它们的作用与 `List` 的同名方法相同。接收者保持不变。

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
r.isSorted()            // true; false when an element is greater than the next
r.average()             // 3.0
```

可能为 null 的元素，以及表格的行：

```onion
val found: List[Int?] = [1, null, 3]
val known: List[Int] = found.filterNotNull()    // [1, 3]
[[1, 2], [3, 4]].transpose()                    // [[1, 3], [2, 4]]; rows of different lengths throw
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

<!-- en: 49fd21b570 -->
## Result 模块

由 `onion.Result` 提供。

- `Result::ok(value)` / `Result::err(error)`
- `Result::ofNullable(value, errorIfNull)` / `Result::trying(operation)`
- `Result::all(results)`：按顺序给出包含所有值的 `Ok`，或第一个 `Err`：`Result::all(lines.map(parse))`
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

<!-- en: 8dcb41015d -->
### 时间限制

`f.timeout(limit)` 是一个 Future，如果 `f` 没有及时得到结果，它就以 `TimeoutException` 失败。与 `awaitTimeout` 不同，它不会阻塞任何东西，因此可以在链中给出应对：

```onion
val price: Future[Int] = Future::async { askShop() }
  .timeout(duration"2s")          // or timeout(2000L), in milliseconds
  .recover { e -> 0 }
```

任务本身不会停止，只是不再等待它的结果。

<!-- en: aa8c88ab94 -->
### 查询状态

```onion
f.isCompleted()  // true if done (success or failure)
f.isSuccess()    // true if completed successfully
f.isFailure()    // true if completed with error
```

这些方法是**非阻塞的**，报告的是 future *当前*的状态。因此，仍在运行的 future 的 `isSuccess()` 和 `isFailure()` 都是 `false`。要等待结果，请使用 `await()`/`getOrElse()`（或 `onSuccess`/`onFailure`/`recover`），不要轮询 `isFailure()`。

<!-- en: 0c0dba28b0 -->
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
Future::first(f1, f2, f3)  // or a List[Future[T]]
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

<!-- en: 9f6d727c0c -->
### Rand::sample

从列表中不放回地随机选出 `n` 个不同的元素：

```onion
val deck: List[String] = ["A", "B", "C", "D", "E"]
val hand: List[String] = Rand::sample(deck, 3)   // 3 distinct cards
```

`choice`、`shuffle` 和 `sample` 的最后一个参数可以是 `java.util.Random`。种子相同时，每次运行都会作出同样的选择：

```onion
val random = new java.util.Random(42L)
val order = Rand::shuffle(["A", "B", "C"], random)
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

<!-- en: ba6138c321 -->
## Strings 模块

字符串工具（`onion.Strings`，自动导入）：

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

大小写和检查：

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

文本的四个方法接受正则表达式字面量：

```onion
Strings::matches("a1", re"\w+")                       // true: the whole text; also "a1".matches(re"\w+")
Strings::findAll("a1b22", re"\d+")                    // ["1", "22"]
Strings::replaceAll("a1b22", re"\d+", "#")            // "a#b#"; `$1` is the first group
Strings::replaceAll("a1b22", re"\d+", (m) -> "<" + m[0] + ">")   // "a<1>b<22>"
```

字符有自己的检查方法：`c.isDigit()`、`c.isLetter()`、`c.isLetterOrDigit()`、`c.isWhitespace()`、`c.isUpperCase()`、`c.isLowerCase()`、`c.toUpperCase()`、`c.toLowerCase()`，以及 `c.digit()`：它把 `'7'` 的值作为 `Int` 返回（不是数字时为 -1）。`'a'.code()` 是 97。

整形与拆分：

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

<!-- en: d6828b2a70 -->
### 监视文件

`Files::watch(path)` 告诉你哪些文件有变化：可以是一个目录及其下的所有内容，也可以是一个文件：

```onion
Files::watch("src") { changes ->       // runs for each group of changes, and does not return
  println("changed: " + changes)       // changed: [main.on, util/text.on]
}
```

不给动作时，它给出一个 `FileWatcher`，在你要求时才等待：

```onion
try (val watcher = Files::watch("src")) {
  val changes = watcher.next()         // waits; the changed files, sorted
  val more = watcher.next(1000L)       // an empty list when nothing changes in a second
}
```

- 列表里是新增、修改或删除的文件，名称与 `Files::walk` 给出的相同。
- 一起保存的文件出现在同一个列表里。
- 以点开头的内容会被略去：`.git`、编辑器的交换文件。
- `watcher.close()` 会结束另一个线程中的 `next()`，结果是空列表。
- 在网络驱动器和容器的挂载目录中也能使用。它每秒大约查看文件十次，文件很多时次数更少。

<!-- en: 477fe20f4b -->
## Resources 模块

Onion 带前缀的字符串字面量背后的函数（`onion.Resources`）。它们在默认的静态导入列表中，所以这些工厂函数不加限定就能调用，与对应的字面量完全一样：

```onion
Resources::file(path)                  // same as file"path" / file(path), a FileResource
Resources::http(url)                   // same as http"url" / http(url), an HttpResource
Resources::re(pattern)                 // same as re"pattern" / re(pattern), a compiled Pattern
Resources::duration(text)              // same as duration"text" / duration(text), a java.time.Duration
```

`file"x"` 会改写成不加限定的调用 `file("x")`；路径是变量时，直接使用函数形式（`file(pathVariable)`）。字面量和函数完全等价。`http"…"` / `http(url)` 和 `re"…"` / `re(pattern)` 也是如此。

`duration"1h30m"` 是一段时长，用单位 `w`、`d`、`h`、`m`、`s` 和 `ms` 书写。不是时长的字面量是编译错误（E0131）。来自外部的文本请用 `Format::parseDuration` 读取，它给出 `null` 而不是抛出异常。以下调用接受时长：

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

<!-- en: 0e54a302f9 -->
## Yaml 模块

按照配置文件的用法读写 YAML 1.2（`onion.Yaml`）。得到的值与 `Json` 相同：映射是 `LinkedHashMap`，序列是 `ArrayList`，标量对应同样的 Java 类型。超出 `Long` 的整数是 `BigInteger`。

| 能读取的内容 | 示例 |
|---|---|
| 嵌套的映射和序列 | `services:` 下面的 `web:`，`- name: a` |
| 用括号书写的集合，也可以跨多行 | `[a, b]`、`{x: 1}`，因此也包括 JSON |
| 块文本 | `run: \|` 保留换行，`>` 把各行连接起来；后面可以加 `-` 和 `+` |
| 锚点、别名与合并 | `&base`, `*base`, `<<: *base` |
| 一个流中的多个文档 | `Yaml::parseAll` |

不能读取的内容会得到带行号的错误，绝不会丢失数据：标签（`!!str 5`、`!Ref x`）、键上的锚点、作为键的映射或序列、写了两次的键，以及只有一个标量的文档。

<!-- en: 263ecad1bc -->
### Yaml::parse

```onion
val data = Yaml::parse("name: Alice\nage: 30\ntags: [admin, dev]\n") as Map[String, Object]
println(data["age"])                     // 30, a Long
println(data["tags"])                    // [admin, dev], an ArrayList
val text = Yaml::parse(Files::readText("compose.yaml"))
val same = file"compose.yaml".yaml()     // the same, shorter
```

`Yaml::parse` 读取一个文档；出现第二个文档就是错误。空文本得到空映射。`Yaml::parseAll(text)` 把所有文档读入 `List`，并略去没有内容的文档：

```onion
val manifests = Yaml::parseAll("kind: Service\n---\nkind: Deployment\n")   // two maps
```

| 值 | 类型 |
|---|---|
| 空、`null`、`~` | `null` |
| `true`, `false` | `Boolean` |
| `42`, `-7` | `Long` |
| `3.14`, `1e3` | `Double` |
| `"..."` | `String`，可使用 `\n` 和 `\u00e9` 等转义 |
| `'...'` | `String`，保持原样；`''` 是一个 `'` |
| 其他任何响应 | `String` |

- 空格后的 `#` 开始一段注释，但在引号内不是：`a: 1 # note` 是数字 1，`b: 'q # no'` 是文本 `q # no`。
- 键也可以用同样的方式加引号：`'a: b': 1` 的键是 `a: b`。
- 不是 YAML 的文本抛出 `Yaml.YamlParseException`；`getLine()` 是从 1 开始的行号。`Yaml::parseOrNull(text)` 则返回 `null`。

```onion
try {
  Yaml::parse("no colon here")
} catch e: Yaml.YamlParseException {
  IO::println(e.message() + " at line " + e.getLine())
}
```

<!-- en: 395609b69d -->
### Yaml::stringify

写出 `Map` 或 `List`。嵌套的内容缩进两列，空的写成 `{}` 或 `[]`：

```onion
val service: Map[String, Object] = ["image": "nginx", "ports": ["80:80"], "env": ["DEBUG": true]]
println(Yaml::stringify(service))
// image: nginx
// ports:
//   - "80:80"
// env:
//   DEBUG: true
```

读回来会变成别的值的键或文本会加上引号：含有 `:` 或 `#` 的，看起来像数字或布尔值的，以 `[`、`*` 等指示符开头的。顶层的标量、`null`、NaN 或无穷大抛出 `IllegalArgumentException`。

<!-- en: 658cbd029b -->
### 往返保证

对于 `Yaml::parse` 返回的每个 `Map` 或 `List`，`Yaml::parse(Yaml::stringify(m))` 都等于 `m`。对于带有 `derive!(Yaml)` 的记录，`fromYaml(toYaml(v)) == v`。

<!-- en: 420b91fc2a -->
### 与 `derive!(Yaml)` 一起使用

`derive!(Yaml)` 为扁平的记录加上 `toYaml` 和 `fromYaml`；文本不符合时，`fromYaml` 返回 `null`。见[记录 — derive!](specification.md#derive-record-serde-derivation)。

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val cfg = new ServerConfig("localhost", 8080, false)
val yaml = cfg.toYaml()
// "host: localhost\nport: 8080\ndebug: false\n"

val cfg2 = ServerConfig::fromYaml(yaml)   // ServerConfig? — null on parse/convert failure
```

- `fromYamlList(text)` 读取记录的列表，并跳过不符合的元素。
- `derive!(Json, Yaml)` 同时加上两种格式：

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

val u = new User("ko", 3)
val viaJson = User::fromJson(u.toJson())   // == u
val viaYaml = User::fromYaml(u.toYaml())  // == u
```

<!-- en: b30db183f3 -->
## Toml 模块

读写 TOML 1.0，即 `onion.toml`、`Cargo.toml` 和 `pyproject.toml` 的格式（`onion.Toml`）。TOML 1.1 新增的内容也能读取，例如跨多行的内联表。

| TOML | Onion |
|---|---|
| 表、内联表 | `LinkedHashMap[String, Object]` |
| 列表、`[[tables]]` | `ArrayList[Object]` |
| 文本、整数、浮点数、布尔值 | `String`, `Long`, `Double`, `Boolean` |
| 日期、时间、两者、带时差的两者 | `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime` |

```onion
val data = Toml::parse("title = \"x\"\n[server]\nport = 8080\n")
val server = data["server"] as Map[String, Object]
println(server["port"])                     // 8080, a Long
val project = file"onion.toml".toml()       // reads a file
```

- 不是 TOML 的文本抛出 `Toml.TomlParseException`；`getLine()` 是行号。`Toml::parseOrNull(text)` 则返回 `null`。
- 要把文件读成记录，并报告每一处错误，请使用 [`shape doc = toml`](../guide/shapes.md)。

`Toml::stringify(table)` 写出 `Map`。嵌套的映射写成 `[tables]`，映射的列表写成 `[[tables]]`：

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

TOML 没有 null。值为 `null` 的条目会被略去，列表中的 `null` 抛出 `IllegalArgumentException`。

<!-- en: dc1c197032 -->
## Xml 模块

读写 XML（`onion.Xml`），例如订阅源、发票或 `pom.xml`。

```onion
val feed = Xml::parse("<feed><item id=\"1\"><title>First</title></item></feed>")
foreach item in feed.all("item") {
  println("" + item.attribute("id") + ": " + item.textOf("title"))     // 1: First
}
val pom = file"pom.xml".xml()                   // reads a file, in the encoding it names
```

`Xml::parse` 返回根元素，类型为 `Xml.Element`：

| 方法 | 结果 |
|---|---|
| `e.name()` | 带前缀的名称，例如 `svg:rect` |
| `e.attribute(name)`, `e.attributes()` | 一个属性（或 `null`），或全部属性的 `Map` |
| `e.child(name)` | 直接位于其中、具有该名称的第一个元素，或 `null` |
| `e.children()`, `e.children(name)` | 直接位于其中的元素，全部或具有该名称的 |
| `e.all(name)` | 其中具有该名称的所有元素，不论多深 |
| `e.text()` | 其中的全部文本 |
| `e.textOf(name)` | `child(name)` 的文本，或 `null` |
| `e.nodes()` | 直接位于其中的元素和文本，按顺序 |

要写出 XML，先构造元素。属性或节点可以是任何值；`&` 和 `<` 会被转义：

```onion
val order = new Xml.Element("order", ["id": 7], [new Xml.Element("note", ["fast & safe"])])
println(Xml::stringify(order))      // <order id="7"><note>fast &amp; safe</note></order>
println(Xml::pretty(order))         // the same over several lines
```

- 可以安全地读取陌生人给出的 XML。`Xml::parse` 从不打开文本中提到的文件或地址，并拒绝文本自行定义的实体。
- 不是 XML 的文本抛出 `Xml.XmlParseException`；`getLine()` 是行号。`Xml::parseOrNull(text)` 则返回 `null`。
- `Xml::parseBytes(bytes)` 按文档指明的编码读取字节，例如 Shift_JIS。
- `Xml::escape(text)` 为程序自行拼接的 XML 转义文本。
- 注释和处理指令会被略去。

<!-- en: 522157c278 -->
## Config 模块

用点号分隔的路径读取 JSON 设置，并可用环境变量覆盖（`onion.Config`）。YAML 或 TOML 请使用 [`Yaml`](#yaml-module) 或 [`Toml`](#toml-module)：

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

路径可以穿过对象和列表，其中的数字是列表的下标：

```onion
val config = Config::parseJson("{\"users\": [{\"name\": \"Alice\"}, {\"name\": \"Bob\"}]}")
Config::getString(config, "users.0.name", "unknown")   // "Alice"
```

配置可以是任意的 `Map` 和 `List`，不仅限于解析后的 JSON。用映射字面量或 Java 的 `HashMap` 构造的映射也同样适用。

键不存在、下标越界或值的类型不符时，都返回默认值。数值方法也能读取写成文本的数字。`hasPath` 返回路径是否存在：

```onion
Config::hasPath(config, "database.host")   // true / false
```

`getEnv` 读取环境变量。`getWithEnvOverride` 读取路径，但设置了环境变量时以环境变量为准：

```onion
Config::getEnv("PORT", "3000")
Config::getWithEnvOverride(config, "database.host", "DB_HOST", "localhost")
```

`Config::env` 按照 JSON shape 把多个环境变量读入一条记录：

```onion
record Settings(databaseUrl: String, workers: Int = 4) { shape doc = json }

val settings = Config::env(Settings::doc())   // DATABASE_URL and WORKERS
```

- 字段可以是标量、日期、枚举或 `BigDecimal`，不能是列表或记录。只有 `T?` 或带默认值的字段可以省略，空的环境变量视为未设置。
- `IllegalStateException` 会列出所有缺少或类型不符的变量。
- `Config::env(shape, variables)` 则从映射读取，用于测试。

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

<!-- en: 73c797b55d -->
## Hash 模块

加密哈希与校验和（`onion.Hash`）。每个函数对字符串的 UTF-8 字节求哈希，返回小写的十六进制摘要。

```onion
Hash::sha256("password")   // 64-char hex
Hash::sha512(text)         // 128-char hex
Hash::md5(text) / Hash::sha1(text)   // checksums / interop (not collision-safe)
Hash::crc32("123456789")   // "cbf43926", the checksum in a ZIP; it finds accidents, not forgeries
```

要对字节原样求哈希（例如文件的内容），请使用 `...Bytes` 版本。即使文件不是 UTF-8 文本，摘要也与 `sha256sum` 一致：

```onion
Hash::sha256Bytes(Files::readBytes("photo.jpg"))   // 64-char hex
Hash::crc32Bytes(Files::readBytes("photo.jpg"))    // 8 hex digits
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

<!-- en: f990c6bc26 -->
## Codec 模块

文本的编码与解码（`onion.Codec`）：Base64、十六进制和 URL（百分号）形式。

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

<!-- en: 532ef96087 -->
## Url 模块

把网址拆开，也能不拼接文本就把它组合起来（`onion.Url`）。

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

| 调用 | 结果 |
|---|---|
| `Url::parse(text)` | 该地址；文本不是带有协议和主机的地址时为 `null` |
| `Url::of(text)` | 同上，但会抛出 `IllegalArgumentException` |
| `u.scheme()`, `u.path()`, `u.fragment()` | 其余部分。`path` 保持转义形式 |
| `u.query()`, `u.queryAll(name)` | 以 `Map` 表示的查询；重复名称的所有值 |
| `u.child(name)` | 下一级地址，不含查询。名称中的 `/` 会被转义；`..` 会被拒绝 |
| `u.withPath(path)`, `u.withFragment(text)` | 换成另一个路径或片段 |
| `u.withQuery(name, value)`, `u.addQuery(name, value)`, `u.withoutQuery(name)` | 替换、添加或移除一个查询值 |
| `u.resolve(link)` | 该页面上的链接所指向的地址 |

`Url` 从不改变：以上每个方法都返回另一个 `Url`。传给 `Http` 时用文本：`Http::get(u.toString())`。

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

<!-- en: 9c08332662 -->
## Stats 模块

对数值列表的汇总（`onion.Stats`）。`sum` 按元素类型精确计算；其他汇总接受 `List[Int]`、`List[Long]` 或 `List[Double]`，以双精度计算。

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

`sum` 适用于 `Int`、`Long`、`Double`、`Float`、`BigInteger` 和 `BigDecimal` 的列表（通过 `onion.typeclass.Numeric`）。`Int` 和 `Long` 溢出时抛出 `ArithmeticException`，`BigDecimal` 是精确的，`null` 元素会被跳过。其他元素类型（`Short`、`Number`）的列表是 E0119，请写 `xs.sumBy { x -> x.doubleValue() }`。要以 `Double` 得到 `Int` 列表的总和，请写 `(xs.sum() as Double)`。

`xs.min()` 和 `xs.max()` 是另外的方法，属于列表自己。它们返回元素类型，列表为空时抛出 `NoSuchElementException`。`Stats::min` 和 `Stats::max` 返回 `Double`，列表为空时返回 `0.0`：

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.min()             // 10   (Int — the list's own min, not onion.Stats::min)
Stats::min(xs)       // 10.0 (Double, and 0.0 rather than a throw for [])
```

<!-- en: 09e6753e9f -->
## Format 模块

与区域设置无关、便于阅读的格式化（`onion.Format`）：千位分隔、小数、大小和时长。整数的千位分隔请使用 `Format::integer`；`Format::number` 对 `Double` 分隔千位，并舍入到固定的小数位数。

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

在字符串中，把格式写在冒号后面。它与 `printf` 的格式相同，只是不写 `%`：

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

| 字母 | 用于 |
|---|---|
| `f`, `e`, `%` | 任何数字；`%` 会乘以 100 |
| `d`, `x`, `X`, `o` | 整数；其他数字会抛出 `IllegalArgumentException` |

`Format::number(price, ",.2f")` 的作用相同，格式可以放在变量里。无论区域设置如何，小数点始终是 `.`。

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

<!-- en: 0033bf8ce0 -->
## Proc 模块

在脚本中运行进程（`onion.Proc`）：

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

每条命令都直接运行，不经过 shell：含有管道、重定向或 `&&` 的字符串会原样传给操作系统，不会被解释。需要 shell 语法时，请显式运行 shell：`Proc::capture("sh", "-c", "ls | wc -l")`。

`Proc::command` 构造除参数外还需要其他设置的命令：

```onion
val sorted = Proc::command("sort", "-r")
  .input("b\na\n")              // its standard input; without it, the input is empty
  .env("LC_ALL", "C")           // on top of the inherited variables; null removes one
  .dir("/tmp")                  // working directory
  .timeoutSeconds(5)            // or timeoutMillis(n)
  .run()                        // or capture() or exec(), as above
```

- 每一步都返回新的命令，因此可以保存下来反复运行。
- 超过时限的命令会连同它启动的进程一起停止。此时 `run()` 和 `exec()` 抛出异常，`capture()` 返回 `timedOut()` 为 true 的结果。

还有两种运行方式不必等到命令结束：

```onion
val status = Proc::command("make", "test").eachLine { line -> println("> " + line) }

try (val api = Proc::command("node", "api.js").start()) {
  println(Http::get("http://localhost:3000/health"))
}                                       // stopped here
```

- `eachLine` 在标准输出的每一行到达时运行代码块，并返回退出状态。代码块抛出异常时，命令会被停止。
- `start()` 返回 `Proc.Running`：`isRunning()`、`pid()`、`await()`（退出状态）、`stop()` 和 `timedOut()`。`stop()` 也会结束它启动的进程，五秒后仍未结束的会被强制终止。
- `start { line -> ... }` 还会在另一个线程上对标准输出的每一行运行代码块：可以在那里等待服务器输出 "listening"。
- 标准错误输出到控制台，`start()` 的标准输出也是如此。

<!-- en: a8fa4fa521 -->
## Args 模块

解析命令行参数（`onion.Args`）：

```onion
val parsed = Args::parse(args)
parsed.flag("verbose")                  // --verbose
parsed.option("out", "a.out")           // --out path (with default)
parsed.option("out")                    // --out path, or null if absent
parsed.intOption("level", 3)              // default only when absent; "--level x" throws
parsed.positional()                     // List of non-option arguments
```

请在 `positional()` 之前调用 `flag`/`option`：`--name value` 可能是一个选项，也可能是一个开关加一个位置参数，这要到查询时才能确定。更早读取的 `positional()` 不包含那个值。

<!-- en: 15efa2a1fc -->
## Cli 模块

顶层的 `def main(...)` 和 `tool` 用它来读取参数（`onion.Cli`，见[tool 与能力](../guide/tools.md)）。要自己读取参数，请使用上面的 `Args`。`Cli` 适合希望与生成的代码规则相同的脚本：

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

开关条目既匹配自己的名字，也匹配 kebab-case 写法，因此 `"makeSample?"` 接受 `--make-sample` 和 `--makeSample`。

`Cli::tryParse(args, specString)` 返回 `Outcome[String[]]`。它不打印任何内容，也不退出程序。

<!-- en: 33da8b06c7 -->
## 集合的方法

列表、集合（Set）、映射和数组无需导入就有这些方法：

```onion
xs.map { x -> x * 2 }.filter { x -> x > 0 }
people.sortedBy { p -> p.age() }        // a new List, youngest first
people.sortedBy { p -> [-p.age(), p.name()] }   // oldest first, then by name
```

以 List 或 `Pair` 作键时逐项比较。null 键排在最前。

数组也会返回 `List`，`Int[]` 和 `Byte[]` 同样如此：`bytes.map { b -> b & 0xff }` 是 `List[Int]`。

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

<!-- en: e802a289f3 -->
### 列表、集合和映射的工具

每一个都可以接成流水线：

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

<!-- en: 1895f1992e -->
## Http

HTTP 客户端工具（使用 Java 11+ 的 HttpClient）。

<!-- en: badaf40bdc -->
### GET 请求

```
Http::get(url): String
Http::get(url, headers): String    // headers: ["Name1", "Value1", ...]
```

<!-- en: 65b7cc1e2b -->
### POST 请求

```
Http::post(url, body): String
Http::postJson(url, jsonBody): String    // Sets Content-Type: application/json
Http::post(url, body, headers): String   // headers: as for get
```

<!-- en: 3cc72fd353 -->
### 响应对象

```
Http::getResponse(url): Response                  // status/body/headers, instead of just the body
Http::getResponse(url, headers): Response         // headers: as for get
Http::postResponse(url, body): Response
Http::postResponse(url, body, headers): Response
```

`Response` 有访问器 `status(): Int`、`body(): String` 和 `headers(): List`（不带括号的 `r.status` 调用的是同一个方法），还有 `isOk(): Boolean`（2xx）、`isError(): Boolean`（4xx/5xx）和 `header(name): String?`（该头的第一个值，不区分大小写）。不仅需要正文，还需要状态码或头时，请使用它们。

<!-- en: 77893e94cb -->
### 构造请求

需要任意方法、自定义头、正文和超时时，先构造请求，再用 `send()` 发送。`send()` 返回 `Result[Http.Response, Http.HttpFailure]`（见上面的 Result 模块），它区分两种结果：

- **`Ok(response)`**：服务器作出了回答，*无论状态码是什么*。404 或 500 也是 `Ok`；请检查 `Response` 的 `status`、`isOk()` 或 `isError()`。
- **`Err(failure)`**：没有收到响应。`Http.HttpFailure` 说明原因。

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

两种结果也可以按情形匹配。绑定的类型来自 `Result` 的类型实参，因此 `ok.value()` 是 `Http.Response`，`no.error()` 是 `Http.HttpFailure`，`match` 也不需要 `case _`：

```
Http::request("GET", url).send() match {
  case ok: Result.Ok => IO::println("HTTP #{ok.value().status}")
  case no: Result.Err => IO::println("no response (#{no.error().kind()})")
}
```

`Result` 的常用组合方法都能使用。`fold` 把两种结果归结为一个值，`map` 处理响应，`do[Result]` 把多个请求连起来，遇到第一个没有响应的请求就停止：

```
val line = r.fold((f) -> "no response: #{f.kind()}", (res) -> "HTTP #{res.status}")
val body = r.map { res -> res.body }.getOrElse("")
val both = do[Result] {
  a <- Http::request("GET", urlA).send()
  b <- Http::request("GET", urlB).send()
  yield a.status + b.status
}
```

如果脚本在“没有响应”时直接停止即可，请使用 `sendOrThrow()`。它返回 `Response`，并重新抛出原来的异常：`java.net.http.HttpTimeoutException` 或其他 `java.io.IOException`。而 `send().getOrThrow()` 会把失败的文本包装成 `RuntimeException`。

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
  - `"timeout"`：超过了该请求的时限。
  - `"connect"`：没有建立连接。包括被拒绝、未知主机、不可达、30 秒的连接超时以及 TLS 握手失败。
  - `"io"`：在发送或接收时连接中断。
- 无论是否为请求设置了超时，建立连接最多 30 秒。
- `Request` 是不可变的：每一步都返回新的请求，因此带有认证头的基础请求可以共享和扩展。
- 编程错误不算结果，因此仍会在写出错误的那一步抛出 `IllegalArgumentException`，而不是在 `send()` 时。包括：
  - 格式错误的 URL 或方法
  - 为 null 的头名称或值
  - 由 JDK 客户端自己管理的头（`Host`、`Content-Length` 等）
  - 不是正数的超时
- 来自程序外部的 URL（例如用户输入）不算编程错误。请先检查：`if !Http::isUrl(text) { ... }`。它只看文本，所以主机仍可能位于你自己的网络内部。
- 效果：构造请求是纯的。`send()`/`sendOrThrow()` 是 `net`，`download` 是 `net` 和 `write`。`--plan` 会沿着构造步骤找到字面量 URL，并显示它的主机（`net api.example.com`）。

<!-- en: 8762da3d53 -->
### 二进制正文与下载

```
Http::getBytes(url): byte[]
Http::download(url, path): Long          // streams to disk; returns the size in bytes
response.bytes(): byte[]                 // on any Http.Response
```

- 状态码不是 2xx 时，`getBytes` 和 `download` 抛出 `IOException`。错误页面绝不会被保存成文件。
- `download` 从不把整个正文放在内存中。文件只在全部到达后才出现，因此连接中断时旧文件保持原样。
- 下载需要头时，请使用构造方式：`Http::request("GET", url).header("Authorization", "Bearer t").download("report.pdf")`。
- `response.body()` 用服务器指明的字符集解码，未指明时用 UTF-8。

<!-- en: 304bc77c80 -->
### 其他方法

```
Http::put(url, body): String
Http::delete(url): String
```

<!-- en: 4e94fc105a -->
### WebSocket 客户端

`Http::webSocket(url)` 打开一个连接，双方可以随时发送：

```onion
import { onion.Http }

try (val socket = Http::webSocket("wss://example.com/feed", ["Authorization", "Bearer t"])) {
  socket.send("subscribe")
  socket.eachText { text -> println(text) }
}
```

| 方法 | 作用 |
|---|---|
| `send(text)`, `send(bytes)` | 发送一条消息 |
| `receive()` | 等待下一条消息，以文本给出；连接关闭后是 null |
| `receive(millis)` | 超过该时间就放弃，给出 null；`isOpen()` 可以区分这两种情况 |
| `receiveBytes()` | 以字节给出下一条消息 |
| `eachText { text -> }` | 对每条消息运行，直到连接关闭 |
| `close()`, `isOpen()`, `closeStatus()` | 结束连接；连接是否打开；对方关闭时给出的状态码 |

- 请求头是可选的：名称与值交替排列。
- 连接不上时是 `IOException`；服务器拒绝时带有状态码（`the server answered 404`）。
- 连接中断时，`receive()` 抛出 `IOException`。正常结束时给出 null。
- 消息按顺序等待你取走。等待的消息达到 1000 条后，发送方也必须等待。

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
### 示例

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

`http"…"` 字面量（动态形式为 `http(url)`）背后的对象，由 `onion.Resources::http` 返回。它把一个 URL 和针对这个端点的请求方法放在一起，因此获取并解析可以写成一个表达式：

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

`read(shape)` 对端点发出 GET 请求，并用你传入的 `Shape[T]` 解析正文。传输或解析失败时，得到的 `Defect` 会带上这个 URL，因此能看出是*哪个端点*：

```onion
val o: Outcome[Config] = http"https://api.example.com/config".read(shape)   // Outcome[T], not an exception
```

`eachLine(shape)` 对端点发出 GET 请求，从正文的每一行读取一个值，既保留解析成功的行，也保留失败的行的 `Defect`，每个都标明它在响应中的行。传输失败是一个 defect，而不是异常：

```onion
val results: List[Outcome[Row]] = http"https://api.example.com/feed".eachLine(shape)
```

上面的方法不够用时（需要头、超时、任意方法的正文或响应状态码），`request(method)` 会给出 `Http::request` 的完整构造方式，并已填好这个资源的 URL：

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

<!-- en: 37ba999a73 -->
## Net

TCP 套接字。`Http` 只发出请求，这个模块则可以使用任何协议，也能接受连接。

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

`Net::connect(host, port, timeoutMillis)` 到时就放弃，而不是等待操作系统的默认时限；数据包丢失时，默认时限可能长达一分钟以上。

连接用 `readLine()`（流结束时为 null）、`readAll()`（UTF-8，直到对方关闭）和 `readBytes()` 读取，用 `write(text)`、`writeLine(text)`（追加 CRLF，这是按行协议所期望的）和 `writeBytes(bytes)` 写入。每次写入都会立即送出，不会滞留在缓冲区。`timeout(millis)` 限制读取的等待时间，`closeWrite()` 只关闭写方向，以表示结束，同时仍可读取。`close()` 可以重复调用，`conn.isClosed()` 返回是否已经关闭。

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

端口 0 表示让操作系统选一个空闲端口，`port()` 返回所选的端口，这样测试服务器时就不必碰运气选端口号。绑定 `"localhost"` 可以不对网络开放；主机传入 `null` 则绑定所有本地地址。要唤醒停在 `accept()` 的线程，就关闭监听器；`listener.isClosed()` 返回是否已经关闭。

`Net::listen(port)` 是最后一种情况的简写：以默认的 50 个等待连接绑定所有本地地址，等同于 `Net::listen(null, port, 50)`。

失败时会带上出错的地址，因此在 Onion 中 `catch` 到的消息会指出主机，而不只是说“connection refused”。

---

<!-- en: 1568392534 -->
## Server

HTTP/1.1 和 WebSocket 服务器，用 Onion 编写，没有依赖。

<!-- en: 1151ded1ef -->
### Server::start

```onion
val server = Server::start("localhost", 8080)
server.get("/hello/:name") { req -> Server::text("hi " + req.param("name")) }
server.await()
```

`Server::start(port)` 绑定所有本地地址，`Server::start(host, port)` 绑定一个地址。端口 0 表示向操作系统要一个空闲端口，随后由 `port()` 返回。`await()` 一直阻塞到进程结束。`stop()` 停止服务器，见[停止](#stopping)。

<!-- en: 728911f4e7 -->
### 路由

一条路由由方法和路径组成。写成 `:name` 的一段匹配任意一段，`req.param("name")` 返回解码后的内容：

```onion
server
  .get("/todos/:id") { req -> Server::text("todo " + req.param("id")) }
  .post("/todos") { req -> Server::text(req.body()).withStatus(201) }
  .delete("/todos/:id") { req -> Server::status(204, "") }
```

| 方法 | 处理的请求 |
|---|---|
| `get`, `post`, `put`, `delete`, `patch` | 该 HTTP 方法；`get` 也响应 HEAD |
| `route(method, path, handler)` | 其他任何方法，例如 `"OPTIONS"` |
| `handle(path, handler)` | 所有方法 |
| `files(prefix, directory)` | 某个目录下的文件（见下文） |
| `spa(directory)` | 单页应用：它的文件，以及由它自己处理的地址所用的 `index.html` |
| `handleAll(handler)` | 其他路由都没有匹配的请求 |

- **越具体的路由越优先。** 无论添加的顺序如何，`/todos/new` 都优先于 `/todos/:id`。
- **没有 `handleAll` 时**，路径存在但方法不对，返回带 `Allow` 头的 405；路径不存在则返回 404。
- **处理函数抛出异常时**返回 500，服务器继续运行。

路径需要用模式来判断时，也可以在 `handleAll` 中用 `match` 分派：

```onion
server.handleAll((req) -> req.path() match {
  case re"/users/(\d+)" (id) => Server::json("{\"id\":" + id + "}")
  case "/health" => Server::text("ok")
  case _ => Server::notFound()
})
```

<!-- en: 30ab5ba745 -->
### 静态文件

```onion
server.files("/assets", "public")      // GET /assets/app.css is public/app.css
```

- 内容类型由扩展名决定。
- 目录以其中的 `index.html` 作答。
- 文件直接从磁盘发送，因此大文件不会占满内存。
- 目录之外的内容一概不提供，用 `..` 不行，通过符号链接也不行。
- 以点开头的名称（例如 `.env`）返回 404。`.well-known` 除外。

`files`、`spa` 和 `Server::file` 只发送客户端需要的内容：

| 客户端 | 得到 |
|---|---|
| 已经有该文件（`If-None-Match`、`If-Modified-Since`） | 不含内容的 304 |
| 请求一部分（`Range`），例如视频播放器或 `curl -C -` | 含有该部分的 206；没有这部分时为 416 |
| 一次请求多个部分 | 整个文件 |

- 文件带有根据其时间和大小生成的 `ETag` 和 `Last-Modified`。
- 发送时带有 `Cache-Control: no-cache`：浏览器会保存它，但每次都会询问是否有变化。
- 日期早于 1981 年的文件没有这些头。可重现的构建会给每个文件这样的日期，因此它不能说明版本。

如果文件名随内容变化（例如 Vite 的构建结果），连这次询问也可以省去：

```onion
server.use { req, next ->
  val answer = next.handle(req)
  if req.path().startsWith("/assets/") && answer.status() == 200 {
    answer.withHeader("Cache-Control", "public, max-age=31536000, immutable")
  } else { answer }
}
```

<!-- en: 12063746ae -->
### 压缩

文本、JSON、脚本、SVG 和 WebAssembly 会以 gzip 发送给支持它的客户端。文件、处理函数和 `WebApi` 都是如此。小于 1 KiB 的响应按原样发送。

- `server.compress(false)` 关闭压缩。
- `withHeader("Cache-Control", "no-transform")` 让某个响应保持原样。如果一个响应同时含有秘密和外人可以选择的文本，请这样做：压缩后的长度会泄露秘密的一些信息。
- 处理函数在 200 响应上设置 `ETag` 或 `Last-Modified` 时，同样会得到 304。

<!-- en: 08b380d1cc -->
### 请求对象

| 方法 | 返回 |
|---|---|
| `method()`, `path()` | 路径不含查询字符串 |
| `param(name)` | `:name` 匹配到的内容；路由中没有这个名称时是错误 |
| `longParam(name)` | 同上，类型为 `Long`；不是整数时返回 404 |
| `params(shape)` | 按照记录的 `json` shape 读取为记录的查询参数；不符合时返回 422 |
| `params()`, `query()` | 以 `Map` 表示的查询参数；原始查询字符串，没有时为 `""` |
| `body()`, `bytes()` | UTF-8 文本形式的正文，或发送时的原样 |
| `header(name)`, `headers()` | 一个头或 null；以 `Map` 表示的全部头 |
| `cookie(name)`, `cookies()` | 一个 cookie 或 null；以 `Map` 表示的全部 cookie |

正文在处理函数运行之前全部读完。超过 10 MiB 的正文返回 413，不会到达任何处理函数。`server.maxBodySize(bytes)` 修改上限，`server.maxBodySize("/videos", bytes)` 修改某个路径的上限。

<!-- en: 9b7ca06022 -->
### 表单与上传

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

| 方法 | 返回 |
|---|---|
| `form.value(name)`, `form.values(name)`, `form.names()` | 某个字段的第一个文本或 null；全部文本；各字段的名称 |
| `form.file(name)`, `form.files(name)` | 某个字段的第一个文件或 null；全部文件 |
| `upload.saveTo(path)` | 无；写入一个新文件 |
| `upload.open()`, `upload.bytes()`, `upload.size()` | 以流或在内存中取得的内容；它的长度 |
| `upload.fileName()`, `upload.contentType()` | 客户端的说法。两者都不要相信 |

- `req.form()` 读取 `multipart/form-data` 和 `application/x-www-form-urlencoded`。其他类型返回 415。
- **很长的正文不会占满内存。** 超过 1 MiB 时放在临时文件中，请求答复后即删除。所有请求的文件合计最多占用一半的可用磁盘空间。
- `req.open()` 以流的方式读取任何正文，`req.size()` 是它的长度。
- 请用你自己选定的名称保存上传的文件。客户端给出的名称可能是任何内容。

<!-- en: 311acb82b8 -->
### 很长的响应

`Server::stream` 一点一点地写出正文，因此不必全部放进内存：

```onion
server.get("/numbers.csv") { req ->
  Server::stream("text/csv") { out ->
    foreach i in 1..1000000 { out.write((i + "\n").getBytes("UTF-8")) }
  }
}
```

- 它在处理函数返回之后才写出，因此慢的客户端不会占用处理函数的名额。
- 如果它抛出异常，连接会被切断。这样客户端就能知道正文不完整。
- `out.flush()` 发送目前已有的内容。

<!-- en: e9a6bab46e -->
### 停止

`stop()` 不再接受新连接，等待正在处理的请求，然后关闭其余连接。推送和 WebSocket 会最先关闭。

- 它最多等待 5 秒，可用 `server.graceSeconds(n)` 修改。到时仍未完成的会被切断。
- 处于 `await()` 的服务器在进程收到 SIGTERM 或 Ctrl-C 时，也以同样的方式停止。
- `server.onStop { db.close() }` 在这之后运行。多个操作按添加的顺序运行，某个操作抛出异常时会记入日志，不影响其他操作。
- 这个时间要短于系统杀死进程之前允许的时间：Docker 为 10 秒，Kubernetes 为 30 秒。

<!-- en: 4ce277ea2e -->
### HTTPS

```onion
val server = Server::startHttps(443, Server::certificate("fullchain.pem", "privkey.pem"))
server.redirectHttp(80)          // sends plain HTTP to HTTPS
server.strictTransport(300L)     // tells browsers to use HTTPS only
```

- 文件是 PEM 格式，与 certbot、acme.sh 和 mkcert 写出的相同。带有密码的密钥会被拒绝。
- **更新证书不需要重启。** 每分钟检查一次文件。新文件无法读取时，继续使用旧证书，日志中会说明原因。
- 支持 TLS 1.3，以及使用具有前向保密的加密套件的 TLS 1.2。
- **浏览器会自动使用 HTTP/2**，处理函数不需要任何改动。一个连接最多同时承载 100 个请求。`server.http2(false)` 将其关闭。WebSocket 和普通 HTTP 仍使用 HTTP/1.1。
- `redirectHttp` 返回另一个端口上的监听器，它会随服务器一起停止。
- `strictTransport(seconds)` 在时间到期之前无法收回。请从较短的时间开始。
- `req.isSecure()` 返回客户端是否使用了 HTTPS，此时 `Sessions` 会把自己的 cookie 标为 `Secure`。
- `metrics()` 中有 `tls_certificate_expires_timestamp_seconds`，可用于在到期前发出警告。
- 多个名称：`Server::certificate(...) + Server::certificate(...)`。每个客户端得到它所请求名称的证书，没有时得到第一个。

<!-- en: b4bbf416fb -->
### 来自 Let's Encrypt 的证书

```onion
val server = Server::startHttps(443, Server::letsEncrypt("you@example.com", ["example.com"], "certificates"))
server.redirectHttp(80)          // needed: Let's Encrypt looks here for the proof
```

服务器自行获取证书，并在剩余时间为三分之一时更新。

- 这些名称必须已经指向这台机器，而且 80 端口必须对互联网开放。
- 在得到第一份证书之前（通常几秒），HTTPS 连接会被拒绝。
- **部署新版本时要保留这个目录**（此处为 `certificates`）。其中有账户的密钥和证书，而 Let's Encrypt 限制了一周内为相同名称签发的数量。
- 失败时日志会说明原因。15 分钟后再试，之后间隔越来越长。
- 带星号的名称（`*.example.com`）会被拒绝：通过 80 端口无法证明它。
- 调用它即表示接受 Let's Encrypt 的条款。
- `Server::acme(directoryUrl, email, names, directory)` 使用另一家证书机构。请先用 Let's Encrypt 的测试环境 `https://acme-staging-v02.api.letsencrypt.org/directory` 试运行。
- 如果一个名称后面有多台服务器，请在别处取得证书，并使用 `Server::certificate`。

<!-- en: 025b4bf048 -->
### 访问日志

`server.accessLog()` 在每个请求得到答复后，通过 [`Log`](#log-module) 写一行：

```text
2026-12-22T09:25:23.120+09:00 INFO  request id=5f0c2a91b3d4e687 method=GET path=/todos/7 status=200 ms=3 bytes=41 client=127.0.0.1
```

- 设置 `ONION_LOG_FORMAT=json` 后每行是一个 JSON 对象，便于日志收集器使用。
- 状态码为 500 或以上时是警告，因此 `ONION_LOG=warn` 只显示这些行。
- 处理函数抛出的异常是一行错误，带有堆栈跟踪和相同的 `id`。
- `req.id()` 返回这个 `id`，可以写在你自己的日志里：`Log::info("paid", ["id": req.id()])`。调用 `server.behindProxy(true)` 之后，如果有代理的 `X-Request-Id`，就使用它。
- `cut=true` 表示响应发送完之前客户端已经离开。`refused` 行表示连接没有发来有效的请求。
- 查询、头和 cookie 不会写入，因为其中可能有秘密。

<!-- en: ef024d7ddd -->
### 指标

`server.metrics()` 以 Prometheus 读取的文本格式返回计数和耗时。请只让你的监控系统能访问它，例如放在 `localhost` 上的第二个服务器：

```onion
Server::start("localhost", 9100).get("/metrics") { req -> Server::text(server.metrics()) }
```

| 指标 | 含义 |
|---|---|
| `http_requests_total` | 响应数，按 `method`、`route` 和 `status` 划分 |
| `http_request_duration_seconds` | 耗时的直方图，按 `method` 和 `route` 划分 |
| `http_requests_refused_total`, `http_requests_cut_total` | 格式错误或过慢的请求；过早离开的客户端 |
| `http_requests_in_flight`, `http_requests_waiting` | 当前的请求；其中等待 `maxConcurrent` 的 |
| `http_connections_open`, `http_websockets_open` | 当前的连接 |
| `jvm_heap_used_bytes`, `jvm_heap_max_bytes` | 内存 |

`route` 是路由的模式，例如 `/todos/:id`，因此序列数不会超过路由数。文件为 `(file)`，`spa` 的页面为 `(app)`，`handleAll` 为 `(other)`，其余为 `(none)`。

<!-- en: f7dd44497a -->
### 限制

| 限制 | 超过时 |
|---|---|
| 同时运行 64 个处理函数；用 `server.maxConcurrent(n)` 修改 | 后面的请求排队等待 |
| 10,000 个打开的连接 | 新的连接会被关闭 |
| 其中每个客户端 2500 个；用 `server.maxConnectionsPerClient(n)` 修改 | 新的连接会被关闭 |
| 请求数没有限制；`server.limitRequests(600, 60L)` 允许一个客户端每分钟 600 个 | 带 `Retry-After` 的 429 |
| 请求行和头共 64 KiB | 431 |
| TLS 握手 10 秒 | 连接被关闭 |
| 接收头 30 秒，同一连接上两个请求之间也是 30 秒 | 408，或关闭连接 |
| 正文到达速度低于每秒 1000 字节（前一分钟除外） | 408 |
| 正在接收的请求正文占到堆内存的四分之一 | 503 |
| 客户端在一分钟内从较长的响应中接收不到 64 KiB | 连接被关闭 |

- 如果处理函数主要在等待数据库或其他服务，请调大 `maxConcurrent`。
- 慢的客户端会占用一个连接，但绝不会占用处理函数的名额。
- **在 Java 24 或更高版本上，同时有数千个连接的代价也很小：** 它们使用虚拟线程。
  - 短的处理函数也在虚拟线程上运行。至少有一个处理器始终不运行处理函数，因此长时间的计算不会耽误任何人。
  - 当其他地方（例如 `Future::async`）的计算占用了所有处理器时，服务器会在大约半秒内增加线程。
  - `ONION_JAVA_OPTS=-Donion.server.virtualThreads=false` 将其关闭。在 Java 21 到 23 上，`=true` 将其开启，但这时 `Future::async` 中的计算可能会耽误服务器。
- 客户端按一个 IPv4 地址或一个 IPv6 /64 网络计算。一个办公室或手机网络可能共用一个地址，因此请留些余量。
- 调用 `server.behindProxy(true)` 之后，不再按客户端统计连接数，`limitRequests` 则依据 `X-Forwarded-For`。
- 除非你自己设置，否则连接数限制不适用于本机。

<!-- en: 5a48f7bf29 -->
### 响应

| 函数 | 响应 |
|---|---|
| `Server::text`, `Server::json`, `Server::html` | 200，内容为该类型的文本 |
| `Server::bytes(content, contentType)` | 200，内容为字节 |
| `Server::file(path)` | 200，内容为一个从磁盘发送的文件 |
| `Server::notFound()` | 404 |
| `Server::status(code, body)` | 其他任何响应 |
| `throw Server::failure(code, message)` | 错误，在处理函数的任何深处都能使用，以 problem JSON 返回 |

`Server::file` 提供的正是传给它的路径。要让客户端选择文件，请使用 `files`。

响应是不可变的，因此 `withStatus`、`withHeader` 和 `withCookie` 返回新的响应：

```onion
val r = Server::json("{\"a\":1}").withStatus(201).withHeader("X-Test", "yes")
```

构造响应不涉及套接字，因此可以单独测试处理函数：用 `status()`、`body()`、`bytes()` 和 `header(name)` 读取答复。

<!-- en: fbaa30d251 -->
### Cookie

```onion
val signedIn = Server::text("hi").withCookie("sid", token)
val forAnHour = Server::text("hi").withCookie(Server::cookie("sid", token).maxAgeSeconds(3600).secure(true))
val signedOut = Server::text("bye").withoutCookie("sid")
```

- 默认情况下，cookie 保留到浏览器关闭，适用于所有路径，并且是 `HttpOnly` 和 `SameSite=Lax`。
- `Server::cookie` 返回 `Server.Cookie`。可用的步骤有 `maxAgeSeconds`、`path`、`domain`、`secure`、`httpOnly` 和 `sameSite`。
- 不返回 `Response` 的处理函数用 `req.setCookie(cookie)` 设置 cookie。
- 值可以是任意文本。cookie 不能包含的字符会做百分号编码，`req.cookie` 会将其解码。

<!-- en: f1042f4b6c -->
### WebSocket

`server.webSocket(path) { socket -> ... }` 为双方都能随时发送的连接设置路由：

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
| `send(text)`, `send(bytes)` | 发送一条消息并立即返回；跟不上的慢客户端会被断开 |
| `onText { text -> }`, `onBytes { bytes -> }` | 对每条消息依次运行 |
| `onClose { }` | 无论连接怎样结束，都运行一次 |
| `close()`, `isOpen()` | 结束连接；是否仍接受消息 |
| `request()`, `param(name)` | 打开这个连接的请求 |

- 处理函数在连接打开之前运行，可以抛出 `Server::failure` 来拒绝。
- 其他源的页面会以 403 拒绝，因为其浏览器会连同用户的 cookie 一起发送。
- 一条消息的长度不能超过 `maxBodySize` 允许的大小。
- 要向页面推送带类型的值，请使用 `WebApi` 的 `events`，它会替你完成这一切。

<!-- en: ce1baec548 -->
### 过滤器

`server.use { req, next -> ... next.handle(req) ... }` 在每个请求的外围运行。最先添加的在最外层。过滤器可以自己作答，也可以修改 `next` 的答复。

<!-- en: f798451c45 -->
### WebApi

`server.api("/api")` 返回 `WebApi`，即处理函数以记录为单位的 JSON API：

```onion
val api = server.api("/api")
api.get("/todos").returns(Todo::doc().list()) { req -> store.all() }
api.post("/todos").takes(Draft::doc()).returns(Todo::doc()) { req, draft -> store.add(draft) }
api.delete("/todos/:id").runs { req -> store.remove(req.longParam("id")) }
```

| 方法 | 作用 |
|---|---|
| `get`, `post`, `put`, `patch`, `delete` | 开始一条路由；用 `takes`、`returns` 和 `runs` 完成 |
| `query(shape)` | 接在 `get(path)` 等之后：把查询参数作为记录交给处理函数 |
| `events(path, shape)` | 推送；`send(value)` 发给每个正在监听的页面，`listeners()` 返回其数量。末尾的 `{ req -> ... }` 可以抛出异常来拒绝监听者 |
| `events(path, shape, query)` | 同上，用于发送带类型查询参数的页面；检查写成 `{ req, query -> ... }` |
| `feed.send(value) { page -> ... }` | 只推送给条件选中的页面，例如根据 `page.param("id")` |
| `feed.onOpen { page -> ... }`, `feed.onClose { page -> ... }` | 在页面开始监听时，以及离开后运行；`page.send(value)` 只发给该页面，`page.request()` 是它的请求 |
| `typescript()`, `javascript()` | 浏览器的客户端，带类型和不带类型 |
| `allowOrigin(origin)` | 允许由其他源提供的应用调用该 API |

客户端也会以 `client.js` 的名称在该前缀下提供。指南见 [Web 应用](../guide/web-apps.md)。

<!-- en: 9937bd624b -->
### Sessions

`Sessions[T]` 用 cookie 记住谁已登录。`T` 是会话保存的内容，例如用户的 id：

```onion
val logins = new Sessions[String]()
logins.start(req, "ali")                 // signs in, and sets the cookie
val name: String? = logins.find(req)     // null when nobody is signed in
val sure: String = logins.require(req)   // or answers 401
logins.end(req)                          // signs out
```

| 方法 | 设置 |
|---|---|
| `lifetimeSeconds(n)` | 未使用的会话保留多久；不设置时为两周 |
| `cookieName(name)` | cookie 的名称；不设置时为 `sid` |
| `secure(true)` | 总是给 cookie 加上 `Secure`，而不只是在 HTTPS 之后 |

如果没有给出存储，会话保存在内存中：

- `new Sessions[String](Sessions::database(db))` 把会话保存在数据库中，因此重启后仍然有效。
- `Sessions::database(db, shape)` 保存记录；第三个参数指定表名。
- 你自己编写的 `Sessions.Store` 可以把会话保存在任何其他地方。

<!-- en: 45b6797439 -->
### RateLimit

`new RateLimit(times, seconds)` 限制某件事可以尝试的频率，按键分别计数：

| 方法 | 作用 |
|---|---|
| `take(key)` | 计一次尝试；超出时返回带 `Retry-After` 的 429 |
| `tryTake(key)` | 同上，但改为返回 `false` |
| `clear(key)` | 让该键重新开始计数 |

`req.clientAddress()` 适合作为键。调用 `server.behindProxy(true)` 之后，它是代理报告的地址，而不是代理自己的地址。

---

<!-- en: b4431a7a99 -->
## Archive

zip 和 gzip（`onion.Archive`）。不支持 tar。

```onion
Archive::zip("out.zip", ["a.txt", "b.txt"])
Archive::zipDir("site.zip", "site")          // keeps paths relative to "site"
val names = Archive::entries("out.zip")      // without extracting
val written = Archive::unzip("out.zip", "extracted")

Archive::gzipFile("big.log", "big.log.gz")   // streams, rather than reading it all in
Archive::gunzipFile("big.log.gz", "big.log") // and the reverse
val bytes = Archive::gunzip(Archive::gzip(text.getBytes()))
```

- **`unzip` 不会在目标目录之外写入任何内容。** 遇到名为 `../../.ssh/authorized_keys` 的条目（“zip slip”攻击）时会抛出异常，消息中会指出该条目。
- 即使 `targetDir` 是相对路径，`unzip` 也返回绝对路径。
- 条目的时间是固定的，因此相同的文件总是得到相同的字节，归档可以计算校验和，也可以缓存。

---

<!-- en: c0aaf2d667 -->
## Concurrent

线程，以及线程之间安全地分担工作所需的部件（`onion.Concurrent`）。

线程池有固定数量的普通线程，用来限制同时运行的数量。如果有很多主要在等待的任务，请使用 [`Future::async`](#future-module)。

<!-- en: 711b488ebb -->
### 同时处理多个元素

`parallelMap` 就是 `map`，只是同时处理多个元素：

```onion
val thumbs = files.parallelMap { f -> resize(f) }          // one for each processor
val pages = urls.parallelMap(16) { u -> Http::get(u) }     // at most 16; good for work that waits
```

- 结果按列表的顺序排列。
- 函数抛出异常时，不再开始处理新的元素，该异常会传给调用者。

<!-- en: defc5db665 -->
### Pool

```onion
val pool = Concurrent::pool(4)                     // or Concurrent::pool() for one per CPU
val bodies = pool.mapAll(urls, (u) -> Http::get(u))
pool.close()
```

- 无论哪个先完成，`mapAll` 都**按输入的顺序**返回结果。某个元素失败时，它会等其他元素完成，然后抛出异常。
- 用完后请关闭线程池。忘记关闭的线程池不会妨碍程序结束。

完整 API：

- `Concurrent::cpus()`：这台机器可用的处理器数量（不带参数的 `Concurrent::pool()` 就采用这个大小）
- `pool.size()`：这个线程池的线程数
- `pool.submit(f)`：在工作线程上运行 `f`，返回 `Future`
- `pool.mapAll(items, f)`：见上文
- `pool.close()`：不再接受工作，并中断正在运行的工作
- `pool.awaitClose(timeoutMillis)`：不再接受工作，并等待正在运行的工作；返回是否全部在时限内完成

<!-- en: 93c890d766 -->
### 重复执行的工作

```onion
val cleanup = Concurrent::every(60000L) { store.purge() }   // now, then a minute after each run ends
cleanup.close()                                             // waits for the run in progress
```

- 所有执行都在同一个线程上进行，因此不会有两次重叠。
- 抛出异常的那一次会作为错误记入日志，下一次照常执行。
- `close()` 从不中断正在进行的执行。`awaitClose(timeoutMillis)` 最多等待指定的时间，并返回工作是否已经结束。
- 代码块自己也可以调用 `close()`，那么这一次就是最后一次。
- `isClosed()` 返回是否已经关闭。该线程是守护线程，不会让程序保持运行。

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

- 请优先使用 `withLock`，而不是 `acquire` 和 `release`。如果两者之间的代码抛出异常，锁会一直被占用，其他线程将永远等待。
- 通道总是有容量上限，因此发送得再快也不会占满内存。它拒绝 `null`，因为 `null` 表示“什么也没收到”。

完整 API：

- `Concurrent::counter()` / `Concurrent::counter(initial)`
- `counter.get()` / `counter.increment()` / `counter.decrement()` / `counter.add(delta)` / `counter.set(next)`
- `counter.compareAndSet(expected, next)`：仅当值仍等于 `expected` 时才设置
- `Concurrent::lock()`
- `lock.withLock(body)`：见上文
- `lock.acquire()` / `lock.release()`：手动取得和归还锁
- `lock.tryAcquire()`：仅当锁空闲时取得；返回是否取得
- `lock.isHeld()`：锁当前是否被占用
- `Concurrent::channel(capacity)`：返回 `Channel[T]`；用声明的类型（`val c: Concurrent.Channel[String] = ...`）或 `Concurrent::channel[String](capacity)` 指定 `T`。不指定时，通道接受任何值，`receive()` 返回 `Object`
- `chan.send(item)` / `chan.trySend(item)`：已满时，前者等待，后者返回 false
- `chan.receive()` / `chan.receiveTimeout(timeoutMillis)`：前者等到有内容到达（通道已关闭且取空后为 null），后者超时后返回 null
- `chan.size()` / `chan.isEmpty()`
- `chan.close()` / `chan.isClosed()`：拒绝之后的发送，包括正在等待空位的发送；已在队列中的内容仍可接收，之后 `receive()` 返回 null
- `chan.drain()`：取出当前队列中的全部内容，使通道变空

---

<!-- en: 6094fc3998 -->
## Retry

对偶尔失败的操作（例如网络调用）进行重试（`onion.Retry`）。

```onion
val page = new Retry(3).run { download(url) }        // three tries at most
```

- 最后一次也失败时，抛出那次的异常。
- 第二次尝试前等待 200 毫秒，之后每次加倍，但不超过 30 秒。
- 每次等待会随机缩短，最多缩短一半，因此许多程序不会在同一时刻一起重试。
- `new Retry(5, 100L)` 从 100 毫秒开始。`new Retry(5, 100L, 2000L)` 最多等待两秒。

`onlyIf` 指定哪些异常值得重试。其他异常会立即抛出：

```onion
val text = new Retry(3).onlyIf((e) -> e is java.io.IOException).run { download(url) }
```

`runUntil` 用于以返回值表示失败的调用。最后一次尝试后，它返回得到的结果：

```onion
val reply = new Retry(3).runUntil(() -> Http::request("GET", url).send()) { r -> r.isOk() }
```

只重试可以安全执行两次的操作。即使没有收到回答，订单也可能已经送达。

<!-- en: 83ca616e75 -->
## Cache

保存获取较慢的结果（`onion.Cache`），有条目数量上限和保存时限。

```onion
val users = new Cache[Long, String](1000, 60000L)    // 1000 entries, each for a minute
val name = users.get(42L) { loadName(42L) }          // loads it only when it is not there
```

- 多个线程可以共用一个缓存。多个线程同时请求一个不存在的键时，由一个线程加载，其他线程等待它的结果。
- 缓存已满时，淘汰最久没有使用的条目。
- 不指定时间的 `new Cache[K, V](1000)` 会一直保存条目，直到它被挤出。
- 加载时抛出异常的话不会保存结果，因此下一次 `get` 会重新尝试。

| 方法 | 作用 |
|---|---|
| `cache.get(key) { ... }` | 该值；不存在或已过期时会先加载 |
| `cache.find(key)` | 该值；不存在时为 `null` |
| `cache.put(key, value)` | 保存一个值 |
| `cache.remove(key)`, `cache.clear()` | 忘记一个键，或全部 |
| `cache.size` | 其中有多少条目 |

<!-- en: 01a17a5ecd -->
## Db

通过 JDBC 使用 SQL。驱动不随附，由项目自己声明：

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

对于不需要凭据的数据库（SQLite、H2），`Db::connect(url)` 还有只带一个参数的形式：`Db::connect("jdbc:sqlite:local.db")` 就是 `Db::connect(url, null, null)`。

值总是**绑定**的，从不拼接到 SQL 中，因此 `WHERE name = ?` 对任何名称都是安全的，也不会不小心拼出 SQL 字符串。

- List 可以填充 `in (?)`：`db.query("... WHERE id IN (?)", ids)` 会变成 `IN (?, ?, ?)`。空 List 不匹配任何行。对 `not in (?)` 使用空 List，或在其他任何位置使用 List，都是错误。
- 枚举常量按其名称写入，`queryAs` 也按名称读回。

代码块返回时事务提交，抛出异常时事务回滚并重新抛出。它返回代码块的返回值：`val id = db.transaction { t -> t.insert("...") }`。返回 `Result.Err` 的代码块也会回滚，调用返回该 `Err`。没有可能忘记配对的 `begin`/`commit`：如果手动配对之间的代码抛出异常，连接会留着未结束的事务，之后无关的语句就会加入其中。

一行是从列标签到值的 `Map`，按查询的顺序排列。用的是标签，因此 `SELECT x AS y` 得到 `y`。两列标签相同会报错，而不是悄悄丢掉一列；请用 `AS` 为其中一列取别名。列名不区分大小写：H2 对 `select id` 报告 `ID`，`row["id"]` 仍能读取。

<!-- en: dfe5e761c4 -->
### 把行读成记录

`queryAs` 把每一行读入记录，`queryOneAs` 读取第一行，没有时返回 null：

```onion
record User(id: Long, name: String, age: Int?, createdAt: java.time.LocalDate)

val users: List[User] = db.queryAs(User::class, "SELECT * FROM users")
val one: User?        = db.queryOneAs(User::class, "SELECT * FROM users WHERE id = ?", 7)
```

- 组件读取同名的列，忽略大小写和 `_`：`createdAt` 读取 `created_at`。其他列会被忽略。
- 没有对应列的组件取其默认值：`tags: List[String] = []`。
- 以下情况是错误，并会指出列和组件：既没有这样的列，也没有默认值；不是 `T?` 的组件遇到 NULL；值与类型不符（`Int` 遇到 3000000000）。
- 组件可以是数字、`String`、`Boolean`（0 和 1 也可以，用于 SQLite）、按名称读取的枚举、`LocalDate`、`LocalDateTime`、`Instant`，或驱动自己的类型。

<!-- en: 406eb23575 -->
### 连接池

一个 `Conn` 只属于一个线程。服务器或任何在多个线程上运行的代码，请使用连接池：

```onion
val db = Db::pool("jdbc:postgresql://localhost/app", "user", "secret", 20)   // at most 20 connections

db.query("SELECT * FROM users")                    // borrows a connection for this call
db.transaction { conn -> conn.update("...") }      // one connection for the whole body
val n = db.withConnection { conn -> conn.queryValue("SELECT 1") }
db.close()
```

- 在 `transaction` 或 `withConnection` 的代码块中，请使用传入的连接。在那里对连接池进行调用会取得第二个连接，而且在事务之外。
- 如果所有连接连续 30 秒都在使用中，调用就会失败。
- 不指定大小时，`Db::pool(url)` 和 `Db::pool(url, user, password)` 最多保存 10 个连接。

<!-- en: 87d5b6dded -->
### 数据库结构迁移

迁移是扩展 `Migration` 的类。项目在 `db/migrate` 的每个文件中放一个，由 [`onion db:migrate`](../tools/project-cli.md#onion-generate-migration-onion-db) 运行。[数据库指南](../guide/database.md#change-the-schema)从头讲起。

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

`createTable` 会自动添加键列 `id`，`createTableWithoutId` 则不会。

| 在 `createTable` 的代码块中 | 列 |
|---|---|
| `string`（`limit`，默认 255）、`text` | 文本 |
| `integer`, `bigint`, `float`, `decimal` (`precision`, `scale`) | 数字 |
| `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` | 数据库自己对应的类型 |
| `column(name, "tsvector")` | 按数据库的写法指定的类型 |
| `references("user")` | `user_id` 及其索引；`foreignKey = true` 会检查该用户是否存在 |
| `timestamps()` | `created_at` 和 `updated_at`，插入行时设置 |
| `index(["a", "b"])` | 索引，不是列 |
| `foreignKey("boss_id", "users")` | 上面某一列的外键 |
| `primaryKey(["a", "b"])` | 用 `createTableWithoutId` 创建的表的键 |

- 每种列都可以带 `nullable = false`，大多数可以带 `default = ...`；默认值写成 `sql("...")` 时是 SQL。
- `string`、`integer`、`bigint`、`uuid` 和 `column` 可以带 `unique = true`。

| 在 `change` 中 | 回滚时 |
|---|---|
| `createTable`, `createTableWithoutId` | 删除表 |
| `renameTable`, `renameColumn` | 恢复旧名称 |
| `addColumn(table, name, type, ...)`, `addTimestamps(table)` | 删除列 |
| `addIndex(table, columns)`, `addReference(table, name)`, `addForeignKey(table, toTable)` | 将其删除 |
| `removeIndex`, `removeReference`, `removeForeignKey` | 按给出的选项重新添加 |
| `removeColumn(table, name, type, ...)`, `dropTable(table) { t -> ... }` | 重新创建，但没有数据 |
| `changeColumnNull(table, name, nullable)`, `changeColumnDefault(table, name, from, to)` | 设回旧值 |
| `reversible { dir -> dir.up { ... }; dir.down { ... } }` | 运行 `down` |
| `removeColumn(table, name)`, `dropTable(table)`, `changeColumn`, `execute(sql)`, `db()` | 是错误，在做出任何更改之前就会报告 |

对于最后一行，请用 `up` 和 `down` 代替 `change`，或使用 `reversible`。`db()` 是连接，可用来读取或修改行。

- **每个迁移是一个事务。** 失败时，PostgreSQL 和 SQLite 会全部撤销。MySQL、MariaDB 和 H2 无法撤销结构更改：在这些数据库上，一个迁移只放一项更改。
- **不能在事务中运行的语句**，例如 PostgreSQL 的 `CREATE INDEX CONCURRENTLY`，请放在单独的迁移中，并写上 `override def transactional(): Boolean = false`。
- **表 `schema_migrations`** 记录已运行的版本。合并分支带来的、比最后一个更早的迁移仍会运行。
- **SQLite 不能修改列**，也不能给已存在的表添加外键。在那里 `changeColumn`、`changeColumnNull`、`changeColumnDefault` 和 `addForeignKey` 都是错误。MySQL 没有 `changeColumnNull`：请使用 `changeColumn`。

程序可以运行构建时附带的迁移，也可以运行自己持有的迁移：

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
### 数据库结构与初始数据

`db/schema.on` 中是扩展 `Schema` 的类 `DbSchema`。`onion db:migrate`、`db:rollback` 和 `db:migrate:redo` 根据数据库中的表写出它。`db/seeds.on` 中是你的类 `DbSeeds`，它扩展 `Seeds`。

```onion
db.loadSchema()                            // the tables of db/schema.on, on a Conn or a Pool
db.migrate()                               // only what is newer than the schema
db.seed()                                  // db/seeds.on

new Migrations(conn).schema()              // the source of db/schema.on, from the tables now
```

- **`loadSchema` 需要空的数据库。** 它从不删除表。
- **初始数据是一个事务。** 在 `run` 中，`db()` 是连接；`insertOnce(table, key, others)` 会添加一行，除非已有一行具有 `key` 中的各列。
- **结构中包含：** 表、列、键、外键和索引，带条件或表达式的索引也包含在内。不包含视图、触发器、检查约束、计算列，以及 PostgreSQL 的枚举和扩展。需要这些的项目应改为运行迁移：`onion db:migrate --no-dump`。
- **请载入与来源同类的数据库。** Onion 没有对应名称的类型，会按该数据库的写法写出。

<!-- en: d4f8d0d53b -->
### 两者通用的类型

`Db.Session` 是 `Conn` 和 `Pool` 共同的接口：在只运行语句的类中接收 `Db.Session`，测试时就可以传入单个连接。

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

<!-- en: 0dba842083 -->
### 变换

结果映射保持接收者的迭代顺序。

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

尾随 lambda 不需要参数类型：`m.map { k, v -> k + "=" + v }`。

<!-- en: dd34263ba5 -->
### 查询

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
### 由列表构造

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
