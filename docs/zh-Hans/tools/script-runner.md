<!-- en: cb639ffce9 -->
# 脚本运行器（onion）

`onion` 命令直接在内存中编译并执行 Onion 源文件，不生成 `.class` 文件。

<!-- en: 8129b272ec -->
## 用法

```bash
onion [options] source_file [program arguments]
```

<!-- en: d3ad6f781e -->
## 选项

<!-- en: 6825b00600 -->
### `-classpath <classpath>`

设置编译和执行时的 classpath。

```bash
onion -classpath lib/mylib.jar MyScript.on
```

<!-- en: e6054f2b3f -->
### `-encoding <encoding>`

指定源文件的字符编码。默认是 UTF-8。

```bash
onion -encoding UTF-8 MyScript.on
```

<!-- en: 44d2ab6d1c -->
### `-maxErrorReport <count>`

限制报告的编译错误数量。

```bash
onion -maxErrorReport 10 MyScript.on
```

<!-- en: af606d3650 -->
### `-super <super class>`

指定顶层脚本所合成的类要继承的类。只有源文件没有显式的类声明时才有意义。

```bash
onion -super java.lang.Object MyScript.on
```

<!-- en: a4fef9621a -->
### `--verbose`

在脚本运行之前显示每个编译阶段（解析、改写、类型检查、代码生成）的耗时。

```bash
onion --verbose MyScript.on
```

<!-- en: 54431641ab -->
### `--dump-ast`

在运行脚本之前把解析得到的 AST 打印到 stderr。

```bash
onion --dump-ast MyScript.on
```

<!-- en: a28a04f91c -->
### `--dump-typed-ast`

在运行脚本之前把带类型的 AST 摘要（类、字段、方法）打印到 stderr。

```bash
onion --dump-typed-ast MyScript.on
```

<!-- en: 91664f11f1 -->
### `--profile-compile`

在执行脚本之前输出编译概况。

```bash
onion --profile-compile MyScript.on
```

<!-- en: fba10e21f5 -->
### `--profile-format <text|json>`

选择文本或 JSON 格式的概况输出。

```bash
onion --profile-compile --profile-format json MyScript.on
```

<!-- en: 059a245730 -->
### `--profile-output <target>`

把编译概况写到 `stderr`、`stdout` 或文件路径。

```bash
onion --profile-compile --profile-format json \
      --profile-output target/script-profile.json \
      MyScript.on
```

<!-- en: 64fc08097a -->
### `--warn <off|on|error>`

控制警告的报告。`error` 把警告当作编译错误。

```bash
onion --warn error MyScript.on
```

<!-- en: 5c09e574d1 -->
### `--Wno <codes>`

按代码或名称屏蔽特定类别的警告。

```bash
onion --Wno W0001,unused-parameter MyScript.on
```

<!-- en: 54583c1024 -->
### `--contract-seed <n>` / `--contract-samples <n>`

控制带参数的谓词（写有 `ensures result` 的 `static def`）如何采样。样本失败时会报告产生它的设置，因此可以原样重现；增加样本数会扩大搜索范围。

```bash
onion --contract-samples 500 MyScript.on
```

<!-- en: 6b57343456 -->
### `--contracts <off|check|runtime>`

接受契约子句（方法上的 `requires` 和 `ensures`，类中的 `invariant` 和 `history`）并进行静态检查。这是预览功能（RFC #2557）。默认是 `check`。使用 `--contracts off` 时，契约子句是指出该标志的错误，因此契约绝不会被悄悄忽略。

`check` 检查子句的类型并运行静态检查。**程序运行时不强制执行任何内容。** `runtime` 除此之外还为每个 `requires` 子句保留守卫：子句为假时，方法在执行方法体之前抛出 `onion.ContractViolation`（一种 `AssertionError`），消息中包含该子句和方法。`ensures`、`invariant` 和 `history` 的守卫尚未实现。`verify`（证明）是保留名称：在它真正能检查之前，命令行会拒绝它。

```bash
onion --contracts check MyScript.on
```

<!-- en: 11520ca541 -->
### `--effects`

把推断出的每个已编译方法的效果集合（`read write net exec env clock rand console unknown`；为空表示纯）打印到 stderr。

```bash
onion --effects MyScript.on
```

<!-- en: 97bd1080ae -->
### `--stacktrace`

对未捕获的运行时错误，打印原始 JVM 跟踪，而不是整理后的诊断报告。

```bash
onion --stacktrace MyScript.on
```

<!-- en: b66d7dacbc -->
### `--watch`

运行脚本，之后每当文件改变就自动重新运行。编译错误和运行时异常会打印出来，但不会停止监视；按 Ctrl-C 停止。

```bash
onion --watch MyScript.on
```

<!-- en: f8f8c53976 -->
## 依赖（`//> using dep`）

脚本用 scala-cli 的语法在自己的开头声明所需的 Maven 库，而不必通过 `-classpath` 传入：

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

不在 Maven Central 上的库还需要指明仓库：

```onion
//> using repository "https://nexus.example.com/repository/maven-public"   // optional
//> using dep "com.example.internal:ledger:2.3.0"
```

- `using dep` 接受一个或多个 `"group:artifact:version"` 坐标，`using repository` 接受一个或多个绝对的 `http`、`https` 或 `file` URL。值可以加引号也可以不加，行末允许 `// comment`。也接受复数写法 `deps` 和 `repositories`。
- 仓库按书写顺序，在 Maven Central **之前**查找，与项目的 `[[repositories]]` 完全一样。使用的也是项目所用的 Apache Ivy 解析器。
- 解析到的 jar（包括传递依赖）在编译和运行时都在 classpath 上，使用 `--effects`、tool 的 `--plan`/`--help`、`--watch` 和 `ONION_DAEMON=1` 时也一样（守护进程使用同样的 jar 编译）。
- 指令只从**开头的注释块**读取：可选的 `#!` 行，然后是任何代码之前的空行和注释。那里的 `//>` 行必须是格式正确的指令；代码之后的 `//> using` 行是错误，而不是被忽略的注释。格式有误的指令会报告脚本、行和列，并在编译之前停止运行。
- 版本必须精确：范围（`[1.0,2.0)`）、`latest.*`、`LATEST`、`RELEASE` 或 `1.+` 会被拒绝，同一模块的两个版本也会被拒绝。这与 `onion.toml` 的 `[dependencies]` 所用的规则和代码相同，所以项目接受的坐标脚本也接受。不支持 Scala 的 `group::artifact` 形式；请写出完整的 artifact 名称。
- 下载进度打印到 stderr。
- `onionc` 用同样的解析器和缓存，从所编译的文件中读取同样的指令（见[编译器](compiler.md)），`onionc --print-classpath` 会打印它们解析到的 classpath。
- 语言服务器也会读取它们：独立脚本会对照其指令解析到的 jar 进行检查（见[语言服务器](language-server.md)）。

**脚本没有锁文件。** 指令固定了每个直接依赖，但传递依赖的版本取决于当时的解析结果，所以两台机器运行同一脚本时可能使用不同的传递 jar。如果这一点很重要，请改为[项目](project-cli.md)：在 `onion.toml` 中写 `[dependencies]`，并提交 `onion.lock`。

为避免重复解析依赖，Onion 会为每组指令（排序后的依赖与按顺序排列的仓库的哈希）在 Onion 缓存目录的 `script-deps/` 中缓存 classpath，只要其中列出的 jar 都还存在就重复使用。缓存目录在设置了 `$ONION_CACHE_DIR`（或 `-Donion.cache.dir`）时就是它，否则在 Windows 上是 `%LOCALAPPDATA%\onion\cache`，在 macOS 上是 `~/Library/Caches/onion`，在其他系统上是 `$XDG_CACHE_HOME/onion`（`~/.cache/onion`）。随时可以安全地删除它；下次运行会重新解析。

<!-- en: 634634929b -->
## 程序参数

源文件之后的参数会传给你的程序：

```bash
onion MyScript.on arg1 arg2 arg3
```

在代码中访问它们：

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
## 入口点

脚本运行器会自动确定入口点：

<!-- en: 0fee08590f -->
### 1. 显式的 main 方法

如果类中有 `main` 方法，它就是入口点：

```onion
class MyProgram {
  public:
    static def main(args: String[]): void {
      println("Hello from main method")
    }
}
```

<!-- en: b2b4fb5fbc -->
### 2. 第一个带 main 的类

如果多个类都有 `main` 方法，使用第一个：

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
### 3. 顶层声明与表达式

如果没有显式的 `main` 方法，第一个顶层声明或表达式就是入口点：

```onion
println("Hello, World!")

val x: Int = 10
println("x = " + x)

// These block elements execute immediately
```

<!-- en: 0d19ab4631 -->
## 示例

<!-- en: 7625fa73c2 -->
### 简单脚本

**hello.on：**
```onion
println("Hello, World!")
```

运行：
```bash
$ onion hello.on
Hello, World!
```

<!-- en: a9d9a864ee -->
### 带参数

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

运行：
```bash
$ onion greet.on Alice
Hello, Alice!

$ onion greet.on
Hello, stranger!
```

<!-- en: 76b5802a43 -->
### 快速计算

**calc.on：**
```onion
val a: Int = 10
val b: Int = 20
println("Sum: " + (a + b))
println("Product: " + (a * b))
```

运行：
```bash
$ onion calc.on
Sum: 30
Product: 200
```

<!-- en: dbf454e581 -->
### 文件处理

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

运行：
```bash
$ onion count_lines.on data.txt
Lines: 42
```

<!-- en: 1a2005bf4e -->
## 内存中编译

`onion` 命令：

1. 把源文件编译为字节码
2. 把类加载到内存
3. 执行入口点
4. 不生成 `.class` 文件

适合：
- 小脚本
- 测试代码片段
- 自动化任务
- 一次性程序

<!-- en: 18d4e59b02 -->
### 第二次运行不再编译

`onion` 把脚本编译好的类保存在 [Onion 缓存目录](#dependencies-using-dep)的 `scripts/` 中。没有改动的脚本会直接从这些类启动，大约只需一半时间。

- 脚本的文本、选项、Onion、JDK，或它使用的 jar 或类文件改变时，会重新编译。
- 无论是否编译，每次运行都会打印警告。
- 契约（例如写有 `ensures result` 的 `static def`）在编译脚本时检查，所以重复使用已有类的那次运行不会检查。
- 使用 `--verbose` 以及会打印编译信息的选项时，总是会编译。
- `ONION_SCRIPT_CACHE=off` 关闭此功能。随时可以安全地删除该目录。

<!-- en: 607dcb0e59 -->
## 多个源文件

`onion` 运行一个文件；它后面的内容会传给程序。请先编译其他文件，再把它们的类放到 classpath 上：

```bash
onionc -d classes Utils.on Helper.on
onion -classpath classes Main.on
```

如果文件较多，请创建[项目](project-cli.md)：`onion run` 会把它们一起编译。

<!-- en: 660ef21289 -->
## 错误处理

<!-- en: 1e391359c0 -->
### 编译错误

```text
$ onion bad_syntax.on
bad_syntax.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "a"
    |              ~~~
1 error to fix.
```

<!-- en: fde959d9ec -->
### 运行时错误

```text
$ onion runtime_error.on
runtime_error.on:1: error: division by zero
  1 | def f(n: Int): Int = 10 / n
  (run with --stacktrace for the full JVM trace)
```

[`onion debug`](../guide/debugging.md) 运行脚本，并显示出错位置的变量。

<!-- en: 7ef9265f9f -->
## 使用断点调试

编辑器可以替你完成：见[调试](language-server.md#debugging)。本节使用 `jdb`。

任何 JVM 调试器都能让脚本停下、单步执行并显示变量。启动脚本，让它在端口 5005 等待调试器：

```bash
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005" \
  onion script.on
```

然后从另一个终端连接。`jdb` 随 JDK 提供：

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

- 类名是文件名加上 `Main`：`script.on` 变成 `scriptMain`。
- lambda 的代码在单独的类中，例如 `scriptMain$Closure1`。
- 调试时不要设置 `ONION_DAEMON`。

<!-- en: 8887b6ee99 -->
## 与 onionc 的比较

| 功能 | onion | onionc |
|---------|-------|--------|
| 生成 .class 文件 | 否 | 是 |
| 执行 | 立即执行 | 需要 `java` 命令 |
| 用途 | 脚本、测试 | 生产环境、库 |
| 速度 | 小程序很快 | 第一次运行之后相同 |
| 分发 | 需要源代码 | 可以分发 .class/.jar |

<!-- en: f36216fd38 -->
## 编写脚本的最佳实践

<!-- en: 10122aff01 -->
### Shebang 行（类 Unix 系统）

让脚本可以直接执行：

**hello.on：**
```onion
#!/usr/bin/env onion
println("Hello from script!")
```

设为可执行：
```bash
chmod +x hello.on
./hello.on
```

<!-- en: 10c1c14871 -->
### 错误信息

提供有帮助的错误信息：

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
### 退出代码

返回合适的退出代码：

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

- [编译器（onionc）](compiler.md) - 编译为类文件
- [REPL](repl.md) - 交互式编程
- [示例](../examples/basic.md) - 示例脚本
