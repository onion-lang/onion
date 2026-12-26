<!-- en: b887ec83ad -->
# 编译器架构

Onion 编译器分七个阶段把 `.on` 文件变成 JVM 字节码。它本身就是用 Onion 编写的。

<!-- en: c2585966fd -->
## 概览

```
.on files
    ↓
[1] Parsing                      → untyped AST
    ↓
[2] Rewriting                    → simpler untyped AST
    ↓
[3] Typing                       → typed AST
    ↓
[4] TailCallOptimization         → typed AST
    ↓
[5] MutualRecursionOptimization  → typed AST
    ↓
[6] BytecodeGeneration           → class files
    ↓
[7] ContractChecks
```

`pipeline/PipelineRunner.on` 按顺序运行各个阶段。某个阶段发现错误时，编译就此停止。某个阶段崩溃时，会报告为 `I0000`，并附上该阶段的名称。

要查看每个阶段花费的时间，请用 `--profile-compile` 编译。

<!-- en: 88821731d4 -->
## 源码的位置

编译器分在两棵源码树中，因为[构建](../contributing/building.md#how-the-build-works)会先编译其中一棵：

| 源码树 | 内容 |
|---|---|
| `src/main/onion/onion/compiler/` | 扫描器、两种语法树、类的查找、错误值 |
| `src/main/onion-late/onion/compiler/` | 各个阶段本身 |

下面的路径都从其中一棵树的 `onion/compiler/` 开始。

<!-- en: 9fd482972c -->
## 阶段 1：解析

解析器是手写的递归下降解析器。它读取 `parser/OnionScanner.on` 产生的记号，并构建在 `AST.on` 中定义的无类型 AST。

语法分布在 `parser/` 的各个文件中：

| 文件 | 解析的内容 |
|---|---|
| `TypeParser.on` | 类型和形参 |
| `LiteralParser.on` | 数字和字符串 |
| `ExpressionParser.on` | 运算符、调用、lambda |
| `StatementParser.on` | 代码块、控制流、模式 |
| `DeclarationParser.on` | 函数、类型、成员 |
| `OnionFastParser.on` | 整个文件及其导入 |

解析失败时，`OnionSourceParsing.on` 会以恢复模式再运行一次解析器。这一次会收集多个语法错误，而不只是第一个。

<!-- en: 9676dbb48f -->
## 阶段 2：改写

`rewrite/OnionRewriting.on` 在还不知道任何类型时，把便利的语法变成更简单的语法：

| 写法 | 改写它的文件 |
|---|---|
| 带形参的 `main`、`tool` | `CommandLineRewriting.on` |
| `from re"..."`, `derive!`, `shape` | `RecordRewriting.on` |
| `do[M] { ... }` | `DoRewriting.on` |
| trait 实例 | `TraitRewriting.on` |
| 含 `case` 的 `enum` | `AdtEnumLowering.on` |

<!-- en: 5f9abc45ca -->
## 阶段 3：类型检查

`typing/TypingRun.on` 对所有文件运行四遍：

1. `OnionHeaderPass.on` 登记类、接口、记录、枚举和别名。
2. `OnionOutlinePass.on` 解析成员、超类型和类型形参。
3. `TypingBodyPass.on` 检查方法和构造函数的主体，并推断类型。
4. `OnionDuplicationPass.on` 查找重复的成员，以及因类型擦除而变得相同的方法。

随后它检查效果和契约。结果是在 `TypedAST.on` 中定义的有类型 AST：每个表达式都有类型，每个名字都指向它所表示的东西。

`typing/` 中值得了解的文件：

| 文件 | 作用 |
|---|---|
| `OnionExpressionDispatch.on` | 把每种表达式交给为它确定类型的代码 |
| `OnionNameResolution.on` | 查找一个名字所表示的类型 |
| `MethodResolution.on` | 在重载之间作出选择 |
| `GenericMethodTypeArguments.on` | 推断一次调用的类型实参 |
| `OnionMethodCalls.on` | 为方法调用确定类型 |

类通过 `ClassTable.on` 查找，局部变量通过 `LocalContext.on` 查找。

<!-- en: 67be83bc16 -->
## 阶段 4：尾调用优化

`optimization/OnionTailCallOptimization.on` 把在尾部位置调用自身的方法变成循环。该方法必须是无法被重写的：private、static、final，或者位于无法被扩展的类中。

<!-- en: 2afd6b3975 -->
## 阶段 5：相互递归优化

`optimization/OnionMutualRecursionOptimization.on` 把一组相互调用的 `@TailRecursive` 方法变成一个循环。某一组不符合条件时，它会发出警告 `W0016`。

<!-- en: 1b7f753a7e -->
## 阶段 6：代码生成

`backend/asm/OnionCodeGeneration.on` 使用 [ASM](https://asm.ow2.io/) 库写出类文件。它们可在 Java 17 或更高版本上运行。

| `backend/asm/` 中的文件 | 作用 |
|---|---|
| `OnionCodeVisitor.on` | 把有类型 AST 的每个节点交给输出它的代码 |
| `MethodEmitter.on` | 写出一个方法 |
| `OnionLocalSlots.on` | 为局部变量分配槽位 |
| `AsmUtil.on` | 把 Onion 类型映射为 JVM 类型 |

<!-- en: 4a30e2176c -->
## 阶段 7：契约检查

`verification/OnionContractChecks.on` 运行刚编译好的程序的某些部分：

- `history` 子句的反例；
- 带 `ensures result` 的谓词，使用样本值；
- 每个 `Shape`：它输出的内容读回来必须是同一个值。

只运行没有外部效果的代码。

<!-- en: 162a4d4b9f -->
## 结果与错误

`OnionCompiler.on` 是各工具使用编译器的入口。`compile` 返回 `CompilationOutcome`：

- `Success(classes)`：内存中的类文件；
- `Failure(errors)`：`CompileError` 的列表。

`compileDetailed` 还给出警告、所用时间和语法树。

`CompilationReporter.on` 输出错误时，会带上代码、位置，通常还有提示：

```
Wrong.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "hello"
    |              ~~~~~~~
1 error to fix.
```

[错误代码](error-codes.md)解释了每一个代码。

<!-- en: dc785b21c2 -->
## 工具

各个命令共用同一个编译器。它们的入口点在 `src/main/onion-late/onion/tools/` 中：

| 命令 | 文件 |
|---|---|
| `onionc` | `OnionCompilerFrontend.on` |
| `onion` | `OnionShell.on`，它通过 `OnionScriptRunner.on` 运行脚本 |
| `onion repl` | `Repl.on` |

`onion` 把脚本的类保存在内存中，并通过 `OnionClassLoader.on` 加载。

<!-- en: dbdbc5822d -->
## 自举

用自己的语言编写的编译器，需要自己的一个旧副本才能启动。这个副本就是种子 `bootstrap/seed/onion-seed.jar`。`./build.on test-bootstrap` 检查新的编译器能否逐字节地重现自己的类文件。

<!-- en: 83ffe8871c -->
## 下一步

- [语言规范](specification.md) - 语言细节
- [从源码构建](../contributing/building.md) - 构建编译器
- [开发指南](../contributing/development.md) - 修改编译器
