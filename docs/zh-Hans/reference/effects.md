<!-- en: 58942a6267 -->
# 效果

效果是指一次调用能对程序之外的世界做的事，例如读取文件或使用网络。编译器会算出每个方法的效果，`--effects` 会把它们打印出来：

```bash
$ onionc --effects Report.on
Report#main(java.lang.String[]): console,read
Report#readCfg(java.lang.String): read
Report#<init>(): pure
```

`onionc --effects` 编译并打印。`onion --effects` 先打印，然后运行脚本。

本页列出各种效果，说明它们的信息来自哪里，以及分析保证什么、不保证什么。`tool` 用效果来声明自己可以做什么，参见 [tool 指南](../guide/tools.md)。

<!-- en: a3866f3c85 -->
## 词汇

每个方法都有一个效果集合。空集合打印为 `pure`。

| 效果 | 调用能做什么 |
|---|---|
| `read` | 读取文件系统 |
| `write` | 写入文件系统。`Files::copy` 同时具有 `read` 和 `write` |
| `net` | 使用网络，不分方向 |
| `exec` | 启动、替换或结束进程：`Proc::run`，也包括 `System::exit` |
| `env` | 读取进程环境：环境变量、系统属性、工作目录、JVM 统计信息 |
| `clock` | 读取时钟或等待时间：`DateTime::now`、`Timing::sleep` |
| `rand` | 从随机源取值 |
| `console` | 使用标准输入、标准输出或标准错误 |
| `unknown` | 任何事都有可能：编译器没有关于这次调用的信息 |

没有人分类过的 Java 方法是 `unknown`，而不是 `pure`。进行这种调用的 `tool` 必须明确允许 `unknown`。

还有一种内部效果 `mutate`，表示调用会写入在它结束后仍然存在的内存：字段、数组元素、集合、`StringBuilder`。它说的是程序自身的状态，所以 `tool` 从不声明它（`requires { mutate }` 是 E0079）。[契约](specification.md)表达式不能带有它。

```
$ onionc --effects Counter.on
Counter#set(int): mutate
Counter#get(): pure
Counter#<init>(int): pure
```

构造函数填写自己的 `this` 不算改动，因为还没有别处持有这个对象。所以 `new Counter(1)` 是 `pure`。

<!-- en: 69fa931ead -->
## 信息来自哪里

编译器自带一张表 `onion/effect-table.txt`。每一行对一个方法分类，或者用 `*` 对整个类分类。针对单个方法的行优先于针对类的行：

```
onion.DateTime#*=pure
onion.DateTime#now=clock
onion.Files#copy=read,write
onion.Cli#parse=console,exec
```

这张表涵盖：

- **整个标准库。** 有效果的类是 `Files`、`FileWatcher`、`FileResource`、`Proc`、`Http`、`HttpResource`、`Config`、`IO`、`Terminal`、`Cli`、`DateTime`、`Timing`、`Rand`、`OnionMath`、`Archive`、`Db`、`Migration`、`Migrations`、`Schema`、`Seeds`、`Net`、`Server`、`WebApi`、`Sessions`、`RateLimit`、`Hash`、`Crypt`、`Retry`、`Cache`、`Future`、`Concurrent`、`Log` 和 `ToolCli`。在内置扩展方法中，`Map` 的 `getOrPut`（`onion.prelude.Extension$Map_K_V`）是 `mutate`。
- **常用的 JDK 值类型和集合**，以及 `java.time`，它的 `now` 方法是 `clock`。
- **JDK 的文件访问**：`java.io` 中的文件流和 `File`，以及 `java.nio.file.Files`。`BufferedReader` 之类的包装类仍是 `unknown`，因为它们可能包装套接字或 `System.in`。
- **众所周知有效果的 JDK 调用**：`System::getenv`、`System::exit`、`Runtime::exec`、`Thread::sleep`，以及 `System::out` 的类型 `PrintStream`。

对于持有可变状态的类，例如 `List`、`Map`、`Set`、`StringBuilder`、`Iterator`、`Matcher` 和 `StringJoiner`，默认是 `mutate`。只有已知不改动对象的方法才列为 `pure`，构造函数也是。因此，以后的 JDK 新增的方法绝不会被误当作 `pure`。

这张表区分的是类型，不是对象。`PrintStream` 即使写入文件也算 `console`。需要区分时，请使用 `Files` 和 `IO`。

<!-- en: da175cbc5d -->
## 库可以对自己的调用分类

库的 jar 可以自带一张格式相同的表，位置是：

```text
META-INF/onion/effect-table.txt
```

编译器会从编译 classpath 上的每个 jar 读取它：`-classpath`、脚本的 `//> using dep` 行，以及项目的 `[dependencies]`。这样，调用该库的 `tool` 就能声明真实的效果，例如 `requires { net, env }`，而不是 `unknown`。

效果可以写明固定的操作数，形式为 `effect:operand`：

```text
# Class#method=effect[:operand][,effect[:operand]...]   or   Class#method=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#claude=pure
```

- 操作数是从第一个 `:` 到下一个 `,` 之间的全部内容，不含两端的空格。
- 它不能为空，`pure` 和 `unknown` 不接受操作数。
- 对该方法的每次调用，`--plan` 都会显示它，`--contract` 会把它列在 `staticOperands` 中。它是对从调用本身读出的操作数的补充（参见[源代码中写明的操作数](../guide/tools.md#operands-the-source-spells-out)）。

编译器对库的表有以下规则：

- **只能是自己的类。** 只有当类的文件在同一个 jar 中时，该行才有效。其他行会被忽略，每个 jar 给出一次警告 **W0018**。
- **对于 `onion.*` 和 `java.*`，内置表优先。** 内置表没有涵盖的 `onion.*` 类，例如 `onion.llm.Llm`，库仍然可以分类。
- **classpath 上的第一个 jar 拥有该类。** 两个 jar 对同一个类分类时，只有第一个的行有效。
- **格式错误的表会整个被忽略。** 警告 **W0017** 会指出 jar 和行。对该 jar 的调用重新变为 `unknown`，所以使用它的 `tool` 会以 E0077 失败。

只有当程序声明了 `tool`，或使用 `--effects` 时，编译器才会读取这些表。它不查看 classpath 上的目录。`--Wno W0017,W0018` 可以关闭这两个警告。

<!-- en: 3b1b297eb1 -->
## 方法的效果集合如何算出

编译器查看方法体中的每次调用，并合并它们的效果：

- 对库的调用，效果取自这张表。
- 对你自己程序中方法或构造函数的调用，取那个方法算出的效果，不论经过多少层调用，递归也包括在内。
- 两者都无法说明的调用是 `unknown`。

有两种情况可能出乎意料：

- **lambda** 算在创建它的方法上，而不是调用它的方法上。
- **默认参数**算在每个省略该参数的调用者上。对于 `def f(n: Long = System::currentTimeMillis())`，`f` 是 `pure`，而 `f()` 的调用者带有 `clock`。

结果说明的是方法*能*做什么，而不是某次运行中会做什么。从不执行的分支也计算在内。要回答的问题是“我运行它时，允许了什么？”，所以多出一个效果没有害处，漏掉一个则不然。

<!-- en: 5e3e6e11ef -->
## 不保证的事

- **它不是沙箱。** 没有什么会阻止程序运行。效果的用途是让你或 `tool` 判断是否应该运行。
- **不会追踪反射、类加载器和本地代码。** 到达它们的调用是 `unknown`。
- **这张表描述的是随附的标准库。** 如果你提供了自己的名为 `onion.Files` 的类，表仍按原来的内容作答。
- **操作数并不完整。** `--plan` 还会显示能从源代码中读出的操作数：字面量 URL 的主机、`Proc` 命令、传给 `System::getenv` 的名称、字面量路径。不是字面量的操作数打印为 `(operand not statically known)`，绝不猜测。
