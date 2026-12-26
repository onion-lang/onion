<!-- en: 5688e59e83 -->
# 从源码构建

你需要 Git 和 17 或更高版本的 JDK。除此之外不用安装任何东西。

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
./build.on build
target/standalone/dist/bin/onion run/Hello.on
```

构建脚本是 `build.on`，一个 Onion 脚本。它由签入仓库的种子编译器 `bootstrap/seed/onion-seed.jar` 运行。

在 Windows 上，通过 Java 启动：

```powershell
java -jar bootstrap/seed/onion-seed.jar build.on build
target\standalone\dist\bin\onion.bat run\Hello.on
```

<!-- en: bd7e1c7cac -->
## 任务

在检出目录的根目录运行 `./build.on <task>`。

| 任务 | 作用 | `target/standalone/` 中的结果 |
|---|---|---|
| `build` | 构建编译器、库和工具 | `dist/onion.jar`, `dist/lib/`, `dist/bin/` |
| `test` | 运行 `test-onion`、`test-llm` 和 `test-scripts` | `onion-tests.xml`, `llm-tests.xml` |
| `test-onion` | 测试编译器、库和工具 | `onion-tests.xml` |
| `test-bootstrap` | 只检查编译器能否逐字节地重现自身。`test-onion` 已包含此项 |  |
| `test-llm` | 构建并测试 [LLM 扩展库](../batteries/llm.md) | `onion-llm.jar`, `llm-tests.xml` |
| `test-scripts` | 测试仓库自己的脚本，并构建本站点 |  |
| `assembly` | 把编译器及其依赖打包成一个 JAR | `onion-assembly.jar` |
| `dist` | 打包发行版 | `onion-dist.zip` |
| `maven` | 排好发布到 Maven Central 的文件 | `maven/` |
| `release` | 一并运行 `test`、`assembly` 和 `dist` | 除 `maven/` 外的以上全部 |
| `update-seed` | 用刚构建的编译器替换种子 | `bootstrap/seed/onion-seed.jar` |

一次构建约需 15 秒。完整的测试套件在 4 核上约需 8 分钟。

| 选项 | 含义 |
|---|---|
| `--language en` 或 `--language ja` | 测试运行时的区域设置。默认使用本机的设置 |
| `--offline` | 缺少依赖时报错，而不是下载 |
| `--with-maven` | 与 `test` 一起使用时，同时执行 `maven` 的工作 |
| `--version X.Y.Z` | `maven` 写入的版本号，默认为 `0.0.0-local` |

首次构建会从 Maven Central 下载依赖。`project/dependencies.lock` 用校验和固定每一个依赖。

每次构建都从源码开始，所以没有需要清理的东西。删除 `target` 即可移除全部输出，包括下载的依赖。

<!-- en: c7fed0a915 -->
## 构建的过程

1. 种子编译 `src/main/onion`。
2. 种子参照这些类编译 `src/main/onion-late`。
3. 新的编译器重新编译两棵源码树。最终结果只包含这些类。

两棵 Onion 源码树都只能使用种子能理解的语法。[`src/main/onion/README.md`](https://github.com/onion-lang/onion/blob/main/src/main/onion/README.md) 解释了这个顺序。

<!-- en: df42b71eff -->
## 使用构建结果

`target/standalone/dist` 是一套完整的安装：

```bash
export PATH="$PWD/target/standalone/dist/bin:$PATH"
onion run/Hello.on           # run a script
onionc -d /tmp run/Hello.on  # compile to class files
onion repl                   # start the REPL
```

`onion-assembly.jar` 可以单独运行。`java -jar` 启动编译器 `onionc`。要运行脚本，请指定入口点：

```bash
./build.on assembly
java -jar target/standalone/onion-assembly.jar -d /tmp run/Hello.on
java -cp target/standalone/onion-assembly.jar onion.tools.OnionCli run/Hello.on
```

<!-- en: fc4b6fa5ef -->
## 运行单个测试套件 {#one-suite}

先进行构建。然后把共用的测试辅助代码编译一次，就能把任何测试文件当作脚本运行：

```bash
./build.on build
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/HelloWorld_test.on
```

- 请在 `src/test/onion` 中运行；测试以此为起点查找仓库。
- 修改编译器后，回到根目录再次运行 `./build.on build`。
- 要使用日语区域设置，请设置 `ONION_JAVA_OPTS=-Duser.language=ja`。
- `Db_test.on` 还需要 H2 数据库驱动。把 `CLASSPATH` 设为 `target/standalone/dependencies` 中的 `h2-*.jar`，它由 `./build.on test-onion` 下载。

<!-- en: 6e1d173384 -->
## 基准测试

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner
```

报告写入 `target/readiness/benchmark-v3.json`。如果只想快速确认基准测试能运行，请使用最小的设置：

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner --warmups 0 --iterations 1
```

这套基准测试测量：

- 在预热过的 JVM 中编译 `run/Hello.on`、`run/TodoManager.on` 和 `run/StatsApp.on`；
- 一个全新的 `onion run/Hello.on` 进程，包括 JVM 的启动和关闭；
- 向一个不断增长的 REPL 会话输入代码；
- 一起编译 `benchmarks/fixtures/automation-project/` 下的 20 个文件。

每一项测量 25 次，超时为 30 秒。全新进程预热 3 次，其余预热 8 次；`--warmups N` 会改变所有项的次数。报告保留原始时间、中位数和 p95，以及测量时的设置和机器信息。

以下上限是第一个实用里程碑：

| 测量项 | 中位数 | p95 |
|---|---:|---:|
| 全新的 `onion Hello.on` 进程 | 1.5 s | 2.5 s |
| 编译 `Hello.on`（已预热） | 150 ms | 300 ms |
| 编译 `StatsApp.on`（已预热） | 750 ms | 1.2 s |
| REPL 的下一次输入 | 100 ms | 250 ms |
| 20 个文件、约 2,000 行的项目 | 2.0 s | 3.0 s |

这些上限只在基准机器上强制执行：Ubuntu 24.04 x86-64、Eclipse Adoptium Temurin JDK 21、两个处理器、4 GiB 内存、2 GiB 最大堆和 G1。在那里，结果超过上限就算基准测试失败。在其他机器上，报告显示 `informational`。

要查看一次编译的时间花在哪里，请使用 `--profile-compile`：

```bash
target/standalone/dist/bin/onionc -d /tmp --profile-compile run/Hello.on
```

`benchmarks/runtime/Idioms.on` 测量的则是生成的代码。它把自然的写法与手写循环作比较；比值接近 1 表示自然的写法没有额外开销：

```bash
target/standalone/dist/bin/onion benchmarks/runtime/Idioms.on
```

Web 服务器有自己的脚本，用来与 nginx 比较速度，以及测试数小时的持续负载：参见 [benchmarks/server](https://github.com/onion-lang/onion/blob/main/benchmarks/server/README.md)。

[benchmarks/languages](https://github.com/onion-lang/onion/blob/main/benchmarks/languages/README.md) 把一些小程序与 Go 和 Rust 的同样程序作比较。

<!-- en: b0d46fb087 -->
## 故障排除

| 消息 | 解决办法 |
|---|---|
| `run this from the root of the checkout` | 用 `cd` 进入 `build.on` 所在的目录 |
| `Missing offline dependency` | 不带 `--offline` 运行一次 |
| `HTTP 429 fetching ...` | Maven Central 正在限制你的地址；请稍后再试 |
| `Unexpected contents: ...` | 删除消息中指出的文件，然后重新构建 |
| `UnsupportedClassVersionError` | `java -version` 显示的 JDK 低于 17；在 macOS 上运行 `export JAVA_HOME=$(/usr/libexec/java_home -v 17)` |

<!-- en: ec0a5212cc -->
## 下一步

- [开发指南](development.md) - 为 Onion 做贡献
- [编译器架构](../reference/compiler-architecture.md) - 内部结构
- [测试](development.md#testing-strategy) - 编写测试
