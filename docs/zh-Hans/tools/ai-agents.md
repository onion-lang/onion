<!-- en: 0adba3b5cc -->
# Onion 与 AI 智能体

Claude Code、Codex 等 AI 智能体会根据 Java、Scala 和 Kotlin 来猜测 Onion 的写法，而且常常猜错。`onion mcp` 让它改为直接查询：检查代码、查找方法，并阅读你所安装版本的文档。

<!-- en: 8b91556a0a -->
## 安装设置

先安装高于 0.170.0 的 Onion，再为你的智能体安装插件：

| 智能体 | 操作 |
|---|---|
| Claude Code | `claude plugin marketplace add onion-lang/onion`，然后 `claude plugin install onion@onion-lang` |
| Codex | `codex plugin marketplace add onion-lang/onion`，然后 `codex plugin add onion@onion-lang` |
| Antigravity | `git clone --depth 1 https://github.com/onion-lang/onion`，然后 `agy plugin install ./onion/plugins/onion` |
| 其他 | 以参数 `mcp` 启动 `onion`，通过标准输入和标准输出通信 |

插件带来以下内容：

| 组成部分 | 作用 | 适用于 |
|---|---|---|
| 技能 | 用一页篇幅讲授这门语言，仅在智能体编写 Onion 时使用 | 以上三种 |
| MCP 服务器 | 下面列出的工具 | 以上三种 |
| 每次编辑后检查 | 对项目运行 `onion check`，并把错误交给智能体，由它不经询问直接修正 | Claude Code、Codex |
| 语言服务器 | 跳转到定义、查找引用 | Claude Code |

- **Codex 会询问一次**是否信任这项检查。可以用 `/hooks` 查看它。
- 没有错误时，**检查不会输出任何内容**；对于 `.on` 以外的文件，它什么也不启动。
- **不使用插件时，**`claude mcp add onion -- onion mcp` 或 `codex mcp add onion -- onion mcp` 只添加这些工具。

要与项目的所有参与者共享这些工具，请在项目顶层提交一个 `.mcp.json`：

```json
{
  "mcpServers": {
    "onion": { "command": "onion", "args": ["mcp"] }
  }
}
```

`onion` 必须在 `PATH` 中。否则请写出它的完整路径。

<!-- en: 5e963057cd -->
## 智能体得到什么

| 工具 | 作用 |
|---|---|
| `check` | 代码片段、文件或整个项目的错误和警告。不运行任何代码 |
| `run` | 运行代码片段、脚本或项目，返回退出码和输出 |
| `test` | 运行项目的测试，或指定名称的测试 |
| `debug` | 运行并显示变量：在发生异常时、在某一行，或在函数的每一行 |
| `members` | 某个类型的方法及其签名，例如 `List[Int]` 的方法 |
| `docs` | 搜索本文档，返回能够回答问题的部分。也可以返回一整页或其中一节 |
| `explain` | 某个错误代码的含义 |

- **相对路径**以启动服务器时所在的目录为起点。
- **`run`、`test` 和 `debug` 以你的权限运行代码。**智能体通常会在调用前询问。`onion mcp --read-only` 则不提供它们。
- **它们会自行停止：**60 秒后，或到达智能体给出的时限（最长 10 分钟）。每个输出流在 30,000 字节处截断。
- **`check` 可能会下载**项目或 `//> using dep` 行中指定的库。

<!-- en: 6e2185b66c -->
## 给项目的说明

智能体会先读取 `AGENTS.md` 或 `CLAUDE.md` 之类的文件。几行就够了：

```markdown
This project is written in Onion. Before writing it, load the onion skill, or read
the page tools/ai-agents, section "The language on one page", with the `docs` tool of the onion MCP server.
After each edit run `onion check`. Before you finish run `onion test`.
When a result is wrong, look at the variables with `onion debug` instead of adding println.
```

<!-- en: 4c4c33ec92 -->
## 查看程序内部

智能体无法在调试器中点击操作。`debug` 则用一次调用给出答案：它运行程序，在指定的位置记下变量，然后继续。

| 问题 | 参数 |
|---|---|
| 为什么抛出异常？ | `{"path": "cart.on"}` |
| 这里的值是什么？ | `{"path": "cart.on", "at": ["7 if sum > 100"]}` |
| 是哪一行让结果出错？ | `{"path": "cart.on", "trace": ["total"]}` |
| 这个测试为什么失败？ | `{"tests": ["empty cart"], "at": ["cart.on:7"]}` |
| 它卡在哪里？ | `{"path": "cart.on", "timeoutSeconds": 5}` |

命令行中也有同样的功能：[`onion debug`](../guide/debugging.md#see-the-variables-without-stepping)。

<!-- en: a5489367f7 -->
## 一页看懂这门语言

这个程序可以原样运行。它展示了与 Java、Scala 和 Kotlin 差别最大的部分。

```onion
import {
  java.time.LocalDate
  java.util.concurrent.ConcurrentHashMap as Table
}

// Values. Types are inferred; `var` can change.
val name: String = "Onion"
var count = 0
val big = 42L
val maybe: String? = System::getenv("HOME")       // `?`: may be null
val home = maybe ?: "/tmp"                        // a default instead of null
val length = maybe?.length()                      // null when maybe is null
println("#{name} has #{count + 1} user in #{home}, #{length}")

// Control flow: no parentheses around the condition. `if` and `match` are also expressions.
val size = if big > 10L { "large" } else if big > 5L { "medium" } else { "small" }
foreach i in 1..3 { count += i }
for var i: Int = 0; i < 3; i++ { if i == 1 { continue } }
while count > 0 { count -= 1 }

// Collections. A List and a Map read and write with [].
val xs = [3, 1, 2]
val ages = ["ann": 31, "bob": 25]
val none: Map[String, Int] = [:]
println(xs[0] + xs.size)
println(xs.map { x -> x * 2 }.filter { x -> x > 2 }.sorted())
foreach (person, age) in ages { println(person + " " + age) }
val table = new Table[String, Int]()

// Functions. The last expression is returned only from an expression body and a lambda.
def add(a: Int, b: Int = 1): Int = a + b
def sign(n: Int): String {
  if n < 0 { return "-" }
  return "+"
}
val twice: Int -> Int = x -> x * 2
println(add(b = 5, a = twice(2)) + sign(-1))

// Types. A member section starts with `public:` or `private:`; before it, members are private.
interface Greeter { def greet(who: String): String }
class Polite(val prefix: String) conforms Greeter {
  var used: Int = 0
public:
  def greet(who: String): String {
    used += 1
    return prefix + ", " + who
  }
  static def standard(): Polite = new Polite("Hello")
}
println(Polite::standard().greet("Ann"))

// Records have accessor methods. An enum with `case`s is a closed set of records.
record Point(x: Int, y: Int)
println(new Point(1, 2).copy(y = 9).y())
enum Shape {
  case Circle(radius: Double)
  case Square(side: Double)
}
def area(s: Shape): Double = s match {
  case Circle(r) => 3.14 * r * r
  case q: Square => q.side() * q.side()
}
def word(n: Int): String = n match {
  case 1 | 2 => "few"
  case _ => "many"
}
def kind(v: Object?): String = v match {
  case s: String if s.isEmpty() => "empty"
  case s: String => s
  case _ => "other"
}
println(area(new Circle(1.0)) + kind("text") + word(2))

// Errors.
try {
  println(Integer::parseInt("x"))
} catch e: NumberFormatException {
  println("not a number: " + e.getMessage())
} finally { println(LocalDate::of(2026, 1, 2)) }

// JSON, read into a typed value.
record User(name: String, tags: List[String]) { shape doc = json }
User::doc().parse("{\"name\": \"ann\", \"tags\": [\"a\"]}") match {
  case ok: Outcome.Ok => println(ok.value().name())
  case bad: Outcome.Bad => println(bad.defects())
}

// Files. The other modules are listed in reference/stdlib.
if Files::exists("data.csv") { println(file"data.csv".csvRows()) }
```

<!-- en: 24b4f64f7a -->
### 常见错误

| 错误写法 | Onion |
|---|---|
| `if (x > 0) { }`, `switch`, `x ? a : b` | `if x > 0 { }`, `x match { case ... => ... }`, `if x { a } else { b }` |
| `List<String>`, `int`, `String \| null` | `List[String]`, `Int`, `String?` |
| `Files.readText(p)`, `System.out` | `Files::readText(p)`, `System::out` |
| `(String) x`, `x as String.length()` | `(x as String).length()` |
| lambda 中的 `x => x * 2` | `x -> x * 2`；`=>` 属于 `case` |
| `list.stream().map(f).collect(...)` | `list.map(f)` |
| `"$name"`, `"${name}"` | `"#{name}"` |
| `class A : B`, `implements I` | `class A extends B conforms I` |
| 用 `A(int x) { }` 作为构造函数 | `def this(x: Int) { }` |
| 对记录使用 `point.x` | `point.x()` |
| `x ?? y` | `x ?: y` |
| `import java.util.*;` | `import { java.util.* }` |

<!-- en: e5c5a1cc5b -->
## 从其他智能体进行检查

`onion check --hook` 从标准输入以 JSON 读取智能体刚刚做了什么，并检查其中提到的 `.on` 文件。如果有错误，就把它们打印到标准错误，并以 `2` 退出。

| 智能体 | 它读取的事件 |
|---|---|
| Claude Code | `{"tool_input": {"file_path": "/work/cart.on"}}` |
| Codex | `{"cwd": "/work", "tool_input": {"command": "*** Update File: cart.on ..."}}` |

<!-- en: e0d1c58e29 -->
## 不使用 MCP

从命令行也能得到同样的答案：带 `--format json` 的 [`onion check`](project-cli.md#onion-check)、[`onion explain`](project-cli.md#onion-explain)，以及 [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping)。
