<!-- en: 3e830ef17f -->
# 开发指南

如何修改编译器、库或文档，以及如何检查所做的修改。

<!-- en: c6144136c5 -->
## 开始之前

<!-- en: 7d19e7915b -->
### 前提条件

- JDK 17 或更高版本
- Git
- 文本编辑器。`vscode-onion/` 中的 VS Code 扩展可以高亮 `.on` 文件

<!-- en: f915ecbf92 -->
### 克隆仓库

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
```

<!-- en: a8f178ac89 -->
### 构建项目

```bash
./build.on build
```

这会下载依赖，并把编译器构建到 `target/standalone/dist`。在 Windows 上，运行 `java -jar bootstrap/seed/onion-seed.jar build.on build`。[从源码构建](building.md)列出了所有任务。

<!-- en: 0beceb94d8 -->
## 项目结构

```
onion/
├── build.on                 # The build, an Onion script
├── bootstrap/seed/          # The compiler that starts the build
├── src/
│   ├── main/
│   │   ├── onion/           # Trees, scanner, standard library and other early sources
│   │   └── onion-late/      # Compiler phases, CLI entry points and other late sources
│   └── test/
│       ├── onion/
│       │   ├── src/         # Shared test helpers
│       │   └── tests/       # Test suites, *_test.on
│       └── run/             # Programs the tests use
├── batteries/               # Optional libraries
├── tools/site/              # The documentation site generator
├── run/                     # Example Onion programs
└── docs/                    # Documentation
```

<!-- en: e6944ed08e -->
## 开发流程

<!-- en: 36218d9ec0 -->
### 1. 创建功能分支

```bash
git checkout -b feature/my-new-feature
```

<!-- en: 4b9ec5e013 -->
### 2. 进行修改

编译器的修改和测试都用 Onion 编写。请添加一个没有你的修改就会失败的测试。

<!-- en: febd6eea24 -->
### 3. 构建

```bash
./build.on build
```

<!-- en: 12e523e77c -->
### 4. 运行测试

工作过程中，只[运行你涉及的套件](building.md#one-suite)。在提交 PR 之前，运行全部测试：

```bash
./build.on test
```

<!-- en: 7077923d57 -->
### 5. 手动测试

```bash
# Run a script
target/standalone/dist/bin/onion run/Hello.on

# Or compile it to class files
target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 6f791bd859 -->
### 6. 保持代码风格一致

与周围的代码保持一致：缩进用 2 个空格，每行不超过 120 个字符。

<!-- en: 4a5fb4daa1 -->
### 7. 提交修改

```bash
git add .
git commit -m "fix(server): answer HEAD for a file"
```

<!-- en: ccaa147498 -->
### 8. 推送并创建 PR

```bash
git push origin feature/my-new-feature
```

然后在 GitHub 上创建 Pull Request。

<!-- en: 93e0241dcd -->
## 常见的开发任务

<!-- en: 567ef6380b -->
### 修改解析器

在 `src/main/onion-late/onion/compiler/parser/` 中修改包含该规则的文件。然后构建，并运行 `FastPathParserParity_test.on` 和 `ErrorRecoveryParity_test.on`。

<!-- en: e15621b8b6 -->
### 添加语言特性

1. 修改 `parser/` 中包含该规则的文件。
2. 修改 `AST.on`，必要时也修改 `TypedAST.on`。
3. 修改 `Typing.on` 和 `typing/` 下的类型检查。
4. 修改 `backend/BytecodeGenerationPhase.on` 和 `backend/asm/` 中的字节码生成。
5. 添加测试，并运行 `./build.on test-bootstrap`。

要在编译器自身中使用新语法，先构建一个支持它的编译器，再用 `./build.on update-seed` 更新种子。

<!-- en: 6a46ef35d0 -->
### 添加测试

创建 `src/test/onion/tests/MyFeature_test.on`。构建会运行该目录下的每个 `*_test.on` 文件。

```onion
import { regression.ShellSuite }

class MyFeatureSpec extends ShellSuite {
public:
  def this {
    test("returns the result of main") {
      val source = """
class Answer {
public:
  static def main(args: String[]): Int = 42
}
"""
      assertSuccess(42, runScript(source, "Answer.on"))
    }

    test("rejects a String where an Int is expected") {
      val codes = errorCodes("val x: Int = \"hello\"", "Wrong.on", 10)
      assert(codes.contains("E0000"), codes.toString())
    }
  }
}

new MyFeatureSpec().run()
```

先构建编译器，然后运行测试：

```bash
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/MyFeature_test.on
```

<!-- en: 9169eb11fc -->
### 调试编译器

查看某个阶段的输出：

| 命令 | 显示的内容 |
|---|---|
| `onionc --dump-ast file.on` | 解析后的语法树 |
| `onionc --dump-typed-ast file.on` | 类型检查后语法树的摘要 |
| `onionc --profile-compile file.on` | 每个阶段所用的时间 |
| `javap -c -p Name.class` | 字节码 |

代码为 `I0000` 的错误是编译器的 bug。消息中会指出失败的阶段。

你也可以连接 JVM 调试器。下面的命令在 5005 端口等待连接：

```bash
ONION_JAVA_OPTS=-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005 \
  target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 1079f1f0d1 -->
## 代码组织

[编译器架构](../reference/compiler-architecture.md)逐一介绍各个阶段，并列出每个阶段的文件。

<!-- en: 966372983f -->
## 测试策略

测试是基于 `onion.test.FunSuite` 的 Onion 类。`src/test/onion/src` 中的辅助类扩展了它：

| 扩展的类 | 用来测试 |
|---|---|
| `ShellSuite` | 程序的返回值（`runScript`）或输出（`captureScript`） |
| `CompilerSuite` | 诊断信息：`errorCodes`、`errorMessages`、`errors` |
| `HintSuite` | 英语和日语消息中的提示 |
| `CliSuite` | 命令行工具 |
| `CorpusSuite` | 本仓库中的文件，例如 `run/` 和 `docs/` |

错误消息随区域设置而变，CI 会用英语和日语各运行一遍测试套件。请检查 `E0000` 这样的错误代码，不要检查消息文本。

完整运行还会编译示例程序和文档中的示例。

<!-- en: 060d66a4f3 -->
## 文档

<!-- en: db6d50f783 -->
### 代码文档

为公开的 Onion API 编写文档注释。

```onion
/** Return generated classes or diagnostics for the given files. */
def compile(fileNames: String[]): CompilationOutcome = compileDetailed(fileNames).toOutcome()
```

<!-- en: 0c598335f6 -->
### 用户文档

在同一个 PR 中修改 `docs/` 中的页面和 `docs/ja/` 中的日语页面。在有帮助的地方给出代码示例；测试会编译它们。

<!-- en: 966f6ea5e7 -->
### 翻译

请只编辑英语和日语页面，不要改动其他语言。其他语言会逐节跟随英语版：

- 每个译好的小节都标明它所依据的英语文本：`<!-- en: 0123456789 -->`。
- 英语小节改变后，站点会在该处显示新的英语文本。
- 因此译文永远不会过时，也永远不会阻碍你的 PR。

把站点工具编译一次，然后使用它的 `translate` 命令：

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
alias site='java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main'
site translate                                # what is left to translate, by language
site translate es                             # put the new English text into the Spanish pages
site translate es guide/shapes.md             # start a new page
site build                                    # check and write the site
```

1. `translate` 用 `todo` 标记每个待翻译的小节：`<!-- en: 0123456789 todo -->`。
2. 翻译标记下方的文本，然后删除 `todo` 这个词。保留标记的其余部分。
3. 代码、链接和标题级别保持原样。代码中的注释可以翻译。`site build` 会报告其他任何差异。

**新增一种语言**需要三样东西：在 `docs/site.json` 的 `translations` 下加入它的代码，一个包含语言名称、菜单用语和页面标题的 `docs/<code>/language.json`，以及一个 `docs/<code>/index.md`。

<!-- en: 5eba3c031f -->
## 提交与 Pull Request

[CONTRIBUTING.md](https://github.com/onion-lang/onion/blob/main/CONTRIBUTING.md) 说明了如何命名提交、Pull Request 需要什么以及之后的流程。安全问题请按 [SECURITY.md](https://github.com/onion-lang/onion/blob/main/SECURITY.md) 的说明报告，绝不要写在 issue 中。

<!-- en: fe87a5f758 -->
## 发布流程

步骤见 [RELEASING.md](../RELEASING.md)。

<!-- en: 28b031ee7a -->
## 下一步

- [从源码构建](building.md) - 详细的构建说明
- [编译器架构](../reference/compiler-architecture.md) - 编译器的内部结构
- [语言规范](../reference/specification.md) - 语言细节
