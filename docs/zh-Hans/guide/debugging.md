<!-- en: 6e6b808c1d -->
# 调试

先看错误报告说了什么，然后打印，最后才用调试器让程序停下来。

<!-- en: cd37de43b2 -->
## 阅读报告

脚本会指出并显示失败的那一行。`onion run` 也一样，还会列出到达那里的调用：

```console
$ onion cart.on
cart.on:6: error: IllegalArgumentException: negative count: ink
  6 |     if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
  (run with --stacktrace for the full JVM trace)
```

| 你运行的命令 | 查看完整的调用栈 |
|---|---|
| `onion script.on` | `onion --stacktrace script.on` |
| `onion run` | `onion run --verbose` |
| `onion test` | 失败的行就在报告中；`--verbose` 还会显示测试打印的内容 |
| `java -jar app.jar` | 总是会打印 |

在调用栈中寻找你自己的文件：

```text
	at cartMain.total(cart.on:6)
	at mainMain.main(main.on:3)
```

`cart.on` 中的函数位于类 `cartMain` 中。lambda 的代码有自己的类，例如 `cartMain$Closure1`。

<!-- en: 55d5e50cdc -->
## 打印与日志

- **`println(x)`** 最快。记录、列表和映射会显示其内容。
- **`Log::debug("cache", ["size": n])`** 可以留在程序里。只有设置了 `ONION_LOG=debug` 时才会打印。

<!-- en: 1b3274d04f -->
## 询问类型

当编译器对类型的看法与你不同时，就问它。REPL 中的 `:type` 不会运行代码：

```text
$ onion repl
onion> val x = [1, 2]
onion> :type x.map { y -> y * 2.0 }
x.map { y -> y * 2.0 }: List[Double]
```

在接入了[语言服务器](../tools/language-server.md)的编辑器中，把鼠标指向名称就会显示类型。

<!-- en: 3df8af2856 -->
## 不单步执行也能查看变量

`onion debug` 把程序运行一次并写出报告。不需要有人守在调试器前，所以适合 AI 代理、日志和赶时间的场合。异常会附带每一层调用的变量：

```console
$ onion debug cart.on
[1] exception java.lang.IllegalArgumentException: negative count: ink  (not caught)
  at cart.on:6 in cartMain.total
    6 | if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    items: ArrayList = [Item(name=pen, price=120, count=2), Item(name=ink, price=80, count=-1)]
    sum: Int = 240
    i: Item = Item(name=ink, price=80, count=-1)
  at cart.on:11 in cartMain.start
    11 | println(total([new Item("pen", 120, 2), new Item("ink", 80, -1)]))
    args: String[] = []
exit code: 1
```

想知道一个值是怎么来的，就跟踪一个函数。每一行都会显示它改变了什么：

```console
$ onion debug --trace total cart.on
[1] trace of cartMain.total, called from cart.on:11
    items: ArrayList = [Item(name=pen, price=120, count=2), Item(name=ink, price=80, count=-1)]
    4 | var sum = 0    # sum = 0
    5 | foreach i in items {    # i = Item(name=pen, price=120, count=2)
    6 | if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    7 | sum += i.price() * i.count()    # sum: 0 -> 240
    5 | foreach i in items {    # i = Item(name=ink, price=80, count=-1)
```

| 你想要 | 选项 |
|---|---|
| 某一行或某个函数处的变量 | `--at 7`, `--at cart.on:7`, `--at total`, `--at Cart.total` |
| 只看感兴趣的那一次 | `--at "7 if sum > 100"` |
| 用几个表达式代替全部变量 | `--at 7 --show "i.name()" --show "sum / 2"` |
| 函数的每一行 | `--trace total` |
| 也包括程序捕获的异常 | `--caught` |
| 同一位置查看超过最初 5 次 | `--hits 50` |
| 不等 60 秒，更早得到结果 | `--timeout 5` |

- **适用范围：**脚本；用 `onion debug run -- <arguments>` 调试项目；用 `onion debug test <name>` 调试项目的测试。选项写在这些词之前。
- **不会结束的程序**会在到达时限时被停止。报告会说明每个线程停在哪里以及它的变量；发生死锁时，还会说明谁持有锁。
- **程序打印的内容**按顺序出现在各个停止点之间，前面带有 `out|` 或 `err|`。输出很长时，保留开头和结尾的几行。
- **显示一个值**会运行它的 `toString()`。`--show` 或 `if` 也可以调用程序的方法。
- **退出代码**在程序能够运行时为 `0`。程序自己的退出代码在最后一行。

<!-- en: 10c394a06e -->
## 在某一行停下

在装有 [Onion 扩展](../tools/language-server.md#vscode-integration)的 VS Code 中，点击行旁边的空白处，然后按 F5。程序会停在那里并显示变量。

其他支持 Debug Adapter Protocol 的编辑器（例如 Neovim 或 Emacs）也能做到。请用 `onion-lsp --debug-adapter` 进行[设置](../tools/language-server.md#debugging)。

<!-- en: e2ddc75f1f -->
### 使用 jdb

任何 JVM 调试器都能让 Onion 程序停下并显示变量。启动程序时让它等待调试器：

```bash
export ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005"
onion run                 # or: onion script.on
```

从另一个终端连接。`jdb` 随 JDK 提供：

```text
$ jdb -attach 127.0.0.1:5005
main[1] stop at cartMain:7
main[1] run
Breakpoint hit: "thread=main", cartMain.total(), line=7 bci=83
main[1] locals
Method arguments:
items = instance of java.util.ArrayList(id=1237)
Local variables:
sum = 0
i = instance of Item(id=1238)
main[1] print i
 i = "Item(name=pen, price=120, count=2)"
main[1] where
  [1] cartMain.total (cart.on:7)
  [2] mainMain.main (main.on:3)
```

| 命令 | 作用 |
|---|---|
| `stop at cartMain:7`, `stop in Item.name` | 按行或按方法设置断点 |
| `locals`, `print i` | 显示所有变量，或某一个值 |
| `next`, `step`, `cont` | 前进到下一行、进入调用，或继续运行 |
| `catch java.lang.IllegalArgumentException` | 在抛出该异常的地方停下 |

- 对于 jar，把同样的选项传给 Java：`java -agentlib:jdwp=... -jar app.jar`。
- 用完后请运行 `unset ONION_JAVA_OPTS`。否则每个 `onion` 命令都会等待调试器。
- **请保持地址为 `127.0.0.1`。**能访问这个端口的人，都能以你的身份运行代码。

<!-- en: 6fdef30d5e -->
## 程序卡住或很慢

JDK 的工具可以用于正在运行的 Onion 程序：

```bash
jps -l                                   # the process id
jcmd <pid> Thread.print                  # what every thread is doing now
jcmd <pid> GC.class_histogram            # which objects fill the memory
```

`Thread.print` 和调用栈一样，会列出你的函数和行号。隔几秒执行两次：两次都出现的那一行，就是程序在等待的地方。

想知道时间花在哪里，就用 Flight Recorder 录制，再用 [JDK Mission Control](https://jdk.java.net/jmc/) 打开文件：

```bash
ONION_JAVA_OPTS="-XX:StartFlightRecording=filename=run.jfr" onion report.on
jfr summary run.jfr
```

要测量某一部分的耗时，请使用 `Timing::measure("load") { load() }`。

<!-- en: 488a45c01d -->
## 只在生产环境出现

- 记录日志时带上字段，这样便于搜索：`Log::error("could not save", ["id": id], e)`。
- `server.accessLog()` 给每个请求一个 `id`。异常的那一行日志带有相同的 id。
- [生产环境运行](production.md)介绍了日志、指标和健康检查。

<!-- en: e5c4aa8ce5 -->
## 是编译器错了

如果编译器崩溃，或者程序的行为与源代码不符，那就是 Onion 的 bug。请把程序尽量缩短，然后[报告](https://github.com/onion-lang/onion/issues/new?template=friction.md)。

<!-- en: 9904d3f4ca -->
## 下一步

- [脚本运行器](../tools/script-runner.md) - `onion` 的全部选项
- [错误代码](../reference/error-codes.md) - 编译错误的含义
