<!-- en: a5bd6ec32b -->
# 项目命令行（onion new/init/build/run/test/check/explain/search/add/remove/outdated/update/package/publish/clean）

`onion` 命令可以创建、构建、运行、测试和分享项目。项目就是一个目录：里面有 `onion.toml`，源代码放在 `src/`，测试放在 `tests/`。除此之外不需要任何设置。

单个文件不需要项目：`onion file.on` 就能[运行它](script-runner.md)。

<!-- en: 3513672f8c -->
## 快速开始

```bash
onion new hello
cd hello
onion run
onion test
```

`onion new hello` 会创建：

```text
hello/
├── onion.toml
├── src/
│   └── main.on
└── tests/
    └── main_test.on
```

生成的内容放在 `hello/target/` 下，`onion clean` 会把它删除。不会初始化 Git 仓库，也绝不会覆盖已有的路径。

生成的清单文件：

```toml
[package]
name = "hello"
version = "0.1.0"
```

生成的程序：

```onion
def main(): void {
  println("Hello, hello!")
}
```

生成的测试：

```onion
import { onion.test.FunSuite }

class MainSuite extends FunSuite {
public:
  def this {
    test("addition") {
      assertEquals(2 + 2, 4)
    }
  }
}

new MainSuite().run()
```

<!-- en: a7ddca3b26 -->
## 命令

```text
onion help [<command>]
onion new [--web] <name>
onion init [--web] [<name>]
onion build [--verbose]
onion run [--verbose] [-- <arguments...>]
onion test [--verbose] [--coverage] [--report-xml <path>] [<name>...]
onion check [--format text|json|github] [--deny-warnings] [<path>...]
onion debug [--at <place>] [--trace <function>] [...] <source.on> | run | test
onion explain <code>
onion mcp [--read-only]
onion search [<word>...]
onion add [--test] <group:artifact[:version]>
onion add --path <dir>
onion add --git <url> [--tag <tag> | --rev <commit>]
onion remove <name>...
onion outdated
onion update [--major] [<name>...]
onion generate migration <Name> [<column>:<type>...]
onion generate seeds
onion db:migrate [--to <version>] [--no-dump] [--database <url>]
onion db:rollback [--steps <n>] [--no-dump] [--database <url>]
onion db:migrate:redo [--steps <n>] [--no-dump] [--database <url>]
onion db:migrate:status [--database <url>]
onion db:schema:load [--database <url>]
onion db:schema:dump [--database <url>]
onion db:seed [--database <url>]
onion db:setup [--database <url>]
onion package [--native] [-o <file>]
onion publish [--dry-run | --release]
onion clean
onion doc [-d <dir>] [<source.on>...]
onion fmt [--check] [<path>...]
onion migrate [--check] [-classpath <path>] <path>...
```

<!-- en: 2653884428 -->
### `onion help`

`onion help` 列出所有命令，每个命令一行说明。`onion help <command>` 或 `onion <command> --help` 会显示它的写法和各选项的含义：

```text
$ onion help package
Write one jar that runs with java -jar, or one native program.

Usage:
  onion package [--native] [-o <file>]

Options:
  --native             Write a program that needs no Java and starts in milliseconds (needs GraalVM)
  -o <file>            Where to write it
```

命令打错时会给出建议，并以 `2` 退出：

```text
$ onion buidl
error: `buidl` is neither an onion command nor a file.
Did you mean `onion build`?
`onion help` lists the commands.
```

`--` 之后的内容属于程序：`onion run -- --help` 显示的是程序自己的帮助。

<!-- en: 1f5f4633be -->
### `onion init`

把当前目录变成项目：

```text
$ cd notes
$ onion init
Created /home/me/notes/src/main.on
Created /home/me/notes/tests/main_test.on
Created /home/me/notes/onion.toml
```

- **名称**取自目录名，其他字符会变成 `-`。用 `onion init <name>` 可以指定名称。
- **已有的内容不会改动。** 只有 `src/` 中没有 `.on` 文件时才写入 `src/main.on`，只有 `tests/` 中没有测试时才写入 `tests/main_test.on`。
- **`src/` 之外的 `.on` 文件**只会列出，不会移动。请把属于项目的文件移进去。

<!-- en: 787cf7ca44 -->
### `onion new --web`

改为创建 Web 应用：一个带类型的 JSON API、一个使用它的页面和一个测试。参见 [Web 应用](../guide/web-apps.md)。

- `onion init --web` 在当前目录中创建。
- 如果 `src/`、`tests/` 或 `web/` 已存在，它会拒绝执行，不写入任何内容。

<!-- en: 9b0bc14b4d -->
### 当 `onion run` 失败时

没有被捕获的异常会连同文件、行号以及到达那里的调用一起报告。退出码是 `1`：

```text
$ onion run
src/ink.on:2: error: IllegalArgumentException: negative count: ink
  2 |   if n < 0 { throw new IllegalArgumentException("negative count: " + name) }
  called from src/main.on:2 (main)
  (onion run --verbose shows the full JVM trace)
```

`--verbose` 会加上 Java 的堆栈跟踪。

<!-- en: 60fca02759 -->
### `onion test <name>...`

只运行名称中包含所给文本之一的测试：

```text
$ onion test "adds two"
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
```

- **搜索的对象**是 `onion test` 打印的名称：`<file> / <suite> / <test>`。区分大小写。
- **文件的路径**会运行整个文件：`onion test math_test`。
- **没有测试套件的文件**只在路径匹配时才运行。
- **没有匹配就是错误**，退出码为 `1`，因此拼错的名称不会看起来像成功。
- 所有测试文件仍会编译。编译失败的文件只会提示一下，除非它的路径匹配。
- 声明了套件的文件会启动一次以找出其中的测试，因此它自己的顶层代码会运行。

<!-- en: 3e48279e8b -->
### `onion test --report-xml`

把结果写成 JUnit XML，让 CI 能显示哪些测试失败了：

```bash
onion test --report-xml target/test-reports/junit.xml
```

汇总和退出码保持不变。报告无法写入时，本身就算错误。

<!-- en: d5878a8ef2 -->
### `onion test --coverage`

显示测试运行了 `src/` 的哪些行：

```text
$ onion test --coverage
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
Line coverage: 83.3% (35 of 42 lines)
Wrote /home/me/calc/target/coverage/index.html and /home/me/calc/target/coverage/cobertura.xml
```

| 文件 | 用途 |
|---|---|
| `target/coverage/index.html` | 给人看：每个文件的比例，以及标出运行过和未运行的行的源代码 |
| `target/coverage/cobertura.xml` | 给 CI：Cobertura 格式，GitLab、Jenkins、Azure DevOps 和 Codecov 都能读取 |

- **只计算有代码的行。** 空行、注释和右花括号都不算。
- **一行中只要有代码运行过，就算运行过。** 写在一行里的 `if a { b() } else { c() }` 看不出运行了哪个分支。
- **指定测试名称时**，报告只涵盖这些测试。每次运行都会替换报告。
- **不统计的内容：** 测试本身、依赖、字段初始化式，以及测试作为另一个进程启动的程序。
- 退出码仍然只表示测试是否通过。

<!-- en: 44bb7890e0 -->
### `onion check`

不运行任何东西，只找出错误和警告：

```text
$ onion check
src/main.on:3:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  3 | val x: Int = "s"
    |              ~~~
Checked 12 file(s): 1 error(s), 0 warning(s)
```

- **在项目中**，它检查 `src/` 和 `tests/` 下的所有文件。`onion build` 不编译测试。
- **指定路径时**，它检查那些脚本和目录。项目中的文件与整个项目一起检查，脚本则单独检查。
- **不会运行你的代码**，也不会向项目写入任何内容。构建时会求值的契约谓词在这里也不求值，因此 `onion build` 仍可能报告 `E0113`。例外是以路径或 git 依赖的其他 Onion 项目：它们会像构建时一样先被构建。
- **退出码**在有错误时是 `1`。加上 `--deny-warnings`，有警告时也是 `1`。
- **`--hook`** 供编程智能体在编辑之后使用：[AI 智能体与 Onion](ai-agents.md#checking-from-another-agent)。

| `--format` | 用途 |
|---|---|
| `text` | 给人看。默认值 |
| `json` | 给程序：`diagnostics` 中有每条信息的文件、位置、严重程度、代码和内容 |
| `github` | 给 GitHub Actions，它会在拉取请求的对应行上显示每条信息 |

<!-- en: bc6826affa -->
### `onion debug`

运行项目（`onion debug run`）、它的测试（`onion debug test <name>`）或一个脚本，并报告异常处、指定行和函数中的变量。参见[调试](../guide/debugging.md#see-the-variables-without-stepping)。

<!-- en: 16ffc11f1b -->
### `onion explain`

说明错误或警告代码的含义，内容来自已安装版本的文档：

```text
$ onion explain E0066
`E0066` — Raw generic type not allowed

A generic type was used without type arguments. ...
```

不需要网络。在日语区域设置下，文本是日语。

<!-- en: 600cb420d4 -->
### `onion mcp`

启动一个 Model Context Protocol 服务器，让 AI 智能体可以检查和运行 Onion 代码，并查阅资料。参见 [AI 智能体与 Onion](ai-agents.md)。

<!-- en: 996cf12e09 -->
### `onion search`

在公开列表中查找 Onion 库，并打印添加每个库的命令：

```text
$ onion search claude
onion-llm - Calls Claude and reads the answer back as a typed record
  https://github.com/onion-lang/onion
  onion add org.onion-lang:onion-llm
```

- **每个词都必须匹配**名称、描述或地址。不区分大小写。不给词时会打印整个列表。
- **只列出 Onion 库。** Java 库请在 [central.sonatype.com](https://central.sonatype.com) 搜索。
- **要加入你的库**，请提交一个拉取请求，在 [libraries.toml](https://github.com/onion-lang/onion/blob/main/libraries.toml) 中加几行。库必须在 Maven Central 上，或者在带有版本标签的 git 仓库中。被列出并不代表代码经过审查。

<!-- en: 43cd83827d -->
### `onion add`

向 `onion.toml` 添加依赖：

```text
$ onion add com.google.code.gson:gson
Resolving com.google.code.gson:gson:2.15.0
Added "com.google.code.gson:gson" = "2.15.0"
$ onion add --path ../greeter
Added greeter = { path = "../greeter" }
```

- **不写版本时**，会依次在项目的仓库和 Maven Central 中取最新的非预发布版本。`group:artifact:version` 可以指定版本。
- **先检查再写入。** 无法解析的库不会带来任何改动。
- **已有的库**会在原处换成新版本。
- **`--test`** 会把它添加为[仅供测试使用](#test-dependencies)。
- **`--path <dir>`** 以[另一个 Onion 项目](#another-project-by-path)自己的名称添加它。
- **`--git <url>`** 以 [git 仓库中的 Onion 项目](#a-project-from-git)自己的名称添加它。它取最新的版本标签，例如 `v1.2.0`；用 `--tag` 和 `--rev` 可以指定。
- **文件的其余部分保持原样**，包括注释。

`onion.lock` 会在下一次 `build`、`run` 或 `test` 时更新。

<!-- en: 3205442b29 -->
### `onion outdated`, `onion update`

`outdated` 列出有更新版本的依赖。`update` 采用不应该破坏你代码的版本：

```text
$ onion outdated
Library                    Now       Compatible  Newest
com.google.code.gson:gson  2.10.1    2.15.0      2.15.0
com.google.guava:guava     31.1-jre  -           33.8.0-jre
$ onion update
Changed com.google.code.gson:gson from 2.10.1 to 2.15.0
com.google.guava:guava 33.8.0-jre may break your code. To take it: onion update --major com.google.guava:guava
```

- **兼容（Compatible）**指第一个数字相同：2.10 到 2.15。1.0 之前指前两个数字相同：0.4.1 到 0.4.9。这只是惯例，库不一定遵守，所以请运行你的测试。
- **`--major`** 不管数字如何都取最新版本。
- **写出名称**可以限定更新范围：`onion update gson`。两个库的短名称相同时，请写 `group:artifact`。
- **要么全部，要么全不。** 如果新版本无法一起解析，`onion.toml` 保持不变。
- **git 依赖**会换到更新的版本标签。写了 `rev` 或 `path` 的依赖不会改动。
- **跳过预发布版本**，除非你正在使用预发布版本。变体保持不变：`-jre` 绝不会变成 `-android`。

<!-- en: 2a9c845e1d -->
### `onion remove`

从 `onion.toml` 中去掉依赖：

```text
$ onion remove gson
Removed "com.google.code.gson:gson" = "2.15.0"
```

<!-- en: 74f9f7421d -->
### `onion generate migration`, `onion db:`

一步一步地修改数据库的表。用法见[数据库指南](../guide/database.md#change-the-schema)，迁移里可以写什么见[参考](../reference/stdlib.md#schema-migrations)。

```text
$ onion generate migration AddEmailToUsers email:string:uniq
Created db/migrate/20261223093000_add_email_to_users.on
$ onion db:migrate --database jdbc:sqlite:app.db
```

- **名称决定写入的内容。** `Create<Table>`、`Add<What>To<Table>` 和 `Remove<What>From<Table>` 会使用给出的列。其他名称会得到空的 `change`。
- **列**写成 `<name>:<type>`。类型后面加 `!` 表示不允许 NULL。末尾加 `:index` 或 `:uniq` 会添加索引。类型有 `string`、`text`、`integer`、`bigint`、`float`、`decimal`、`boolean`、`date`、`time`、`datetime`、`binary`、`json`、`uuid` 和 `references`。
- **文件名**由 UTC 时间和类名组成。如果类的名称不同，构建会失败。
- **数据库**由 `--database <url>` 指定，否则使用 `DATABASE_URL`。两者都接受 JDBC 地址、`postgres://user:password@host/name`、`mysql://...`、`mariadb://...` 或 `sqlite:<file>`。它的驱动必须在 `[dependencies]` 中。
- `db:migrate --to <version>` 向前或向后移动到某个版本。`--to 0` 会撤销全部。
- `db:rollback` 和 `db:migrate:redo` 接受 `--steps <n>`。
- **`db/schema.on`** 会在这三个命令改变了表之后写入。`--no-dump` 不改动它，适合没有源代码目录的服务器。`db:schema:dump` 随时可以写入它。
- `db:schema:load` 在空数据库中创建 `db/schema.on` 里的表。`db:seed` 运行 `db/seeds.on`，该文件由 `onion generate seeds` 创建。`db:setup` 两者都做。
- `--verbose` 会在错误后加上 Java 的堆栈跟踪。

<!-- en: 6ad80e04ef -->
### `onion package`

把项目写成一个 jar，只要有 17 或更高版本的 Java 就能运行。那里不需要安装 Onion：

```text
$ onion package
Packaged /home/me/hello/target/hello-0.1.0.jar
$ java -jar target/hello-0.1.0.jar
Hello, hello!
```

- **文件**是 `target/<name>-<version>.jar`。`-o <file.jar>` 写到别处，相对于当前目录。
- **jar 中包含**项目的类、解析出的依赖和 Onion 的运行时库。不包含编译器。
- **它启动的就是 `onion run` 启动的程序**，因此项目必须恰好有一个[入口点](#entrypoint-convention)。参数直接交给程序：`java -jar app.jar --help`。
- **退出码**在 `main` 返回非零数字或抛出异常时是 `1`。未捕获的异常会打印 Java 的堆栈跟踪。
- **相同的输入得到相同的字节。** 各条目的时间和顺序是固定的。

各依赖的 jar 会合并到这一个 jar 中：

| 出现在多个 jar 中 | 处理方式 |
|---|---|
| `META-INF/services/*` | 合并提供者列表 |
| 其他任何文件 | 按 classpath 顺序，以第一个为准 |
| jar 的签名、清单或 `module-info.class` | 不包含 |

<!-- en: bfd8c085e9 -->
#### 原生程序

`onion package --native` 写出一个可执行文件，它不需要 Java，几毫秒就能启动：

```text
$ onion package --native
Building hello with native-image. This takes a minute or two.
Packaged /home/me/hello/target/hello
$ ./target/hello
Hello, hello!
```

它需要 [GraalVM](https://www.graalvm.org/downloads/) 的 `native-image`，JDK 21 或更高版本。Onion 依次在 `GRAALVM_HOME`、`JAVA_HOME` 和 `PATH` 中查找。

|  | `onion package` | `onion package --native` |
|---|---|---|
| 运行环境 | 任何装有 Java 17 的系统 | 构建时所用的系统和处理器 |
| 启动 | 约 0.1 秒或更长 | 几毫秒 |
| 长时间计算 | 更快：JVM 在运行中优化 | 往往更慢 |
| 适合 | 服务器、数据处理任务 | 命令行工具、小型容器 |

**按名称查找类的库可能在运行时失败。** 许多库自带 `native-image` 需要的列表。没有自带的，请看[它的指南](https://www.graalvm.org/latest/reference-manual/native-image/metadata/)。Onion 自己的库、记录和 JSON 不需要任何处理。

<!-- en: f17562d822 -->
### `onion publish`

把库发布到 Maven Central，任何人都可以用 `onion add group:name` 添加它。如果不想注册账号就分享，用 [git 仓库](#a-project-from-git)就够了。

**只做一次：**

1. 登录 [central.sonatype.com](https://central.sonatype.com) 并验证一个命名空间。用 GitHub 登录会得到 `io.github.<user>`。
2. 在 [central.sonatype.com/usertoken](https://central.sonatype.com/usertoken) 创建用户令牌。把 `CENTRAL_USERNAME` 和 `CENTRAL_PASSWORD` 设为它的两部分。
3. 用 `gpg --gen-key` 生成 GPG 密钥，并把公钥发送到密钥服务器：`gpg --keyserver keyserver.ubuntu.com --send-keys <key id>`。`gpg` 会询问口令；在无法询问的地方（例如 CI），请设置 `PGP_PASSPHRASE`。
4. 在 `onion.toml` 中说明这个库。每个键都是必需的：

```toml
[publish]
group = "io.github.someone"
description = "Greets people"
license = "MIT"                      # an SPDX name; "MIT OR Apache-2.0" for a choice
repository = "https://github.com/someone/greeter"
developer = "Some One"
```

**每个版本：**

```text
$ onion publish --dry-run
Checked io.github.someone:greeter:1.0.0. Nothing was signed or uploaded:
  target/publish/io/github/someone/greeter/1.0.0/greeter-1.0.0.jar
  ...
$ onion publish
Uploaded io.github.someone:greeter:1.0.0 as deployment 2f6c...
Maven Central accepted io.github.someone:greeter:1.0.0. Press Publish to release it, for good: https://central.sonatype.com/publishing/deployments
```

- **发布是永久的。** 发布后既不能修改也不能删除。所以 `onion publish` 会停在最后一步之前，由你在页面上点击 Publish。`--release` 会连这一步也做完。
- **`--dry-run`** 不需要账号和密钥。此时 `target/publish` 就是一个 Maven 仓库：把它的 `file:` URL 写到另一个项目的 [`[[repositories]]`](#repositories) 中，就可以试用这个库。
- **发布的内容：** 类、带有依赖的 POM、源代码，以及 `onion doc` 生成的页面。用户可以按名称调用库的顶层函数。
- **每个文件都需要 `module`。** 没有它，类可能与别的库中的类冲突。
- **不包含项目自己的程序：** 即 `onion run` 启动的文件。库不能使用它。
- **依赖也必须已经发布。** `path` 依赖、`git` 依赖和快照版本会被拒绝。

<!-- en: db99ae7e8c -->
### `onion fmt`

整理空白。在项目中，它格式化 `src/` 和 `tests/` 下的所有文件：

```bash
onion fmt
```

指定路径时，它格式化那些文件和目录，在项目之外也可以：

```bash
onion fmt scripts/
```

`--check` 不写入任何内容，只列出会改动的文件；只要有一个就以 `1` 退出。适合在 CI 中使用：

```bash
onion fmt --check
```

| 它改动的内容 | 之前 | 之后 |
|---|---|---|
| 逗号或点之前的空格 | `f(a , b)` | `f(a, b)` |
| 负号之后的空格 | `f(- 1)` | `f(-1)` |
| 文件末尾缺少的换行 |  | 补上 |

其余内容一个字节都不变：

- **缩进。** 一行可以在没有括号的情况下延续上一行，因此仅凭花括号无法判断正确的缩进。
- **换行。** 换行可以结束语句，移动它可能改变程序。
- **括号周围的空格。** 它们常常用来对齐各列。

写入文件之前，它会检查新文本的记号和注释是否与原来相同。如果不同，文件保持原样，命令会报告一个 bug。

<!-- en: c649cc5f66 -->
### `onion migrate`

改写旧版 Onion 接受的代码，让它在今天能够编译。它直接修改文件，并打印每一处改动：

```bash
onion migrate scripts/
```

```text
scripts/old.on:5:3: ret -> yield
Migrated 1 of 4 file(s)
```

| 对象 | 之前 | 之后 |
|---|---|---|
| 模式匹配 | `select n { case 1, 2: a() else: b() }` | `n match { case 1 \| 2 => a() case _ => b() }` |
| 对象自身 | `self` | `this` |
| 函数类型 | `Function1[Int, Int]` | `Int -> Int` |
| `do` 块的最终值 | `ret a + b` | `yield a + b` |
| 随机整数 | `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)` |
| 记录的 `law` | `law rt(p: Pt) { e }` | `public: static def rt(p: Pt): Boolean ensures result = e` |
| `example` | `example { e }` | `static def example1(): Boolean ensures result = e` |

- **请把同一个程序的文件一起写出：** `onion migrate src/ tests/`。互不相关的脚本请逐个迁移。目录会查找其中的 `.on` 文件。
- **`--check`** 不写入任何内容，打印会改动的地方；只要有改动就以 `1` 退出。
- **只改代码。** 字符串、注释和空白保持原样。字符串 `#{...}` 中的代码也会改写。
- **由编译器决定。** 当 `ret` 或 `self` 之类的旧词可能是你自己起的名称时，只有文件按原样无法编译、改写后可以编译，才会改动它。
- **不做猜测。** 无法决定的地方会连同行号和编译器的错误一起打印，文件保持原样。此时退出码是 `1`。请修复那个错误，或手动修改那一行。
- **`-classpath <path>`** 指定来自别处的类，例如某个库的 jar。

[迁移到 1.0](../migration/pre-1.0.md) 说明了每一项变更，包括无法自动改写的变更。

<!-- en: 535f6fe38b -->
### `onion doc`

把 API 文档写成 HTML。在项目中，它把 `src/` 的文档写到 `target/doc`：

```bash
onion doc
```

`-d <dir>` 写到别处。指定源文件时，在项目之外也可以使用：

```bash
onion doc -d api src/main.on src/util.on
```

页面会显示类、接口、记录、枚举和方法上的 `/** … */` 注释。

<!-- en: 41bb212611 -->
### 命令可以在哪里使用，以及退出码

项目命令先在当前目录查找 `onion.toml`，再逐级向上查找。所以在 `src/` 或项目的任何其他目录中也能使用。

| 退出码 | 含义 |
|---|---|
| `0` | 成功 |
| `1` | 项目、清单、构建、测试或程序失败 |
| `2` | 命令行写法有误 |

<!-- en: 7cea14741c -->
## 清单文件

`onion.toml` 需要 `[package]`，其中有两个键：

- `name`：以字母开头，后面是字母、数字、`_` 和 `-`。
- `version`：[SemVer 2.0](https://semver.org/spec/v2.0.0.html) 版本，例如 `0.1.0`。

Onion 不认识的键或表是错误，这样拼写错误就不会被忽略。

<!-- en: 08007a2308 -->
### `[dependencies]`

来自 Maven 的库，每行一个，写成 `"group:artifact" = "version"`：

```toml
[package]
name = "report"
version = "0.1.0"

[dependencies]
"org.postgresql:postgresql" = "42.7.3"
"com.fasterxml.jackson.core:jackson-databind" = "2.17.0"
```

- **名称要加引号**，因为其中含有冒号。
- **版本必须精确。** 范围（`[1.0,2.0)`）、`1.+`、`LATEST`、`RELEASE` 和 `latest.*` 都是错误。可以使用 `-SNAPSHOT` 版本。
- **库所需要的库**在编译和运行时都会一并带上。
- **找不到的库**会使构建失败，并在消息中指出它的名称。

单个脚本则在开头写 `//> using dep "group:artifact:version"`：参见[脚本运行器](script-runner.md)。

<!-- en: 8ac4858a26 -->
### `[test-dependencies]`

只有测试使用的库，写法与 `[dependencies]` 相同：

```toml
[test-dependencies]
"com.h2database:h2" = "2.3.232"
```

`onion add --test com.h2database:h2` 会替你写入这一项。

- **`onion test` 和 `onion check`** 对 `tests/` 中的文件使用它们，编辑器也一样。
- **`build`、`run`、`package` 和 `publish`** 会忽略它们。它们不会被下载，不在打包的 jar 中，也不会要求你的库的用户安装。
- **以程序的版本为准。** 当两边都需要某个库时，测试使用程序运行时的版本。如果它不是你写的版本，第一次运行会给出提示。
- **`onion.lock` 会固定它们**，放在单独的 `[test]` 部分。修改 `[dependencies]` 会去掉这一部分，所以提交文件之前请运行 `onion test`。
- 同一个库出现在两个表中是错误。以路径或 git 指定的项目也是错误：请写到 `[dependencies]` 中。

<!-- en: bc5451d4ac -->
### 用路径指定另一个项目

`[dependencies]` 也可以用目录指定另一个 Onion 项目：

```toml
[dependencies]
greeter = { path = "../greeter" }
```

键是那个项目的 `onion.toml` 中的 `name`。路径相对于本项目的 `onion.toml`。

```onion
// greeter/src/greet.on
def shout(s: String): String = s.toUpperCase()

// app/src/main.on
println(shout("hello"))
```

- **可以使用的内容：** 它的类，以及可以按名称调用的顶层函数。它自己的程序（`onion run` 会启动的文件）中的函数除外。
- **何时构建：** `build`、`run`、`test` 和 `package` 会先构建它，就像在它的目录中执行 `onion build`。那边有改动时，本项目也会重新构建。
- **它自己的依赖会一并带上**，包括路径和 Maven 坐标。本项目的 `onion.lock` 会记录 Maven 的部分。两个项目要求同一个库的不同版本时，使用较新的版本。
- **类名必须不同。** 两个项目中都有的类是错误，消息会指出它的名称。文件的顶层代码也算一个类：两个项目中都有 `util.on` 时，会在 `utilMain` 上冲突。请给其中一个改名，或在开头写 `module <name>`。两个 `src/main.on` 程序没有问题，只要没有别的代码使用库中的那一个。
- 循环地相互依赖的项目是错误。

<!-- en: 78750e408d -->
### 来自 git 的项目

git 仓库中的 Onion 项目也可以作为依赖。不需要发布到任何地方：

```toml
[dependencies]
greeter = { git = "https://github.com/someone/greeter", tag = "v1.0.0" }
```

```text
$ onion run
Fetching https://github.com/someone/greeter v1.0.0
Hello, app
```

用法与[用路径指定的项目](#another-project-by-path)相同。要用这种方式分享库，请把 `onion.toml` 放在仓库的最上层并推送，然后给提交打上标签。

- **`tag` 或 `rev`：** 写其中一个。`rev` 是完整的提交，即 40 位十六进制数字。不接受分支，因为分支会移动。
- **URL** 是 `https://`、`ssh://`、`git@host:path` 或 `file://`。私有仓库可以使用你自己的 ssh 密钥和 git 凭据助手。URL 中的密码会被拒绝。
- **`onion.lock` 会记录**每个标签对应的提交。标签之后被移动也不会有任何变化，直到你删除 `onion.lock`。
- **必须安装 `git` 命令。** 只有本机还没有某个提交时才会调用它。文件保存在 Onion 的缓存目录中，因此 `onion clean` 之后不会重新获取。
- **两个库要求第三个库的不同版本**是错误。请把要用的版本写到你自己的 `[dependencies]` 中，以你写的为准。它也可以是 `path`，用来试验你自己的修改。
- 库只能在自己的仓库内用路径指定其他项目。不会获取 git 子模块，也不会跟随符号链接。

<!-- en: 60f921ed58 -->
### `[[repositories]]`

更多的 Maven 仓库。按书写顺序搜索，**先于** Maven Central：

```toml
[[repositories]]
url = "https://nexus.example.com/repository/maven-public"
```

URL 是绝对地址，以 `http`、`https` 或 `file` 开头。每个仓库写一个 `[[repositories]]`。

<!-- en: 8794df4ab6 -->
### 库保存在哪里

下载的库保存在 Onion 缓存目录的 `ivy/` 下，所有项目共用。`ONION_CACHE_DIR` 可以更改这个目录。来自 `file` 仓库的库在原处使用。

<!-- en: 59a8163c6b -->
### `onion.lock`

构建会在 `onion.toml` 旁边写入 `onion.lock`。**请提交它**，这样所有人都用相同的库构建。

- **它记录**每个库的版本和 SHA-256，包括你的库所需要的库。
- **重新写入的时机**是你修改了 `[dependencies]` 中的版本或某个仓库时。只调整各行的顺序不算。
- **对于 [git 依赖](#a-project-from-git)**，它保存标签当时对应的提交。
- **`onion clean` 不会动它。**
- **不再需要网络：** 构建一旦找到了所有库就是如此，直到锁文件改变、缺少某个库文件，或者你执行了 `onion clean`。

文件内容与锁文件的记录不同时，构建会停止：

```text
error: Resolved dependencies do not match onion.lock:
different bytes for the same file:
  postgresql-42.7.3.jar
    locked 8f3a...
    found  1c90...
A published version's bytes should never change. Check the repository, or delete onion.lock
to accept what it is serving now.
```

版本不同时也会停止：

```text
error: Resolved dependencies do not match onion.lock:
not in the lock: lib-2.0.0.jar
missing: lib-1.0.0.jar
resolved versions differ from the lock:
  com.example:lib  locked 1.0.0  resolved 2.0.0
The artifacts resolved differently from the ones the lock records; no file's bytes changed.
Delete onion.lock to resolve again and record the new answer.
```

<!-- en: a698bd8575 -->
## 源代码布局

| 文件 | 作用 |
|---|---|
| `src/**/*.on` | 程序。至少需要一个 |
| `db/migrate/`, `db/schema.on`, `db/seeds.on` | 也是程序的一部分：[数据库](../guide/database.md) |
| `tests/**/*_test.on` | 测试。没有也可以 |

不跟随符号链接。

<!-- en: d647ebb9d6 -->
## 构建缓存

`onion build` 编译项目一次，并把结果保留在 `target/` 中。`run` 和 `test` 也使用它：

```text
$ onion build
Built hello (1 classes)
$ onion build
Built hello (cached)
```

- **全部重新编译**发生在源代码、`onion.toml`、库、Java 版本或 Onion 本身改变时。你不需要为此执行 `onion clean`。
- **构建失败时**，会保留上一次成功构建的类。

<!-- en: 11ca4b4626 -->
## 入口点约定

`onion run` 启动 `src/` 中唯一的那个程序文件：

1. `src/main.on`，当它在顶层有语句时，例如 `println("hi")` 或 `val n = 1`。
2. 声明了顶层函数 `main` 的文件。
3. 声明了顶层 `tool`，并且既没有 `main` 也没有顶层语句的文件。

如果没有这样的文件，或者不止一个，它会停止并说明找到了什么。

`--` 之后的参数交给程序。这时[工具](../guide/tools.md)的反应与在脚本中一样：

```text
$ onion run -- --help
usage: meeting-summary <notes> <out>
  ...
$ onion run -- samples/notes.md out.json --plan
plan: `summarize` would
  read    derived from notes = samples/notes.md
  write   derived from out = out.json
  ...
```

用法那一行显示项目的名称。

<!-- en: 58c0e45301 -->
## 测试

<!-- en: 4448331518 -->
### 用 Onion 编写有名称的测试

把下面的内容保存为 `tests/math_test.on`，然后运行 `onion test`。标准库自带 `onion.test.FunSuite`，不需要外部测试框架。

```onion
import { onion.test.FunSuite }

class MathSuite extends FunSuite {
public:
  def this {
    test("adds two integers") {
      assertEquals(2 + 3, 5)
    }

    test("rejects invalid input") {
      val error = intercept(IllegalArgumentException::class) {
        throw new IllegalArgumentException("negative size")
      }
      assertEquals(error.getMessage(), "negative size")
    }
  }
}

new MathSuite().run()
```

构造函数登记测试用例。`run()` 按声明顺序执行它们。断言失败不会妨碍下一个用例运行。每个用例在终端和 `--report-xml` 中都有自己的结果。整个文件共用一份输出记录，在失败时或加上 `--verbose` 时显示一次。

- `assert(condition)` 可以再接受一条消息。`fail(message)` 立即失败。
- `assertEquals(actual, expected)` 和 `assertNotEquals(actual, expected)` 比较值，包括数组。
- `intercept(ExceptionType::class) { ... }` 返回匹配的异常。出现其他异常或没有异常时，测试失败。
- 重写 `beforeAll()`、`beforeEach()`、`afterEach()` 或 `afterAll()` 来做准备和清理。即使失败也会执行清理。
- `evaluate()` 返回各个结果而不打印。在命令行中请使用 `run()`。
- 用 `onion tests/math_test.on` 单独运行一个文件。它在所有用例运行完之后抛出第一个失败。
- 失败时会显示消息和源代码中的行。要看完整的 JVM 跟踪，请给 `onion` 加上 `--stacktrace`。

<!-- en: 893f229005 -->
### 以文件为单位的测试

测试文件不一定要有套件。能运行到最后就算通过：

```onion
// src/main.on
def twice(n: Int): Int = n * 2

// tests/main_test.on
Assert::equals(42, twice(21))
```

测试按名称调用项目的类和顶层函数：

- 测试文件自己声明的函数优先于项目的函数。
- 两个项目文件都声明了适用的函数时，该调用是 E0005。
- 项目的顶层语句不会在测试中运行。因此，被调用的函数读取顶层 `var` 时，得到的是 `0`、`false` 或 `null`。读取 `val` 时也一样，除非它的值是常量，例如 `val limit = 10`。
- 测试看不到其他测试文件中的函数。

各文件按名称顺序逐个运行。一个失败不会阻止其他文件。测试打印的内容会在失败时或加上 `--verbose` 时显示。失败会指出所在的行：

```text
$ onion test
test tests/summary_test.on ... FAILED

1 tests, 0 passed, 1 failed
error: tests/summary_test.on:4: AssertionError: Expected true but was false
  4 | Assert::isTrue(words.size == 4)
```

<!-- en: 47585c308f -->
## 清理

`onion clean` 只删除项目的 `target/` 目录：

```text
$ onion clean
Cleaned target
```

如果 `target` 是符号链接，它会拒绝执行。

<!-- en: de49c232a8 -->
## 与脚本和 REPL 的兼容性

只有作为第一个参数并且写法完全一致时，才会当作命令名。`onion build.on` 运行脚本 `build.on`，`onion repl` 启动 [REPL](repl.md)。

<!-- en: 281edc49a2 -->
## 尚不支持

项目目前还不能做这些事：

- 在一个项目中放多个模块或工作区；请改用[路径](#another-project-by-path)
- 使用 `src/` 和 `tests/` 以外的目录
- 只编译改动过的文件
- 每当文件改变就重新运行；脚本可以用 `onion --watch` 做到
- 在 `onion.toml` 中写脚本或钩子

<!-- en: 1c65830e39 -->
## 下一步

- [脚本运行器（onion）](script-runner.md) - 直接运行单个 Onion 文件
- [编译器（onionc）](compiler.md) - 编译为类文件
- [REPL](repl.md) - 交互式编程
