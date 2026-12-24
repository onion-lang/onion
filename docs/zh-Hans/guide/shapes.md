<!-- en: fa95b38a87 -->
# Shape

**shape** 描述文本与带类型的值之间如何对应。只需声明一次，解析、输出和错误报告就都来自这一份描述。

<!-- en: 18daa864af -->
## `from re"…"` 还是 `shape`？ {#from-re-or-shape}

两者都从正则表达式为记录派生解析器，区别在于失败时给你什么。

| 你需要 | 写法 |
|---|---|
| 一个值或 `null`；跳过坏行 | `record R(...) from re"…"` → `R::parse`, `R::parseAll` |
| 某一行失败的原因，或用 `print` 写回 | `record R(...) { shape name = re"…" }` → `R::name()` |
| 一个记录有多种格式 | 多个 `shape` 子句（可以与 `from` 并存） |

简单地说：只关心匹配结果时用 `from`，也关心其余部分时用 `shape`。

<!-- en: a750fa35e5 -->
## `derive!(Json, Yaml)` 还是 `shape doc = json`？ {#derive-or-json-shape}

两者都能把记录转换成 JSON 再转换回来，区别在于适用范围和失败时给你什么。

|  | `derive!(Json, Yaml)` | `shape doc = json` |
|---|---|---|
| 组件 | 标量、日期、枚举、`T?` | 标量、日期、枚举、`T?`、`List`、`Map`、嵌套记录 |
| 失败 | `null` | `Outcome`，包含每个缺陷及其路径 |
| 格式 | JSON 和 YAML | JSON；也可以用 `= yaml`、`= toml` |
| 调用 | `u.toJson()`, `User::fromJson(s)` | `Doc::doc().print(d)`, `Doc::doc().parse(s)` |
| 附加功能 | `toMap` / `fromMap` | `jsonSchema()`、定律 |

- **`derive!(Json, Yaml)`：** 记录是扁平的，你想要一行就能完成的调用，或者需要 YAML。
- **`shape doc = json`：** 记录中有列表或嵌套的记录，你必须说明输入*为什么*失败，或者需要 JSON Schema。

<!-- en: 8a2247b95e -->
## 它解决的问题

把一行日志读成记录，一直都可以做到：

```onion
record Access(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val rows = Access::parseAll(logText)
```

对一千行运行它，其中五行已损坏，你会得到 995 行。另外五行消失了：没有计数，没有报告，也无法与本来就只有 995 行的文件区分开。对其中一行调用 `Access::parse` 会返回 `null`，而对根本不是访问日志的行，它返回的也是 `null`。

<!-- en: f7052a78f6 -->
## 声明 shape

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}
```

`shape name = ...` 给这个边界起了名字，所以一个记录可以按需要带有多个：

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
  shape tabbed = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
  shape doc    = json
}
```

`shape` 是软关键字，仍然可以当作普通标识符使用。

<!-- en: fadba0313c -->
## 读取

`parse` 返回 `Outcome`：一个值，或没有值的**每一个**原因。

```onion
val o = Access::common().parse(line)
if o.isOk() { println(o.get().path()) }
else        { println(o.describe()) }
```

缺陷知道自己来自哪里，以及预期的是什么：

```onion
Access::common().parse("10.0.0.1 GET")
// ip: ... no. The whole line did not match:
//   expected "match of /(\S+) (\w+) (\S+) (\d+)/", found "10.0.0.1 GET"

Access::common().parse("10.0.0.1 GET /x 99999999999")
//   status: expected Int, found 99999999999      <- a broken field, not a non-match
```

`from re"..."` 无法表达这种区别：两种情况它都返回 `null`。

<!-- en: 01a9d23661 -->
## 读取多行

```onion
val each = Access::common().eachLine(logText)

val rows    = Outcome::values(each)     // the 995 that read
val defects = Outcome::defects(each)    // the 5 that did not, with line numbers

foreach d: Defect in defects {
  println("line " + d.origin().line() + ": " + d.expected())
}
```

如果部分结果没有意义，请改用 `lines()`：它要么全部成功，要么全部失败，并一起报告每个坏行的缺陷。

<!-- en: 8c2aa9eb3d -->
## 写出

shape 既能解析也能输出，而且两者一致：

```onion
val s = Access::common()
s.parse(s.print(row)).get() == row     // true
```

并不是每个模式都能输出。作为分隔符的 `\s+` 没有唯一的写法（到底几个空格？），所以这样的 shape 是只读的，并且会说明这一点：

```onion
record Pt(x: Int, y: Int) {
  shape loose = re"(-?\d+)\s+(-?\d+)"
}

Pt::loose().canPrint()     // false
```

这是你可以询问的问题，而不是一个悄悄缺失的方法。

有些 shape 可以输出，但如果输出某个值会破坏往返一致性，它仍会拒绝。`lines()` 和 `sepBy(separator)` 用分隔符（换行或指定的分隔文本）连接各元素的输出，以便读回时能把真正的边界与元素自身的内容区分开。如果某个元素的输出已经包含该分隔符，连接后就会悄悄多出一个假元素。此时两者都不会写出错误的文本，而是抛出 `IllegalArgumentException`，并指明有问题的元素的索引：

```onion
val intList: Shape[List[Int]] = intShape.sepBy(",")
intList.print(evilInts)   // throws: element at index 1 contains the separator, ...
```

`shape name = config` 在上一层也有同样的保护：`key = value` 行一直延伸到行尾，所以文本中含有换行的值也无法表示。`print` 和 `printLossless` 会抛出异常并指明有问题的字段，而不会插入一个多余的假条目。

<!-- en: a0f46e4061 -->
## 文档

写格式的名字而不是模式，就可以读取结构化文档，组件的名字作为键：

```onion
record Person(name: String, age: Int) {
  shape doc = json
}

Person::doc().parse("{\"age\": 30}")
//   name: expected String, found absent
```

支持的格式有 `json`、`yaml`、`toml` 和 `config`。无法识别的名字是编译错误（E0076）。

<!-- en: d1e2b8041e -->
### 列表、嵌套的记录和缺少的键

`json`、`yaml` 或 `toml` shape 读取的是结构，不只是标量。除了标量类型，它的组件还可以是：

- 标量 `S` 的 `List[S]`：由该标量组成的 JSON 数组
- `R`，即自己声明了 json、yaml 或 toml shape 的记录：嵌套的对象
- 这种记录的 `List[R]`：对象数组
- 带有 `case` 并声明了 json shape 的枚举：[多种对象之一](#one-of-several)
- 没有 `case` 的枚举：常量的名字
- `java.time` 的值、`BigDecimal`、`BigInteger`、`UUID` 或 `URI`：[见下文](#dates-money-and-enums)
- 以上任何类型的 `Map[String, T]`：键不固定的对象
- 以上任意一种的 `T?`：键可以缺少或为 `null`，此时组件为 `null`

```onion
record Action(owner: String, task: String) {
  shape doc = json
}

record Summary(title: String, decisions: List[String], actions: List[Action], lead: Action?) {
  shape doc = json
public:
  static def nested(): Boolean
    ensures result
  {
    val v = new Summary("sync", ["ship"], [new Action("sato", "review")], null)
    return Summary::doc().parse(Summary::doc().print(v)).get() == v
  }
}
```

嵌套的记录通过按声明顺序的**第一个** json shape 来读取；没有 json shape 时，使用第一个 yaml 或 toml shape。记录可以在任何地方声明，甚至可以包含它自己（`record Node(name: String, kids: List[Node])`）。

失败仍会累积，每个失败都给出发生位置的完整路径。坏元素不会掩盖它的兄弟元素：

```onion
Summary::doc().parse("{\"title\": \"t\", \"decisions\": [\"a\", 3], \"actions\": [{\"owner\": \"o\"}, 5]}")
//   decisions[1]: expected String, found 3
//   actions[0].task: expected String, found absent
//   actions[1]: expected object, found 5
```

`yaml` shape 用同样的方式读取工作流或 compose 文件，`toml` shape 则读取 `Cargo.toml`，缺陷信息会指出所在的行：

```onion
record Step(name: String?, uses: String?, run: String?) { shape doc = yaml }
record Job(steps: List[Step]) { shape doc = yaml }

val job = Job::doc().parse(Files::readText("job.yaml"))
job.defects().forEach { d -> println(d) }
// <input>:4: steps[1].run: expected String, found 5
```

<!-- en: 65ae96a76b -->
### 日期、金额和枚举

这些类型不需要自己的 shape：

```onion
import {
  java.math.BigDecimal
  java.time.LocalDate
}

enum State { DRAFT, SENT, PAID }

record Invoice(number: String, due: LocalDate, state: State, amounts: Map[String, BigDecimal]) {
  shape doc = json
}

val text = """{"number": "A-1", "due": "2026-01-31", "state": "SENT", "amounts": {"JPY": 1200, "USD": 19.99}}"""
val invoice = Invoice::doc().parse(text).get()
println(invoice.due().plusDays(30L))       // 2026-03-02
println(invoice.amounts()["USD"])          // 19.99

Invoice::doc().parse(text.replace("SENT", "sent")).defects().forEach { d -> println(d) }
// <input>:1: state: expected "DRAFT" or "SENT" or "PAID", found "sent"
```

| 组件 | 在文档中 |
|---|---|
| `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime`, `Instant` | ISO 8601 文本；在 TOML 中是专门的日期类型 |
| `Duration` | `1h30m`、`2d 4h`、`1.5s`、`250ms`，或 `PT1H30M` 这样的 ISO 8601 文本。写出时用 ISO 8601 |
| `BigDecimal`, `BigInteger` | 数字，每一位都会保留；内容是数字的文本也能读取 |
| 枚举 | 常量的名字，必须完全一致 |
| `UUID`, `URI` | 文本 |

<!-- en: 5c7ade45af -->
### 默认值

在 `json`、`yaml`、`toml` 或 `config` 文档中，如果键不存在，就使用组件的默认值：

```onion
record Service(host: String, port: Int = 8080, note: String? = "none") {
  shape doc = json
}

println(Service::doc().parse("{\"host\": \"a\"}").get())
println(Service::doc().parse("{\"host\": \"a\", \"note\": null}").get())
// Service(host=a, port=8080, note=none)
// Service(host=a, port=8080, note=null)
```

- 存在的键照常读取。错误的值是缺陷，不会退回默认值。
- 对于 `T?`，明确写出的 `null` 会保留。对于其他组件，它是缺陷。
- 默认值可以读取前面的组件：`record Span(from: Int, to: Int = from + 1)`。
- `print` 会写出每个组件。`config` shape 的 `parseLossless` 和 `printLossless` 不会为使用了的默认值添加行。对有默认值的组件，`config` shape 无法写出 `null`，会抛出 `IllegalArgumentException`。
- 正则 shape 和 `derive!` 不使用默认值。

<!-- en: c64a14effd -->
### 每种格式能读什么

只有 `json`、`yaml` 和 `toml` 能读取列表、映射和嵌套记录。正则和 `config` 的 shape 为每个组件读取一个值：标量、日期、枚举、`BigDecimal`、`UUID`：

```onion
import { java.time.Instant }

enum Level { INFO, WARN, ERROR }
record Line(at: Instant, level: Level, text: String) from re"(\S+) (\w+) (.*)"

val line = Line::parse("2026-12-24T10:00:00Z WARN disk is full")
println(line?.level())                                        // WARN
println(Line::parse("2026-12-24T10:00:00Z LOUD disk"))        // null: no such Level
```

由于记录的每个 shape 读取的是相同的组件，混用它们的记录也受此限制。E0061 会指出无法读取该组件的子句。

正则和 `config` 的 shape 与其他格式一样接受 `T?`：键不存在，或捕获组没有参与匹配时，读作 `null`，而不是缺少的非空组件所得到的非空替代值（`String` 为 `""`）。`derive!(Json, Yaml)` 也接受 `T?`：缺少的键或 JSON 的 null 读作 `null`，`null` 组件会写回真正的 JSON/YAML `null`，而不是省略键。无论哪种方式，键存在但类型错误时，整个记录仍会失败。

<!-- en: c74b8c01ce -->
### 多种对象之一 {#one-of-several}

带有 `case` 的枚举可以读取属于几种之一的对象。键 `type` 说明是哪一种：

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Left(number: Int)
  case Closed
}

Event::doc().parse(text) match {
  case Outcome.Ok(Renamed(title)) => println("now " + title)
  case Outcome.Ok(event) => println("something else: " + event)
  case Outcome.Bad(defects) => foreach d in defects { println(d) }
}
```

| 值 | 文本 |
|---|---|
| `new Renamed("Plan")` | `{"type":"Renamed","title":"Plan"}` |
| `new Closed()` | `{"type":"Closed"}` |

- 该子句写在第一个 `case` 之前。
- 未知或缺少的 `type` 是位于 `type` 的缺陷，其中会列出各个 case。
- JSON Schema 是 `anyOf`，TypeScript 类型是联合类型。

<!-- en: d62ad7f053 -->
### 用于结构化输出的 JSON Schema

json shape 可以把它所读取的文档描述为 JSON Schema，也就是 LLM 的结构化输出模式所接受的形式。这样，记录就是答案的唯一描述，不必再手写一份需要与它保持同步的 schema：

```onion
Summary::doc().jsonSchema()
// {"type":"object",
//  "properties":{"title":{"type":"string"},
//                "decisions":{"type":"array","items":{"type":"string"}},
//                "actions":{"type":"array","items":{"type":"object", ... }},
//                "lead":{"anyOf":[{"type":"object", ... },{"type":"null"}]}},
//  "required":["title","decisions","actions"],
//  "additionalProperties":false}
```

每个对象都是封闭的（`additionalProperties: false`），并要求每个没有默认值的非空组件；可空组件允许 `null`。整数变成 `integer`，`Double`/`Float` 变成 `number`。schema 是 JSON 文本；`Json::parse` 可以把它变成映射，以便嵌入请求体。

`hasJsonSchema()` 回答 shape 能否做到这一点。只有 json shape 可以；其他 shape 的 `jsonSchema()` 会抛出异常，而不会描述它不读取的文档。

`describe(component, text)` 给一个组件附加 `"description"`，用来提供手写 schema 中的那种字段说明。结构化输出的质量取决于它，而这不需要改动语言：

```onion
val schema = Summary::doc()
  .describe("title", "a one-line summary of the decision")
  .describe("risk", "1 (low) to 5 (high)")
  .jsonSchema()
```

它返回一个新的 shape；解析和输出不变，调用可以串联。在 `jsonSchema()` 会抛出异常的地方，它抛出 `UnsupportedOperationException`；如果 shape 没有该名字的组件，则抛出 `IllegalArgumentException`。

<!-- en: 05c294239e -->
## 文件与 URL

```onion
val one  = file"person.json".read(Person::doc())
val many = file"access.log".eachLine(Access::common())
val api  = http"https://example.com/p".read(Person::doc())
```

每个缺陷都带有路径或 URL，所以失败会说明是*哪个*资源。无法读取的文件也是缺陷，而不是异常：在边界上，读取可能不存在的东西是平常的情况。

方法名是 `read` 而不是 `as`，因为 `as` 是类型转换的关键字。

<!-- en: c690ea02eb -->
## 无损 shape：L1 与 L2

每个能输出的 shape 都保证 **L1**，即往返定律：`parse(print(v)) == Ok(v)`。反向的定律 **L2**，即 `print(parse(t)) == t`，一般并不成立，原因很平常：`"007"` 是完全有效的 `Int`，但会输出为 `"7"`；只有空白不同的两个文档会解析出相同的结果。同时满足 L2 的 shape 是**无损的**，编辑后写回正是建立在无损之上。

`shape name = config` 是第一个无损 shape：带注释的 `key = value` 文档。`parseLossless` 返回值以及一个 `Residue`，其中是 shape 没有用到的一切：注释、空行、键的顺序、间距、未知的键，以及每个值原来的写法。`printLossless` 把两者重新组合起来：

```onion
record Server(host: String, port: Int, debug: Boolean) {
  shape cfg = config
public:
  static def l2(): Boolean
    ensures result
  {
    val t = "# prod\nhost = h\nport = 007\ndebug = true\n"
    val r = Server::cfg().parseLossless(t).get()
    return Server::cfg().printLossless(r.value(), r.residue()) == t
  }
}
```

关键在于谓词 `ensures result`：L2 不是一句注释，而是在构建时由机器检查；不再满足它的 shape 将无法编译。编辑也使用同一对方法：改变一个组件时，只有它的值所在的位置会重新输出；*未改变*的组件保留原来的写法，所以除非程序真的改变了端口，`007` 仍然是 `007`。

无损是一种声明，而不是默认属性：`isLossless()` 会如实回答，有损的 shape 会拒绝 `parseLossless`，而不是用空的 residue 假装支持，而且 residue 只能被产生它的 shape 接受。

配置文件中的 `String` 值遵循一条规则：双引号中的文本按原样读取，其他文本去掉首尾空白。`print` 只在需要时才给值加引号（首尾有空白、以 `"` 开头或包含 ` #`），所以 L1 往返不会丢失空格：

| 文件中 | 读作 |
|---|---|
| `name = "Alice"` | `Alice` |
| `name =   Alice  ` | `Alice` |
| `name = "  Alice  "` | `  Alice  ` |
| `name = Alice   # admin` | `Alice` |
| `name = "A #1"  # admin` | `A #1` |
| `name = a#b` | `a#b` |

空白之后的 `#` 在任何组件中都表示行尾注释的开始。需要包含 ` #` 的值请加引号。通过 `printLossless` 编辑时会保留该行的注释。

在引号内，`\"` 是引号，`\\` 是反斜杠；其他反斜杠保持不变。带引号的值缺少结尾的 `"`，或内部有未转义的 `"`，都是该行的 `Defect`。

<!-- en: 3c7a3189b5 -->
### 通过透镜编辑文件

`Lossless` 是一个透镜：`edit` 只更新值，`render` 通过 residue 重新组合文本。`file"..."` 提供逐字节忠实的读取，于是“改变配置中的一个键而不破坏文件”这件临时编写的配置编辑器都会做错的事，只需三行；写在 `tool` 中时，写回还是一个经过声明和检查的效果：

```onion
val lens = file(path).readLossless(Server::cfg()).get()
val out  = lens.edit { v -> v.copy(port = 9090) }.render()
Files::writeText(path, out)
```

之后的 `diff` 恰好显示一行改动。演示程序（`run/ConfigEditDemo.on`）以 tool 的形式运行它，所以 `--plan` 会在执行任何操作之前显示读取和写入。

<!-- en: 6023207c41 -->
## 在构建时检查 shape

返回 `Boolean` 并写有 `ensures result` 的 `static def` 会在编译时运行，所以往返性质可以由机器检查。如果有参数，则会抽样检查：

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::text().parse(Pt::text().print(p)).get() == p
}
```

如果谓词的参数类型无法抽样，就是错误（E0113），而不是悄悄跳过：没有运行的检查不能看起来像通过了一样。

<!-- en: 13975a5aed -->
## 编写自己的 shape

自带的派生方式（`re""`、`json`、`yaml`、`toml`、`config`）有意设计为封闭的集合，它们的定律随之提供。对编译器从未见过的格式，例如定宽记录、二进制帧或专用的通信协议，请直接实现 `onion.Shape[T]`：

```onion
class FixedWidth conforms Shape[Person] {
public:
  def this {}
  def parse(text: String, origin: Origin): Outcome[Person] { ... }
  def canPrint(): Boolean = true
  def print(v: Person): String { ... }
  def describe(): String = "fixed-width Person"
}

def fixedWidthL1(): Boolean
  ensures result
{
  val s = new FixedWidth()
  val v = new Person("KOTA", 42)
  return s.parse(s.print(v)).get() == v
}
```

组合子 `eachLine`、`sepBy`、`xmap` 和 `orElse` 都直接可用，失败也与所有自带的 shape 一样用 `Outcome`/`Defect` 表达。

你编写的 shape，无需任何声明，构建时就会检查它的往返。构建会抽样生成值，并要求 `parse(print(v))` 得回 `v`：

- 得不回来的值是编译错误（**E0114**），消息中会显示这个值。
- 如果 shape 只能输出一部分值，请重写 `printable(v)`。
- 无法抽样的值类型会得到警告 W0022，进行 I/O 的 shape 会得到警告 W0023。
- 只用于解析的 shape 用 `canPrint(): false` 说明这一点，不会被检查。

像 `fixedWidthL1` 这样的谓词，可以再加上一个你自己选定的值。结果为假时是 E0113。

<!-- en: 7b40655664 -->
## 何时直接使用 `Shapes`

`onion.Shapes` 以普通 API 的形式提供 `shape name = ...` 所派生的四种构造方式，用于为不是你声明的类型创建 shape：

- `Shapes::regex`：`re"..."` 形式
- `Shapes::json`：`json` 形式；它的五参数重载接受扩展的组件标签（`List[Int]`、`Nested`、末尾的 `?`），并为每个组件接受一个返回嵌套 shape 的函数
- `Shapes::yaml`：`yaml` 形式
- `Shapes::toml`：`toml` 形式
- `Shapes::config`：`config` 形式，与 `shape name = config` 一样无损（`parseLossless`/`printLossless`）

<!-- en: 357ead54ab -->
## 另请参阅

- [脚本编程](scripting.md)：scheme 字面量、`|>`、自动命令行界面
- [语言规范](../reference/specification.md#records)
- `run/BrokenLogDemo.on`：在一个程序中展示全部内容
