<!-- en: cc47cf2bc1 -->
# 语言概览

**从脚本成长为程序。** Onion 是一门运行在 JVM 上、可以直接调用 Java 的静态类型语言。

如果你写过 Java、Kotlin 或 Scala，本页大部分内容都会很熟悉：类、接口、泛型、lambda 都和你预期的一样。本页会快速带过这些内容，好让你尽早看到不同之处。

<!-- en: a4292f086d -->
## Onion 适合做什么

Onion 适合那些从小处起步、将来可能变大的程序。无论程序多大，语言都是同一门：

| 阶段 | 你要做的 | 你得到的 |
|---|---|---|
| 脚本 | `onion report.on` | 一个经过类型检查的文件；带类型的 `main` 自动提供命令行选项和 `--help` |
| 项目 | `onion init`, `onion test`, `onion add` | 多个文件、测试、Maven 库 |
| 发布 | `onion package` | 一个只需 Java 即可运行的 jar |

第一个阶段见[脚本编程](scripting.md)，另外两个阶段见[项目命令行](../tools/project-cli.md)。

<!-- en: 161115a6e2 -->
## 读取外部数据

脚本和服务都要从外部读取文本。大多数语言在边界处只交给你一个 `String`（一行日志、一段 JSON、一个命令行参数），剩下的就靠你自己了。Onion 让你把这个边界描述一次，然后由这一份描述推导出读取、写出、错误报告和命令行界面。

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}

val each = file"access.log".eachLine(Access::common())
val rows = Outcome::values(each)      // the lines that read
val bad  = Outcome::defects(each)     // the ones that didn't, with line numbers
```

一份一千行的日志里有五行损坏，你会得到 995 行数据，**以及**那五行读不出来的内容。大多数工具只给你 995 行，完全不提另外五行的存在。

这个思路在 [Shape](shapes.md) 中介绍。下面讲的都是语言的常规部分。

<!-- en: acae06ca32 -->
## 设计目标

1. **大小程序同一门语言** - 脚本无需重写就能变成项目
2. **静态类型安全** - 在编译时发现错误，同时保持简洁
3. **诚实的边界** - 读取外部数据失败时，得到的是一个说明位置和原因的值
4. **与 Java 互操作** - 无需包装即可使用任何 Java 库
5. **构建时检查** - 标有 `ensures result` 的谓词会在编译期间运行
6. **JVM 性能** - 成熟的运行时，无需另外安装虚拟机

<!-- en: 151398199e -->
## 语言特性

<!-- en: aafcba754a -->
### 静态类型

每个变量和表达式的类型在编译时都是已知的：

```onion
val name = "Alice"          // inferred as String
val age: Int = 30
val scores = [95, 87, 91]   // inferred as List[Int]
```

类型系统包括：
- 基本类型：`Int`、`Long`、`Double`、`Float`、`Boolean`、`Byte`、`Short`、`Char`
- 引用类型：类和接口
- 数组类型：`Type[]`
- 空类型：对 `null` 值的专门处理
- 底类型：`Nothing`，用于永不返回的表达式

<!-- en: 1c93b55d80 -->
### 面向对象

Onion 完整支持面向对象编程：

```onion
class Animal {
  val name: String

  public:
    def this(n: String) {
      this.name = n
    }

    def speak: String {
      return "Some sound"
    }
}

class Dog(n: String) extends Animal(n) {
  public:
    def speak: String {
      return "Woof!"
    }
}
```

特性：
- **类** - 封装数据和行为
- **继承** - 类单继承，接口可实现多个
- **多态** - 方法的重写和重载
- **访问控制** - 公有/私有可见性
- **接口** - 抽象的契约

<!-- en: 9a23d6d805 -->
### 函数式特性

Onion 以面向对象为主，同时也包含函数式编程的特性：

```onion
// Lambda expressions
val filter: (Int) -> Boolean = (x: Int) -> { return x > 10; }

// Closures
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1;
    return count;
  };
}

val counter: () -> Int = makeCounter()
println(counter())  // 1
println(counter())  // 2
```

特性：
- **Lambda 表达式** - 用 `(params) -> { body }` 语法书写的匿名函数
- **闭包** - 能捕获外层作用域变量的函数
- **一等函数** - 函数通过 `Function0` 到 `Function10` 接口作为值使用

<!-- en: cfb1f49d72 -->
### 以 JVM 为目标

Onion 直接编译为 JVM 字节码：

- 编译出的 `.class` 文件就是标准的 JVM 类
- 可以和 Java 类一起打包进 JAR
- 继承 JVM 的性能特点
- 可以使用整个 Java 生态系统

<!-- en: fe13ae686a -->
### 与 Java 互操作

可以直接、无缝地使用 Java：

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
  javax.swing.JFrame;
}

val list: ArrayList[String] = new ArrayList[String]()
val map: HashMap[String, String] = new HashMap[String, String]()
val window: JFrame = new JFrame("Title")
```

要点：
- 用 `import { }` 导入 Java 类
- 用 `new` 创建 Java 对象
- 像平常一样调用 Java 方法
- 实现 Java 接口
- 继承 Java 类
- 用 `::` 访问静态方法

<!-- en: 497e26b67d -->
## 编译模型

Onion 编译器采用多阶段架构：

```
Source Code (.on)
    ↓
[Parsing] - Tokens and grammar → Untyped AST
    ↓
[Rewriting] - Normalization → Transformed AST
    ↓
[Type Checking] - Type inference & validation → Typed AST
    ↓
[Code Generation] - ASM bytecode generation → .class files
```

<!-- en: 85c0c2ea0f -->
### 编译方式

1. **文件编译**（`onionc`）- 生成 `.class` 文件
2. **脚本执行**（`onion`）- 编译到内存并立即运行
3. **交互式 REPL**（`onion repl`）- 以交互方式求值表达式

<!-- en: 05a2f2643c -->
## 语法要点

<!-- en: 9ef152a93b -->
### 用 `val` / `var` 声明字段

用 `val`（不可变）或 `var`（可变）声明字段，并通过 `this.field` 访问：

```onion
class Counter {
  var count: Int

  public:
    def increment: void {
      this.count = this.count + 1
    }
}
```

<!-- en: 70c2006c7e -->
### 用 `:` 标注类型

类型写在冒号之后。局部声明如果有初始值，可以省略类型：

```onion
val variable: Type = value
val inferred = value
def method(param: Type): ReturnType { }
```

<!-- en: a903e9c544 -->
### 用 `::` 访问静态成员

静态方法和静态字段使用 `::`：

```onion
println("Hello")
Math::random()
System::out.println("Java style")
```

默认的静态导入让一部分类成员不写 `::` 也能使用（例如来自 `onion.IO` 的 `println("Hello")`）。这个默认集合有意保持很小：只有纯粹的辅助函数，外加 `onion.IO` 这一个控制台例外。这样，有副作用的代码行一眼就能看出来：`Files::readText`、`Http::get`、`DateTime::now` 和 `System::exit` 必须写全限定形式，或者用 `import { onion.Files::* }`（整个类）或 `import { java.lang.System::exit }`（单个成员）显式导入。完整列表在 `src/main/resources/onion/default-static-imports.txt` 中。

<!-- en: 96a9e816ba -->
### 用 `as` 转换类型

类型转换表达式使用 `as` 运算符：

```onion
val x: Double = 3.14
val y: Int = (x as Int)  // Cast to Int

val obj: Object = "string"
val str: String = (obj as String)  // Cast to String
```

<!-- en: 21722a4357 -->
### 用 `match` 进行模式匹配

类似 switch 的模式匹配：

```onion
value match {
  case 1 | 2 | 3 =>
    println("Small")
  case 4 | 5 | 6 =>
    println("Medium")
  case _ =>
    println("Large")
}
```

<!-- en: 52ac9e56ee -->
## 与 Java 有什么不同？

| 特性 | Java | Onion |
|---------|------|-------|
| 字段声明 | `Type field` | `val/var field: Type` |
| 变量声明 | `Type variable` | `val/var variable[: Type] = value` |
| 静态访问 | `Class.method()` | `Class::method()` |
| 类型转换 | `(Type) value` | `value as Type` |
| Lambda 语法 | `(x) -> x + 1` | `x -> x + 1` |
| 模式匹配 | `switch`（Java 14+） | `match` |
| 向列表追加 | `list.add(x)` | `list << x` |

<!-- en: f479f095ff -->
## 当前的限制

1. **健壮性** - 编译器通过变异模糊测试、崩溃复现语料库和代码生成正确性测试来守住“不崩溃、不误编译”的底线；如果你确实遇到崩溃或误编译，请提交一个最小复现示例
2. **泛型擦除** - 运行时没有类型参数信息；类型实参是不变的（没有型变，也没有通配符）
3. **尾调用优化** - 覆盖直接自递归和互递归，不覆盖一般的续体传递风格
4. **诊断信息** - 有些错误在流水线中报告得比理想情况晚

`run/` 目录中的示例都经过验证，可以编译并正确运行。

<!-- en: 09b2a7b422 -->
## 下一步

- [基本语法](basic-syntax.md) - 学习基础知识
- [类与对象](classes-and-objects.md) - 面向对象编程
- [与 Java 互操作](java-interop.md) - 使用 Java 库
