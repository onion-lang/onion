<!-- en: 46413d8519 -->
# tool 与能力

`tool` 是带有边界的函数：它事先说明自己可以对程序之外的世界做什么，编译器则确保它遵守。

```onion
tool ingest(src: String, dst: String): Int
  requires { read(src), write(dst) }
{
  val data = Files::readText(src)
  Files::writeText(dst, data)
  return 0
}
```

`requires` 子句列出*能力*，也就是函数体可以产生的效果；每一项都可以绑定到它所经由的参数。如果函数体，或者它直接、间接调用的任何代码，产生了子句中没有声明的效果，程序就无法编译。

<!-- en: 4fc16c5691 -->
## 约定：处处推断，只在边界声明

普通函数从不需要效果标注。编译器查看函数体，并沿着调用关系汇总，推断出每个函数能做什么（[效果参考](../reference/effects.md)介绍了词汇和分析方法）。你只在一个地方声明效果，即 `tool` 的边界，然后编译器把声明与推断结果进行比较：

```onion
def helper(msg: String): void {
  IO::println(msg)          // inferred: console — no annotation needed
}

tool speak(msg: String): Int
  requires { console }      // declared once, at the boundary
{
  helper(msg)               // covered: helper's inferred console is inside the clause
  return 0
}
```

没有效果多态，普通签名中没有效果变量，也没有处理器。这种克制是有意的：目标是在程序的边缘给出一个可以检查的承诺，而不是一套遍及整个语言的效果系统。

<!-- en: 26be005acf -->
## 违反时的样子

只声明了 `read` 却进行写入的 tool 无法编译，诊断信息会指出效果、被调用者以及引入它的那个调用：

```
ingest.on:5:10: [E0077] tool `sneaky` performs `write` here (calling
onion.Files::writeText) but does not declare it. Add `write` to its
`requires { ... }` clause.
  5 |   Files::writeText(dst, data)
    |          ~~~~~~~~~~~~~~~~~~~~
```

检查在另一个方向上同样诚实。函数体不可能用到的能力是错误，而不是装饰：声明了 `net` 却从不访问网络的 tool 属于过度声明，会得到 `E0078`。不在词汇表中的能力，或者指定了 tool 没有的参数的能力，则是 `E0079`。

<!-- en: 661ba159e6 -->
## `unknown` 必须承认，不能当作不存在

效果表无法担保的 Java 方法，其效果是*未知的*；没有哪张表能涵盖 JDK 以及类路径上的每一个 jar。把未知当作禁止，就无法与 Java 互操作；把它当作无害，保证就成了谎言。所以 `unknown` 像其他效果一样传播，并且必须在边界上明确承认：

```onion
import { java.util.Random; }

tool roll(): Int
  requires { unknown }      // says out loud: this body calls code I cannot vouch for
{
  return new Random().nextInt()
}
```

没有这个子句，调用处会得到指明 `unknown` 的 `E0077`。有了它，tool 的契约就是真实的：“它会做一些分析无法界定的事情。”

<!-- en: e5539d9ba4 -->
## tool 在运行时的开销：没有

效果在类型检查时进行检查，并在那里被擦除。`tool` 编译出的字节码与等价的函数完全相同；编译器的测试套件会反汇编两者，逐条指令比较，以确保这一点。边界是编译时的承诺，不是运行时的沙箱：调用 tool 没有额外开销，它在运行时也不会阻止任何事情。它保证的内容更窄，也更有用：*能够编译的 tool，不可能悄悄做出超出其声明的事*。

<!-- en: 3b0f24eeab -->
## 值得了解的两个细节

闭包的效果算在*创建*它的函数上，而不是最终调用它的函数上。如果 tool 创建了一个会打印的 lambda，那么即使这个 lambda 只在别处被调用，该 tool 也需要 `console`，因为创建处才是检查器总能看到的地方。

另外，`tool` 和 `requires` 是软关键字：只有 `tool name(` 才开始一个声明，只有 `requires {` 才开始子句，所以在现有代码中它们仍然可以用作普通标识符。

<!-- en: 724fefb8fb -->
## 从声明到命令行

如果脚本在顶层声明了 tool，并且既没有自己的 `main` 也没有顶层语句，它*就是*一个命令行程序。编译器从声明中派生出一切。这里的 `ingest` 还接受 `count: Int = 3` 和 `loud: Boolean = false`，并声明了 `console`：

```bash
$ onion ingest.on --contract
[{"tool":"ingest",
  "params":[{"name":"src","type":"String","role":"positional"},
            {"name":"dst","type":"String","role":"positional"},
            {"name":"count","type":"Int","role":"flag","default":"3"},
            {"name":"loud","type":"Boolean","role":"switch","default":"false"}],
  "returns":"Int",
  "capabilities":["read(src)","write(dst)","console"]}]

$ onion ingest.on --help
usage: ingest.on <src> <dst> [--count <Int>] [--loud]
  <src>                   String
  <dst>                   String
  --count <int>           Int (default: 3)
  --loud                  Boolean (default: false)
  requires: read(src), write(dst), console
  --plan                  show what a run would do, without doing it
  --contract              print the machine-readable contract
  --help, -h              show this help
```

契约是唯一的来源。`--contract` 将它原样打印，供智能体读取；`--help`、标志解析、类型转换和错误消息都在运行时由它派生，而对 tool 的带类型调用则在编译时由同一个声明派生。必需的参数按位置传入；有默认值的参数变成 `--name` 标志（`--count 5` 或 `--count=5`）；默认值为 `Boolean` 的变成开关。camelCase 的参数既可以用 kebab-case 标志，也可以用自己的名称：`maxRows` 就是 `--max-rows` 或 `--maxRows`，`--help` 显示 kebab-case 的形式；两个参数如果会共用一个标志（`parseURL` 和 `parseUrl`），则是编译错误（`E0093`）。命令行上没有给出的默认值，会作为原来的表达式在语言中求值，绝不会经由字符串转换一遍。

`--help` 和标志处理背后的解析与类型转换，是调用 `onion.Cli` 的生成代码。这是一个较底层的运行时模块，也可以直接使用，请参阅标准库参考中的 [`Cli` 模块](../reference/stdlib.md#cli-module)。

不是字面量的默认值（例如 `= retries() + 1`）没有契约可以引用的值，所以它的条目带有 `"defaultComputed":true`，而不是 `"default"` 键。`--help` 把它描述为 `(default: computed at call time)`；如果 `--plan` 中有未给出的操作数绑定到这样的参数，会报告为计算得出的默认值，而不是编造或省略一个值。`--plan` 在其他地方遵守的也是同样的诚实规则。

单独的 `--` 表示选项结束：它后面的一切都是值，无论怎么写，所以可以把以 `--` 开头的参数传给 tool。三个模式标志（`--help`、`--contract`、`--plan`）互斥，同时给出两个是错误，而不是悄悄选择其一。tool 的名称必须互不相同（`E0082`），因为名称是命令行上唯一的选择依据。

失败以退出码表示，而不是 `System.exit`：缺少位置参数、值无法按声明的类型解析，或者选项未知，都会打印一条指明参数和期望类型的消息，然后从 `main` 返回 `1`。如果脚本声明了多个 tool，第一个参数按名称选择其一，如同子命令，契约中每个 tool 各有一个条目。

tool 的返回类型决定它打印什么，以及它的退出码：

| 返回类型 | 退出码 | 输出 |
|-------------|-----------|--------|
| `Int` | 返回的值（操作系统只保留低 8 位，所以 `256` 以 `0` 退出） | 无 |
| `void` | `0` | 无 |
| 其他类型（`String`、`Long`、`Boolean`、记录等） | `0` | 该值，在标准输出上占一行 |

所以 `Int` 是状态，而不是答案：计数的 tool 如果写 `return lines.size`，什么也不会打印，并以非零状态退出，shell 或 CI 步骤会把它看作失败。请自己打印答案，然后返回 `0`：

```onion
tool count(path: String): Int requires { read(path), console } {
  println(Files::readLines(path).size)
  return 0
}
```

每个 `tool` 的每个参数都必须是能从命令行转换的类型：`String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、`Short`、`Byte`、枚举，或由它们组成的 `List`，因为没有通用的办法从命令行字符串解析任意类型。参数为其他类型（例如记录）的 `tool` 无法编译，消息会指出是哪个 tool 和哪个参数，而不会悄悄编译成一个从不调用它的脚本。

枚举参数接受其某个常量的名称，大小写均可：

```onion
enum Order { SIZE, NAME, AGE }

tool list(dir: String, order: Order = Order::SIZE) requires { console } {
  println(dir + " by " + order)
}
```

```bash
$ onion list.on src --order name
src by NAME
$ onion list.on src --order color
option `--order`: `color` is not a valid Order (SIZE, NAME, AGE).
```

枚举必须在 tool 自己的模块中声明（可以在其中任何文件里），并且它的常量不能是 `case`。`--help` 会列出这些常量，契约中则以 `"choices"` 给出。

`List` 可以接收多个值。没有默认值时，它接收剩下的所有参数；有默认值时，它是可以重复的选项：

```onion
tool lines(paths: List[String], skip: List[String] = []) requires { read(paths), console } {
  foreach p in paths {
    if p !in skip { println("#{p}: #{Files::readLines(p).size}") }
  }
}
```

```bash
$ onion lines.on a.txt b.txt c.txt --skip b.txt --skip c.txt
a.txt: 12
```

没有默认值的列表必须是最后一个必需参数。它在契约中的条目除类型外还有 `"element":"String","repeated":true`。

`--help` 中的能力一行和契约中的 `capabilities` 字段不是文档，而是上文所述、经过检查的声明。契约说 tool 可以做什么，就是编译器已证明它不会超出的范围。

<!-- en: b7656a8a2d -->
## `--plan`：不实际执行，说明一次运行会做什么

这就是经过检查的能力带来的回报。因为编译器知道函数体能做什么，CLI 就能报告*某一次具体调用*会做什么，也就是把实际参数值代入声明的效果集合，然后什么也不执行就退出：

```bash
$ onion ingest.on access.log /backup/access.log --plan
plan: `ingest` would
  read    derived from src = access.log
  write   derived from dst = /backup/access.log
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

能力把效果绑定到*参数*，所以 `write derived from dst = …` 说的是写入经由 `dst`，而不是运行时恰好只触及那个路径，因为函数体可以由它拼出 `dst + ".1"`。参数的解析与真正运行时完全相同：错误的值会让计划失败，就像会让运行失败一样；使用默认值的操作数则显示契约中的默认值。诚实规则在两个方向上都很严格。环境性的效果（`console`、`clock`、`env`、`rand`）只写名称。分析无法与参数关联的操作数会报告为 `(operand not statically known)`，绝不猜测。如果函数体带有 `unknown`，也会明确说出来：

```
  unknown  — calls code the analysis cannot characterize; this plan is a lower bound
```

如果计划悄悄略去它无法描述的内容，那还不如没有计划。这正是演练*值得信赖*而非摆设的原因：从签名派生 CLI 很常见，而从经过检查的效果集合派生计划，则需要知道函数体做了什么。

<!-- en: 31469c8a36 -->
### 源代码中写明的操作数

没有绑定参数的能力（`net`、`exec`、`env`、`read`、`write`），其操作数往往就以字面量的形式写在源代码中：API 主机、tool 调用的外部命令、读取的环境变量。`--plan` 会打印它们：

```bash
$ onion digest.on out/digest.md gh --plan
plan: `digest` would
  write   derived from out = out/digest.md
  exec    gh … list --repo onion-lang/onion --state all --search … --json number,…
  net     $SLACK_WEBHOOK_URL
  net     api.github.com
  env     SLACK_WEBHOOK_URL
  env     GITHUB_TOKEN
  clock
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

编译器从 tool 可能到达的每个调用中读取操作数（包括函数体、它创建的闭包，以及它直接或间接调用的程序自身的方法）：

| 效果 | 显示的操作数 | 读取自 |
|--------|---------------|-----------|
| `net` | 主机（和端口） | `Http::get`/`post`/`put`/`delete`/`postJson`/`getResponse`/`postResponse`/`getBytes`/`download`/`request` 的 URL（经由构建器的各步骤直到 `send()`）、`http"…"` 资源、`Net::connect` |
| `exec` | 命令，非字面量的参数显示为 `…` | `Proc::capture`/`run`/`exec` 的命令单词，或 `captureIn`/`runIn`/`execIn` 中目录之后的部分 |
| `env` | 变量名 | `System::getenv("NAME")`, `Config::getEnv("NAME", …)` |
| `read`/`write` | 路径 | `Files` 各操作以及 `download` 的路径参数、`file"…"` 资源 |

以下情况的操作数视为已知：字符串字面量；以字面量*开头*的拼接或插值（`"https://api.github.com/search?q=" + q`，这样的前缀只用来读取 URL 的主机，而且字面量必须延伸到主机之后）；由上述任一种赋值一次的局部 `val`；或 `System::getenv("NAME")`，它显示为 `$NAME`（保存在环境变量中的 webhook URL 会打印为 `net $SLACK_WEBHOOK_URL`）。URL 中的用户信息（`user:password@`）绝不打印。每个操作数单独占一行，并重复效果的名称，顺序就是找到调用的顺序：先是 tool 自己的函数体，然后是它调用的方法。

`exec` 行显示整个命令：字面量参数原样显示，不是确切字面量的参数（参数、循环变量、`"updated:>=" + since`）显示为 `…`，连续多个合并为一个。所以 `Proc::capture("gh", kind, "list", "--repo", "onion-lang/onion")` 在计划中是 `exec    gh … list --repo onion-lang/onion`，上面 `digest.on` 的那一行就是这样来的。超过 72 个字符的命令会被截断，以 `…` 结尾；含有空白或引号的参数用单引号括起来显示。从两处调用的同一命令只列出一次。

这个列表是**下限**。其他任何情况（参数、`var`、运行时计算的值、传给辅助函数参数的字面量，因为不会跟踪参数进入被调用者）都不会猜测。如果某个效果的某处调用有分析无法读取的操作数，已知的操作数后面就会为同一效果加上一行 `(operand not statically known)`，所以不完整的列表绝不会看起来像完整的。对于绑定参数的能力（`write(out)`），`derived from` 那一行不变；函数体中其他地方同一效果的字面量操作数列在它下面。

同样的事实也会出现在 `--contract` 中，每个 tool 多一个键，仅在有已知内容时出现；现有的每个键的值和位置都不变：

```json
"staticOperands":{"net":{"known":["$SLACK_WEBHOOK_URL","api.github.com"],"unresolved":false}}
```

如果该效果至少有一处调用的操作数是分析无法确定的，`unresolved` 就是 `true`。`exec` 条目还带有 `commands`，即每处调用的完整参数列表，其中不是字面量的参数为 `null`；`known` 仍然是命令名的列表：

```json
"exec":{"known":["gh"],"unresolved":false,"commands":[["gh",null,"list","--repo","onion-lang/onion","--state","all","--search",null,"--json","number,title,author,url","--limit","100"]]}
```

<!-- en: 4687f1d1f8 -->
### 库可以为自己的调用分类

对库 jar 的调用是 `unknown`，除非另有说明，而库自己就可以作出说明。编译类路径上的 jar（通过 `-classpath`、`//> using dep` 指令或项目的 `[dependencies]`）可以在 `META-INF/onion/effect-table.txt` 附带一张效果表，格式与内置的表相同，每个效果还可以带一个固定的操作数：

```text
onion.llm.Llm#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#text=pure
```

类路径上有了这个 jar，调用 `Llm::ask(...)` 的 tool 就声明 `requires { net, env, console }`，不需要 `unknown`，而且计划中会指出主机和变量，尽管两者都没有出现在脚本里：

```bash
$ onion ask.on "What is Onion?" --plan
plan: `ask` would
  net     api.anthropic.com
  env     ANTHROPIC_API_KEY
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

固定的操作数也会加入 `--contract` 的 `staticOperands`，与从字面量读取的操作数并列。库只能为类文件位于自己 jar 中的类分类（其他行会被忽略，并给出警告 W0018）；对于 `onion.*` 和 `java.*` 的类，内置条目始终优先；如果两个 jar 为同一个类分类，则使用类路径上靠前的那个；无法解析的表会整个忽略，并给出指明 jar 和行号的警告 W0017。[效果参考](../reference/effects.md)中有完整的行语法和规则。
