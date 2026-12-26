<!-- en: 592c9d6056 -->
# 脚本编程

当 shell 脚本复杂到 bash 难以应付时，就可以改用 Onion。本页从头到尾介绍编写脚本所需的工具。

<!-- en: 275a0da261 -->
## 运行脚本

```bash
onion script.on arg1 arg2     # compile in memory and run
onion --watch script.on       # rerun on every save
onion repl                    # interactive REPL
```

脚本可以使用 shebang：

```onion
#!/usr/bin/env onion
println("hello")
```

顶层语句按顺序执行；`args` 保存命令行参数。出现编译错误时，以非零状态退出。

<!-- en: fa4e5194d6 -->
## 命令行参数

```onion
val opts = Args::parse(args)

if opts.flag("verbose") { ... }          // --verbose (-v is flag("v"))
val out = opts.option("output", "a.txt") // --output=x or --output x
val n = opts.intOption("count", 1)       // numeric with default
val files = opts.positional()            // everything else
```

请在 `positional()` **之前**调用 `flag(..)` 和 `option(..)`。`--verbose a.txt` 可能是一个标志加一个文件，也可能是一个带值的选项；解析器在你询问时才作决定。如果只询问了 `flag("verbose")`，`a.txt` 就会回到 `positional()` 中。如果先读取 `positional()`，`a.txt` 还不在里面。

<!-- en: c64dc96ceb -->
## 运行外部命令

```onion
val branch = Proc::run("git", "branch", "--show-current")  // capture stdout, throw on failure

val r = Proc::capture("sh", "-c", "ls missing")            // never throws
if r.failed() { println(r.stderr()) }

val code = Proc::exec("make", "build")                     // inherit console, exit status
```

`Proc::runIn(dir, ...)` 等变体可以指定工作目录。`Proc::command("make").eachLine { l -> ... }` 在输出到达时逐行交给你，`Proc::command("node", "api.js").start()` 则让命令[与脚本同时运行](../reference/stdlib.md#proc-module)。

<!-- en: 5c0426ca91 -->
## 提问、颜色与进度

```onion
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }
if Terminal::confirm("Start on #{port}?", true) { println(Terminal::green("started")) }
Terminal::progress("Copying", Files::glob(".", "*.txt")) { f -> Files::copy(f, f + ".bak") }
```

它们在管道和 CI 中也能正常工作：没有颜色，没有进度条，带预设值的问题直接采用预设值。参见 [Terminal 模块](../reference/stdlib.md#terminal-module)。

<!-- en: fcc4af613c -->
## 文件与通配模式

```onion
val text = Files::readText("config.txt")
Files::writeText("out.txt", text.toUpperCase())

foreach f: String in Files::glob(".", "*.on") {
  println(f)
}
Files::glob("src", "**/*.java")    // recursive
```

<!-- en: 74f8e50199 -->
## JSON 与 HTTP

```onion
val body = Http::get("https://api.github.com/repos/onion-lang/onion")
val v = Json::value(body)
println(v["name"].asString() + " stars=" + v["stargazers_count"].asInt())
```

`Json::value` 返回一个可以逐层访问的值：用索引进入对象和数组，再用 `asString` / `asInt` / `asDouble` / `asBoolean` 转换；路径不存在时，`isNull()` 会告诉你，而不是抛出异常。

<!-- en: ebf03e4cff -->
## 带前缀的字面量

`re"..."` / `file"..."` / `http"..."` 是原始字符串字面量（反斜杠原样保留，无需写成 `\\d`），会被转换为调用 `re(...)`、`file(...)`、`http(...)`：

```onion
val p    = re"\d+-\d+"                        // compiled Pattern
val rows = file"data.csv".csvRows()           // read + RFC 4180 parse, header-mapped
val text = file"notes.txt".text()             // also: lines() / json() / write() / append()
val body = http"https://api.example.com".get() // also: getJson() / post() / postJson()
```

字面量形式与函数形式等价，所以动态的值直接用 `file(path)` 即可。

前缀不限于 `re`/`file`/`http`：**任何标识符**后面紧跟原始字符串，都是带前缀的字面量，会被转换为 `prefix("...")`。所以只要定义一个同名函数，就有了自己的字面量，不需要别的机制：

```onion
def sql(query: String): String = "[SQL] " + query.trim()
def money(raw: String): Double = Double::parseDouble(raw.substring(1))

sql"SELECT * FROM users WHERE id = 5"   // -> sql("SELECT ...")
money"$19.99"                            // -> money("$19.99") -> 19.99
```

标识符必须紧挨着引号（`prefix"..."`）；如果有空格（`prefix "..."`），就只是普通标识符后面跟着一个字符串。保留关键字后面紧跟字符串时不受影响：`return"x"` 仍然是 `return "x"`，而不是函数调用。未定义的前缀得到的是普通的“找不到方法”错误，而不是词法错误。

<!-- en: d2171cc26b -->
## 附带模式的记录

给记录附上一个正则表达式，就会由它派生出带类型的解析器，捕获组会转换为各分量的类型：

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val hits = Access::parseAll(file"access.log".text())   // List[Access], bad lines skipped
val one  = Access::parse(line)                          // Access? (null on no match)
```

如果想知道某一行为什么失败，而不只是得到 `null`，请使用 `shape` 子句。Shape 页面有一张表，说明[该用哪一个](shapes.md#from-re-or-shape)。

<!-- en: 6014fea5de -->
## 用 `derive!` 派生序列化

`derive!(Json)` / `derive!(Yaml)` 根据记录的结构生成某种格式的双向转换，不必手写序列化代码。`derive!` 是宏（`!` 表示在使用处展开），不是类型类。写出用 `u.toJson()`，读入用 `User::fromJson(s)`。

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

u.toJson()                   // {"name":"ko","age":3}
val a = User::fromJson(s)    // User?  (null on bad input)
u.toYaml()                   // name: ko\nage: 3
val b = User::fromYaml(s)    // User?
```

所有格式共用同一个 `toMap` / `fromMap` 核心，所以增加一种格式，只需要标准库中有一个对共用的 `Map` 提供 `parse` / `stringify` 的类型，宏本身不用改。同一个记录可以同时有 `derive!(...)` 和 `from re"..."` 子句。支持的分量类型是标量 String / Int / Long / Double / Float / Boolean / Short / Byte、枚举、`java.time` 的值、`BigDecimal`、`BigInteger`、`UUID`、`URI`，以及它们的 `T?`；列表或嵌套记录是编译错误（E0062）。未知的标记是 E0063。

<!-- en: 57c99ab3eb -->
## 构建时运行的检查

返回 `Boolean` 并写明 `ensures result` 的 `static def`，会在每次构建脚本时由编译器运行。规范就写在代码旁边，而不是放在单独的测试套件里：

```onion
record Pt(x: Int, y: Int) from re"(-?\d+),(-?\d+)" {
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::parse(Pt::format(p)) == p
  static def parsesThreeFour(): Boolean
    ensures result
    = Pt::parse("3,4") == new Pt(3, 4)
}
```

- **没有参数：**方法必须返回 `true`。
- **有参数：**编译器生成样本值，方法对所有样本都必须返回 `true`。`roundtrip` 检查 `parse` 能否读回 `format` 写出的内容。
- **检查失败**是编译错误（E0113）。消息中会显示失败的值。
- **无法抽样的参数类型**同样是 E0113，不会悄悄跳过。

<!-- en: 3ba22ea000 -->
## 管道运算符

`e |> f` 调用 `f(e)`；`e |> f(a)` 把 `e` 作为第一个参数传入。`|>` 前面可以换行，管道会继续：

```onion
file"access.log".lines()
  .map { l -> classify(l) }
  .groupBy { c -> c }
  .mapValues { xs -> xs.size }
  |> println
```

<!-- en: 12f5a57859 -->
## 自动 CLI

带类型参数的顶层 `main` 会派生出整个命令行界面：必需的参数按位置传入，有默认值的参数变成 `--name` 标志（默认值为 `Boolean` 的变成开关），出错时会自动生成用法说明：

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void {
  var msg = "hello " + name + " x" + count
  if loud { msg = msg.toUpperCase() }
  println(msg)
}
```

```console
$ onion greet.on world --count 5 --loud
HELLO WORLD X5
$ onion greet.on world --count=5 --loud     # --name=value form works too
HELLO WORLD X5
$ onion greet.on --help                      # prints usage and exits 0
usage: greet.on <name> [--count VALUE] [--loud] [--help]
$ onion greet.on
error: missing argument: name
usage: greet.on <name> [--count VALUE] [--loud] [--help]
```

标志可以写成 `--name value` 或 `--name=value`；`--help`（或 `-h`）打印生成的用法说明并退出。camelCase 的参数也可以写成 kebab-case 的标志：`def main(makeSample: Boolean = false)` 接受 `--make-sample`（用法说明中显示的形式）和 `--makeSample`。

`List` 可以接收多个值。没有默认值时，它收集剩下的参数；有默认值时，它是可以重复的选项：

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void {
  println("#{files.size} files, tags #{tags}, depth #{depth}")
}
```

```console
$ onion index.on a.md b.md --tags x --tags y
2 files, tags [x, y], depth 3
```

`main` 返回的 `Int` 就是退出码，所以 shell 或 CI 任务能够判断是否失败：

```onion
def main(path: String): Int {
  if !Files::exists(path) {
    System::err.println("no such file: " + path)
    return 1
  }
  println(Files::readLines(path).size)
  return 0
}
```

<!-- en: eccfe8ed0f -->
## 综合示例

```onion
#!/usr/bin/env onion
record Hit(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

def main(log: String, minStatus: Int = 500): void {
  Hit::parseAll(file(log).text())
    .filter { h -> h.status() >= minStatus }
    .groupBy { h -> h.path() }
    .mapValues { xs -> xs.size }
    |> println
}
```
