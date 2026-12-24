<!-- en: 1466db9c49 -->
# Onion 编程语言

![Build Status](https://github.com/onion-lang/onion/actions/workflows/build.yml/badge.svg?branch=main)

**脚本起步，长成程序。** Onion 是一门静态类型语言，运行在 JVM 上，可以直接调用 Java。

- **从一个文件开始。** `onion hello.on` 会先做类型检查，再运行它。带类型的 `main` 本身就是一个命令行程序，自带 `--help`。
- **长成一个项目。** `onion init` 添加清单文件和测试，`onion add` 引入 Maven 库。语言始终不变。
- **交付出去。** [`onion package`](tools/project-cli.md#onion-package) 生成一个 jar，只要有 Java 就能运行。

<!-- en: 31c2a15e2b -->
## 主要特性

- **静态类型** - 局部类型推断，在编译期发现错误
- **空安全** - 可空类型（`T?`）、安全调用（`?.`）与安全下标（`?[]`）、Elvis 运算符（`?:`）、非空断言（`!!`）、智能转换，泛型也区分可空与非空
- **数据类型** - 记录（支持泛型和解构）、携带数据的枚举，以及对密封层次结构做穷尽性检查的模式匹配
- **双向记录** - 一条 `record ... from re"..." derive!(Json, Yaml)` 声明，就能得到解析与格式化、JSON/YAML 的读与写，*两个方向*都有
- **编译期规约** - 编译器在构建时运行带 `ensures result` 的谓词，因此 `parse∘format == id` 这样的不变量由机器检查
- **简洁的类** - 主构造函数：`class Point(val x: Int, val y: Int)`
- **类型类** - `trait` / `instance`，以字典传递实现受约束的泛型（`sum[T: Numeric]`）
- **面向对象** - 类、继承、接口和方法重载
- **函数式元素** - lambda 表达式、闭包和一等函数
- **单子组合** - 用于 Option、Result 和 Future 的 do 记法
- **异步编程** - 内置 Future 类型，带函数式组合子
- **与 Java 互操作** - 直接使用 Java 的库和框架
- **以 JVM 为目标** - 编译为高效的 JVM 字节码
- **简洁的语法** - 支持尾随 lambda，代码干净易读

<!-- en: a82f5f74c7 -->
## 快速示例

```onion
// Hello World
println("Hello, World!")

// Class definition with inheritance
class Calculator extends JFrame conforms ActionListener {
  var result: Long

  public:
    def this {
      // Constructor logic
      this.result = 0L;
    }

    def calculate(x: Long, y: Long): Long {
      return x + y;
    }
}

// Lambda expressions
val filter: String -> Boolean = (line: String) -> {
  return line.startsWith("ERROR");
}

// Pattern matching with match
val value = 3
value match {
  case 0 | 1 | 2 =>
    println("Low")
  case 3 | 4 | 5 =>
    println("Medium")
  case _ =>
    println("High")
}

// Do notation for monadic composition
val result: Option[Int] = do[Option] {
  x <- parseNumber("42")
  y <- parseNumber("10")
  yield x + y
}

// Async programming with Future
val future: Future[String] = Future::async { fetchData() }
future.map { data -> processData(data) }
      .onSuccess { result -> println(result) }

// Null safety with safe call operator
val name: String? = getUserName()  // Nullable type
val upper: Object? = name?.toUpperCase()  // Safe call - returns null if name is null
val display: String = name ?: "unknown"  // Elvis operator for default value
```

<!-- en: 8db648a689 -->
## 快速入门

- [安装指南](getting-started/installation.md) - 在你的系统上安装 Onion
- [Hello World 教程](getting-started/hello-world.md) - 你的第一个 Onion 程序
- [快速上手](getting-started/quick-start.md) - 语言的核心功能
- 来自 [Java](guide/from-java.md)、[Kotlin](guide/from-kotlin.md) 或 [Python](guide/from-python.md) - 哪些写法不同

<!-- en: 19d98fe2b1 -->
## 语言指南

- [概览](guide/overview.md) - 语言的理念与设计
- [基本语法](guide/basic-syntax.md) - 变量、运算符和表达式
- [变量与类型](guide/variables-and-types.md) - 类型系统与类型标注
- [空安全](guide/null-safety.md) - 可空类型（`T?`）和安全调用运算符（`?.`）
- [控制流](guide/control-flow.md) - if、while、for、foreach、match 和 do 记法
- [函数](guide/functions.md) - 函数定义与 lambda 表达式
- [Lambda 表达式](guide/lambda-expressions.md) - 闭包与尾随 lambda 语法
- [类与对象](guide/classes-and-objects.md) - 面向对象编程
- [继承](guide/inheritance.md) - 子类与接口实现
- [集合](guide/collections.md) - 列表、映射和内置的流水线方法
- [类型类](guide/type-classes.md) - `trait`、`instance` 与受约束的泛型
- [与 Java 互操作](guide/java-interop.md) - 使用 Java 库
- [Shape](guide/shapes.md) - 有名字的边界：解析、输出，以及读取失败的全部原因
- [脚本编程](guide/scripting.md) - re""/file"" 字面量、derive!、构建时检查、管道和自动命令行

<!-- en: 88af174a84 -->
## 用 Onion 工作

- [测试](guide/testing.md) - 测试、替身、服务器，以及在构建时检查的规则
- [调试](guide/debugging.md) - 错误报告、断点，以及程序卡住时的处理
- [数据库](guide/database.md) - 从 SQL 得到记录、事务、连接池和测试
- [生产环境运行](guide/production.md) - Docker、配置、日志、指标、健康检查和干净的停止
- [代码风格](guide/style.md) - 命名、排版，以及该选哪种写法

<!-- en: 43798aeac5 -->
## 示例

- [概览](examples/overview.md) - 示例程序合集
- [基础程序](examples/basic.md) - Hello World、数组、循环、输入输出
- [面向对象示例](examples/oop.md) - 类、继承、接口、委托
- [函数式编程](examples/functional.md) - lambda、闭包、递归、do 记法、Future
- [脚本与命令行](examples/scripting.md) - 命令行参数、执行进程、文件读写
- [JSON 与 HTTP](examples/json-http.md) - 解析 JSON/YAML、HTTP 客户端基础
- [异步与并发](examples/async.md) - Future、异步组合、do 记法
- [错误处理](examples/error-handling.md) - Option、Result 和校验的写法

<!-- en: e584aa913b -->
## 工具

- [编译器（onionc）](tools/compiler.md) - 把 Onion 源文件编译成 .class 文件
- [脚本运行器（onion）](tools/script-runner.md) - 直接运行 Onion 脚本（编译并执行）
- [项目命令行（onion new/build/run/test/clean）](tools/project-cli.md) - 约定优于配置的多文件项目
- [REPL](tools/repl.md) - 用于试验的交互式环境
- [持续集成](tools/github-actions.md) - 在 GitHub Actions 中安装 Onion，检查每次推送

<!-- en: 7fb9521d8b -->
## 参考

- [语言规范](reference/specification.md) - 完整的 Onion 语言规范
- [标准库](reference/stdlib.md) - IO、Option、Result、Future 等
- [编译器架构](reference/compiler-architecture.md) - 编译器如何工作
- [错误代码](reference/error-codes.md) - 常见编译错误及其修正方法
- [效果](reference/effects.md) - 效果的词汇、效果表和 `--effects`
- [编译器内部](compiler/tail-call-optimization.md) - 尾调用优化

<!-- en: f6a55f6c84 -->
## 参与贡献

- [开发指南](contributing/development.md) - 如何为 Onion 做贡献
- [从源码构建](contributing/building.md) - 从源码构建编译器
- [发布](RELEASING.md) - 发布流程

<!-- en: bc9b663c75 -->
## 设计笔记

- [类型类](design/type-classes.md) - `trait`/`instance`、一致性与字典传递
- [泛型设计](GENERICS_DESIGN.md) - 基于类型擦除的泛型设计
- [质量标准](quality-bar.md) - 可度量的实用质量指标

<!-- en: 8aff2b2923 -->
## 项目历史

Onion 于 2005 年以 Java 起步。如今，编译器、工具、测试和构建都用 Onion 编写，编译器能编译自己的源码。运行时库也是用 Onion 写的。

1. **解析** - 手写的 Onion 解析器生成无类型的 AST。
2. **改写** - 规范化并变换 AST
3. **类型检查** - 类型推断、名称解析、重载解析，并构造带类型的 AST
4. **尾调用优化** - 把自递归转换为循环
5. **互递归优化** - 把 `@TailRecursive` 方法组转换为状态机
6. **代码生成** - 通过 ASM 从带类型的 AST 直接生成字节码
7. **契约检查** - 对生成的类运行抽样谓词等检查

<!-- en: dbec3506a8 -->
## 社区

- [GitHub 仓库](https://github.com/onion-lang/onion)
- [问题跟踪](https://github.com/onion-lang/onion/issues)
- [贡献指南](contributing/development.md)

<!-- en: 37b54a9e16 -->
## 许可证

Onion 是开源软件。详情见 [LICENSE](https://github.com/onion-lang/onion/blob/main/LICENSE)。

本软件包含由 [Apache 软件基金会](http://www.apache.org/)开发的软件。
