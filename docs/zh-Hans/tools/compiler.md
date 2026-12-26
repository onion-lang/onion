<!-- en: 2c45f0b593 -->
# 编译器（onionc）

`onionc` 命令把 Onion 源文件编译为 JVM 类文件。

<!-- en: 27f0dd6101 -->
## 用法

```bash
onionc [options] source files...
```

<!-- en: d3ad6f781e -->
## 选项

<!-- en: 9c709abea3 -->
### `-classpath <classpath>`

设置编译时的 classpath。代码引用外部 Java 库或其他已编译的 Onion 类时使用。

```bash
onionc -classpath lib/mylib.jar:lib/other.jar MyProgram.on
```

<!-- en: fd3f230e4a -->
### `-encoding <encoding>`

指定源文件的字符编码。在所有平台和 JDK 上默认都是 UTF-8（JDK 17 也一样，尽管它在日语 Windows 区域设置下的平台默认编码是 MS932）。

```bash
onionc -encoding UTF-8 MyProgram.on
```

<!-- en: 807e35d023 -->
### `-d <output directory>`

设置生成的类文件的输出目录。如果不指定，类文件写到当前目录。

```bash
onionc -d build/classes MyProgram.on
```

类文件按模块名组织：
- 类 Unix 系统：`org/onion_lang/MyClass.class`
- Windows：`org\onion_lang\MyClass.class`

<!-- en: d78d211caf -->
### `-maxErrorReport <count>`

限制报告的编译错误数量。适合错误很多的大型项目。

```bash
onionc -maxErrorReport 10 MyProgram.on
```

<!-- en: f3aebf03d5 -->
### `-super <super class>`

指定顶层脚本所合成的类要继承的类。只有源文件没有显式的类声明时才有意义。

```bash
onionc -super java.lang.Object MyScript.on
```

<!-- en: 5c30ebce3c -->
### `--verbose`

在编译过程中显示每个阶段（解析、改写、类型检查、代码生成）的耗时。

```bash
onionc --verbose MyProgram.on
```

<!-- en: 90b350455c -->
### `--dump-ast`

把解析得到的 AST 打印到 stderr。便于调试语法和解析。

```bash
onionc --dump-ast MyProgram.on
```

<!-- en: c919c4df01 -->
### `--dump-typed-ast`

把带类型的 AST 摘要（类、字段、方法）打印到 stderr。

```bash
onionc --dump-typed-ast MyProgram.on
```

<!-- en: 42853dd708 -->
### `--profile-compile`

输出编译概况：各阶段耗时、源文件数、classpath 大小和生成的类的数量。

```bash
onionc --profile-compile MyProgram.on
```

<!-- en: 4640442a00 -->
### `--profile-format <text|json>`

选择编译概况的呈现格式。

```bash
onionc --profile-compile --profile-format json MyProgram.on
```

<!-- en: 3bc02f59e2 -->
### `--profile-output <target>`

把编译概况写到 `stderr`、`stdout` 或文件路径。

```bash
onionc --profile-compile --profile-format json \
       --profile-output target/profile.json \
       MyProgram.on
```

<!-- en: 80d3dabfcc -->
### `--warn <off|on|error>`

控制警告的报告。`error` 把警告当作编译错误。

```bash
onionc --warn error MyProgram.on
```

<!-- en: 5cc26906b7 -->
### `--Wno <codes>`

按代码或名称屏蔽特定类别的警告。

```bash
onionc --Wno W0001,unused-parameter MyProgram.on
```

每个代码既可以写成 `W####` 的形式，也可以写成下面列出的 `--Wno` 名称。说明中标有**（保留）**的，是编译器在这里接受但从不实际报告的代码：目前还没有检测它的处理，所以屏蔽它没有任何作用。

| 代码 | 名称 | 说明 |
|------|------|--------------|
| `W0001` | `unused-variable` | 未使用的变量 |
| `W0002` | `unused-import` | 未使用的导入（保留） |
| `W0003` | `unreachable-code` | 不可到达的代码 |
| `W0004` | `deprecated`, `deprecated-feature` | 已弃用的功能（保留） |
| `W0005` | `shadowed-variable` | 被遮蔽的变量 |
| `W0006` | `unused-parameter` | 未使用的参数 |
| `W0007` | `empty-block` | 空代码块（保留） |
| `W0008` | `redundant-cast` | 多余的类型转换（保留） |
| `W0009` | `possible-null-deref`, `null-deref` | 可能的 null 解引用（保留） |
| `W0010` | `unnecessary-conversion` | 不必要的类型转换（保留） |
| `W0011` | `unchecked-cast` | 未检查的转换：运行时检查无法验证其类型参数的转换 |
| `W0012` | `null-to-non-nullable` | 把 null 赋给不可空的类型 |
| `W0013` | `suspicious-interpolation` | 可疑的字符串插值语法 |
| `W0014` | `discarded-toplevel` | 定义了 main，因此顶层语句被忽略 |
| `W0015` | `platform-unboxing` | 装箱的平台值被隐式拆箱为非 null 的基本类型 |
| `W0016` | `ineffective-tail-recursive` | 写了 `@TailRecursive` 标注，但该方法或它所在的相互递归组无法优化 |
| `W0017` | `malformed-effect-table` | 库 jar 的效果表格式有误，已忽略 |
| `W0018` | `foreign-effect-entry` | 库 jar 的效果表列出了 jar 之外的类，这些条目已忽略 |
| `W0019` | `discarded-builder-result` | 丢弃了不可变构建器方法的结果，或 `xs.sort()`、`s.trim()` 这类修改副本，因此调用没有效果 |
| `W0020` | `extension-method-shadowed` | 扩展方法的名称和参数个数与已有成员完全相同，所以该扩展永远不会被调用 |
| `W0021` | `history-not-proved` | 某个方法可能违反 history；求解器找到了反例 |
| `W0022` | `shape-not-sampled` | 没有检查 Shape 的契约：它的值类型无法采样 |
| `W0023` | `predicate-not-run` | 构建时没有运行某个契约谓词或 Shape 的往返检查：它会接触外部世界，或没有按时完成 |
| `W0024` | `history-not-checked` | 某个方法写入了 history 所涉及的字段，而没有任何检查能确定该 history 是否仍然成立 |
| `W0025` | `override-breaks-contract` | 某个重写可能违反它继承的契约；求解器找到了反例 |
| `W0026` | `contract-not-enforced` | `--contracts runtime` 不会在运行时强制执行某个契约子句 |
| `W0028` | `ensures-not-proved` | 某个方法可能违反自己的 `ensures`；求解器找到了反例 |
| `W0030` | `unmarked-nullable-overload` | 没有写 `override` 的方法与继承的方法只在 `?` 或装箱上不同，所以它是重载，而不是重写 |
| `W0031` | `unknown-import-package` | 通配符导入指定的包中没有任何类 |
| `W0032` | `top-level-val-other-entry` | 不再报告：读取顶层 `val` 的类会看到它已经设置好 |
| `W0033` | `function-type-spelling` | 函数类型写成了 `Function1[A, B]`；请写 `A -> B`（`onion migrate` 会改写） |
| `W0034` | `split-by-pattern` | `split(".")` 把 `.` 当作正则表达式；请写 `split(re"\.")` |
| `W0027` | `contract-trusted` | 依赖了未经验证的契约（`@Trusted`） |

<!-- en: e6b545160f -->
### `--contract-seed <n>` / `--contract-samples <n>`

控制带参数的谓词（写有 `ensures result` 的 `static def`）如何采样。样本失败时会报告产生它的设置，因此可以原样重现；增加样本数会扩大搜索范围。

```bash
onionc --contract-samples 500 MyProgram.on
onionc --contract-seed 7 MyProgram.on
```

<!-- en: a118d76069 -->
### `--contracts <off|check|runtime>`

接受契约子句（方法上的 `requires` 和 `ensures`，类中的 `invariant` 和 `history`）并进行静态检查。这是预览功能（RFC #2557）。默认是 `check`。使用 `--contracts off` 时，契约子句是指出该标志的错误，因此契约绝不会被悄悄忽略。

`check` 检查子句的类型并运行静态检查。**程序运行时不强制执行任何内容。** `runtime` 除此之外还为每个 `requires` 子句保留守卫：子句为假时，方法在执行方法体之前抛出 `onion.ContractViolation`（一种 `AssertionError`），消息中包含该子句和方法。`ensures`、`invariant` 和 `history` 的守卫尚未实现。`verify`（证明）是保留名称：在它真正能检查之前，命令行会拒绝它。

```bash
onionc --contracts check MyProgram.on
```

<!-- en: f1e7ca0739 -->
### `--effects`

把推断出的每个已编译方法的效果集合（`read write net exec env clock rand console unknown`；为空表示纯）打印到 stderr。

```bash
onionc --effects MyProgram.on
```

<!-- en: 773f227052 -->
### `-g:none`

不把局部变量的名称写入类文件，使文件更小。调试器仍然可以单步执行源代码，但不会显示任何变量。

```bash
onionc -g:none MyProgram.on
```

<!-- en: ce5269c1b7 -->
### `--print-classpath`

打印运行已编译的类所需的 classpath，然后退出，不编译任何内容。这一行写到 stdout，用平台的路径分隔符（`:`，在 Windows 上是 `;`）分隔，并按以下顺序包含各项，每项只出现一次：

1. 输出目录：`-d` 的值，没有时为 `.`，因为 `onionc` 把类写到那里；
2. 给出 `-classpath` 时，其中的各项；
3. 给定文件的 `//> using dep` 指令解析到的 jar，包括传递依赖（见下面的“依赖”）。

指令的解析方式与编译时完全相同，使用同一个缓存，所以之后编译不会有额外开销。下载进度和错误写到 stderr；指令格式有误或文件无法读取时，以非零代码退出，不打印 classpath。

```bash
onionc -d out Main.on
java -cp "$(onionc --print-classpath -d out Main.on)" Main
```

<!-- en: 214334d3e4 -->
## 依赖（`//> using dep`）

`onionc` 读取所编译文件中的 `//> using dep` 和 `//> using repository` 指令，与[脚本运行器](script-runner.md)完全一样：同样的解析器、同样的精确版本规则、同样的依赖解析和同样的 classpath 缓存。解析到的 jar（包括传递依赖）排在 `-classpath` 的各项之后，加入编译 classpath。

```onion
//> using dep "com.google.code.gson:gson:2.11.0"

import { com.google.gson.Gson }

class ToJson {
public:
  static def of(value: Object): String { return new Gson().toJson(value) }
}
```

```bash
onionc -d out ToJson.on
```

一起编译多个文件时，它们的指令会**合并**：任何一个文件声明的库都在所有文件的 classpath 上，仓库按文件及其中各行的顺序查找。同一个模块出现两个版本是错误，不论两处声明在同一个文件还是两个文件中，错误会指出这两个文件。指令有错误时，`onionc` 在编译任何内容之前停止。

`onionc` 只负责编译：要运行这些类，`java` 的 classpath 上必须有同样的 jar。[`--print-classpath`](#--print-classpath) 会打印该 classpath；[项目](project-cli.md)（`onion run`）或脚本运行器会替你设置好。

<!-- en: 0d19ab4631 -->
## 示例

<!-- en: 05cbdf832f -->
### 基本编译

编译单个文件：

```bash
onionc Hello.on
```

类文件会写到当前目录。声明了 `class Hello` 的文件生成 `Hello.class`。自身带有语句的文件生成 `HelloMain.class`。

<!-- en: e97095ba33 -->
### 多个文件

编译多个源文件：

```bash
onionc Person.on Employee.on Manager.on
```

<!-- en: 9d0fb69d31 -->
### 指定输出目录

整理输出：

```bash
onionc -d out/classes src/Main.on src/Utils.on
```

类文件出现在 `out/classes/` 中。

<!-- en: d481e44220 -->
### 指定 classpath

引用外部库：

```bash
onionc -classpath lib/gson-2.8.jar:lib/commons-lang.jar \
       src/JsonParser.on
```

<!-- en: 769828c3cc -->
### 完整示例

```bash
onionc \
  -d build/classes \
  -classpath lib/external.jar \
  -encoding UTF-8 \
  -maxErrorReport 20 \
  src/*.on
```

<!-- en: 32e8559e3a -->
## 运行编译好的程序

编译之后，用 Java 运行。程序需要 `onion.jar`，它在安装 Onion 的目录中。在 Windows 上，请用 `;` 代替 `:`。

```bash
# Compile
onionc -d build Main.on

# Run with Java
java -cp "/path/to/onion.jar:build" Main
```

如果要分发一个能用 `java -jar` 运行的 JAR，请创建[项目](project-cli.md)并使用 `onion package`。它会把库和 Onion 运行时都放进 JAR。

<!-- en: b44dc46271 -->
## 模块组织

Onion 使用与 Java 类似的模块名（包）：

**MyClass.on：**
```onion
module com.example.myapp

class MyClass {
  public:
    static def main(args: String[]): void {
      println("Hello")
    }
}
```

编译：
```bash
onionc -d build MyClass.on
```

输出：
```
build/com/example/myapp/MyClass.class
```

运行：
```bash
java -cp "/path/to/onion.jar:build" com.example.myapp.MyClass
```

<!-- en: 83f09968e4 -->
## 编译错误

每个错误都会给出文件、行和列、错误代码以及源代码行。通常还有提示：

```text
$ onionc BadProgram.on
BadProgram.on:5:18: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  5 |     val n: Int = "a"
    |                  ~~~
BadProgram.on:6:13: [E0002] local variable count is not found.
  hint: `count` is a function. Call it with its arguments, or use it where a function type is written: `val f: A -> B = count`, `xs.map(count)`.
  6 |     println(count)
    |             ~~~~~
BadProgram.on:7:13: [E0005] a method applicable for P.getValue() is not found. Check spelling and argument types.
  7 |     new P().getValue()
    |             ~~~~~~~~~~
3 errors. Start with the first one.
```

`onion explain E0000` 会用示例解释一个代码。另见[错误代码](../reference/error-codes.md)。

<!-- en: 6ee4e3b64f -->
## 增量编译

`onionc` 每次都编译所有指定的文件。对于大型项目，可以考虑：

1. 改为[项目](project-cli.md)：`onion build` 会自己找到源文件和库
2. 分开编译各个部分，[方法见下文](#separate-compilation-and-linking)

<!-- en: 872cba92fc -->
## 与构建工具集成

<!-- en: 3d5bf82102 -->
### Makefile 示例

```makefile
SRC_DIR = src
OUT_DIR = build/classes
SOURCES = $(wildcard $(SRC_DIR)/*.on)

all: compile

compile:
	mkdir -p $(OUT_DIR)
	onionc -d $(OUT_DIR) $(SOURCES)

clean:
	rm -rf $(OUT_DIR)

run: compile
	java -cp "/path/to/onion.jar:$(OUT_DIR)" Main
```

<!-- en: de0889b17a -->
### Shell 脚本示例

```bash
#!/bin/bash

SRC_DIR="src"
OUT_DIR="build/classes"
LIBRARY="lib/gson-2.11.0.jar"
ONION_JAR="/path/to/onion.jar"

mkdir -p "$OUT_DIR"

echo "Compiling Onion sources..."
onionc -d "$OUT_DIR" -classpath "$LIBRARY" "$SRC_DIR"/*.on

if [ $? -eq 0 ]; then
    echo "Compilation successful"
    echo "Running program..."
    java -cp "$ONION_JAR:$OUT_DIR:$LIBRARY" Main
else
    echo "Compilation failed"
    exit 1
fi
```

<!-- en: fded8ae9ad -->
## 编译器输出

<!-- en: 90080937b7 -->
### 编译成功

没有输出通常表示成功：

```bash
$ onionc Hello.on
$ ls
HelloMain.class  Hello.on
```

<!-- en: def7f6bd54 -->
### 编译错误

错误和警告写到标准错误，退出代码不为 0。有错误时不会写出任何类文件。

<!-- en: c7a3b6f9d1 -->
## 分别编译与链接

Onion 的各个单元可以独立编译，并在加载时通过 classpath 链接，不必在一次 `onionc` 调用中给出所有源文件。先编译库，再针对生成的 `.class` 文件编译使用它的代码。

先编译库：

```onion
// greeter/Greeter.on
class Greeter {
public:
  def this {}
  def greet(name: String): String = "Hello, " + name
}
```

```bash
onionc -d out/lib greeter/Greeter.on
```

然后把库的输出放到 classpath 上，编译使用它的代码：

```onion
// app/Main.on
class Main {
public:
  static def main(args: String[]): void {
    IO::println((new Greeter()).greet("Onion"))
  }
}
```

```bash
onionc -d out/app -classpath out/lib app/Main.on
```

链接由 JVM 完成。运行时把每个输出目录（以及作为运行时的 `onion.jar`）放到 classpath 上：

```bash
java -cp onion.jar:out/lib:out/app Main   # prints: Hello, Onion
```

类、接口、记录、枚举、继承、静态成员**以及泛型类型**都可以跨越单元边界。泛型类型会保留类型参数，因为 `onionc` 把 JVM 泛型签名写入 `.class` 文件：

```bash
onionc -d out/lib Container.on            # class Container[T]
onionc -d out/app -classpath out/lib App.on   # new Container[String](x) resolves
```

按依赖顺序编译各单元（一个单元必须在它引用的单元之后编译）。没有增量构建缓存，所以某个单元的公开 API 改变时，要重新编译依赖它的单元。

<!-- en: 5ad690b57d -->
## 下一步

- [脚本运行器](script-runner.md) - 直接运行 Onion 脚本
- [REPL](repl.md) - 交互式编程
- [从源码构建](../contributing/building.md) - 构建编译器
