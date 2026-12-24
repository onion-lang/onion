<!-- en: 1b80019c20 -->
# 快速上手

本指南介绍 Onion 的核心功能，让你尽快用起来。

<!-- en: 60cd8713c2 -->
## 变量与类型

Onion 是静态类型语言。局部的 `val` / `var` 声明可以写类型标注；有初始值时也可以省略：

```onion
// Type annotation
val name: String = "Alice"
val age: Int = 30
val price: Double = 19.99

// Type inference (local only)
val count = 42         // Inferred as Int
var greeting = "Hello" // Inferred as String
```

<!-- en: a4f7c290de -->
## 控制流

<!-- en: f5f0d312b7 -->
### If-Else

```onion
val x: Int = 10

if x > 5 {
  println("x is greater than 5")
} else {
  println("x is 5 or less")
}
```

<!-- en: 5a5f1ae0bd -->
### While 循环

```onion
var i: Int = 0
while i < 5 {
  println(i)
  i = i + 1
}
```

<!-- en: 387dcc6b5a -->
### For 循环

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println("Count: " + i)
}
```

<!-- en: e8f96be3f1 -->
### Foreach 循环

```onion
val names: java.util.List[String] = ["Alice", "Bob", "Charlie"]
foreach name: String in names {
  println("Hello, " + name)
}
```

<!-- en: 8ad39685c3 -->
### Match（模式匹配）

```onion
val score: Int = 85

score match {
  case 90..100 =>
    println("Grade: A")
  case 80..<90 =>
    println("Grade: B")
  case 70..<80 =>
    println("Grade: C")
  case _ =>
    println("Grade: F")
}
```

<!-- en: 98c1a37df1 -->
## 函数

<!-- en: 5551b8c5bd -->
### 基本函数

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("World")
println(message)
```

<!-- en: ef684bfe77 -->
### Lambda 表达式

```onion
// Lambda syntax: (params) -> { body }
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val result: Int = add(5, 3)  // 8
println(result)
```

<!-- en: 6700d53fb5 -->
### 多个参数的函数

```onion
def multiply(a: Int, b: Int): Int = a * b

println(multiply(6, 7))  // 42
```

<!-- en: 6985cd4223 -->
## 列表与映射

```onion
val colors = ["red", "green", "blue"]
val ages = ["alice": 30, "bob": 25]

println(colors[0])        // "red"
println(colors.size)      // 3
println(ages["alice"])    // 30

foreach color: String in colors {
  println(color)
}
```

流水线方法是内置的，所以很少需要下标：

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

标准库接受并返回列表。数组用于和 Java 打交道——`main(args: String[])`、`byte[]`——列表用 `.size` 的地方，数组用 `.length`。

<!-- en: 42b1456afd -->
## 类与对象

<!-- en: 68d284783b -->
### 基本的类

```onion
class Person {
  val name: String
  var age: Int

  public:
    def this(n: String, a: Int) {
      this.name = n
      this.age = a
    }

    def greet: String = "Hello, I'm " + this.name
}

val person: Person = new Person("Alice", 30)
println(person.greet)
```

要点：
- 通过 `this.field` 访问字段
- 成员默认是私有的
- 用 `public:` 标记公开成员
- `def this` 声明构造函数

<!-- en: 7f72ddf620 -->
### 继承

```onion
interface Logger {
  def log(message: String): void
  def count(): Int
}

class BasicLogger conforms Logger {
  var n: Int

  public:
    def this { this.n = 0 }
    def log(message: String): void {
      this.n = this.n + 1
      println(message)
    }
    def count(): Int = n
}

// `forward` auto-implements the Logger interface by delegating to `delegate`.
class PrefixLogger conforms Logger {
  forward val delegate: Logger

  public:
    def this(delegate: Logger) {
      this.delegate = delegate
    }
}
```

语法：
- `class Child extends Parent` - 继承一个类
- `class Impl conforms Interface` - 实现一个接口
- `class Multi extends Parent conforms Interface` - 两者兼有
- `forward val m: Interface` - 委托给 `m`，自动实现 `Interface`

<!-- en: b5ca04976f -->
## 与 Java 互操作

Onion 可以无缝使用 Java 库：

```onion
import {
  java.io.File;
  javax.swing.JFrame;
  javax.swing.JButton;
}

val frame: JFrame = new JFrame("My Window")
frame.setSize(400, 300)
frame.setVisible(true)

val file: File = new File("data.txt")
if file.exists {
  println("File exists!")
}
```

<!-- en: a67cc138b0 -->
### 常用的 Java 类

```onion
// Math operations
val random: Double = Math::random()
val sqrt: Double = Math::sqrt(16.0)

// String operations
val upper: String = "hello".toUpperCase()
val length: Int = "hello".length

// Parsing
val num: Int = JInteger::parseInt("42")
```

<!-- en: d45c27e5f4 -->
## 异常处理

```onion
try {
  val value: Int = JInteger::parseInt("not a number")
  println(value)
} catch e: NumberFormatException {
  println("Invalid number format: " + e.getMessage)
}
```

<!-- en: 7d8adcd05c -->
## 类型转换

用 `as` 关键字转换类型。后面接着调用方法时，要加括号：

```onion
val random: Double = Math::random()
val randomInt: Int = (random * 100) as Int

val obj: Object = "Hello"
val str: String = obj as String

// When chaining method calls, parentheses are required
val btn: Object = getButton()
val text: String = (btn as JButton).getText()
```

<!-- en: c3a530ad0a -->
## 模块系统

```onion
// Import Java classes
import {
  java.util.ArrayList;
  java.util.HashMap;
  java.io.File;
}

// Use fully qualified names without import
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
```

<!-- en: c148b716b0 -->
## Shape——读取杂乱的数据

这是 Onion 与上述语言不同的地方。`shape` 子句描述文本与记录如何对应，两个方向都来自这一份描述：

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
  shape doc  = json
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::text().parse(Pt::text().print(p)).get() == p
}
```

读取会返回一个 `Outcome`——要么是一个值，要么是得不到值的**全部**原因：

```onion
val o = Pt::text().parse("3,x")
if o.isOk() { println(o.get().x()) }
else        { println(o.describe()) }
// <input>:1: : expected match of /(-?\d+),(-?\d+)/, found 3,x
```

失败的结果知道自己来自哪里、期待的是什么。这两点 `null` 都无法告诉你。

读取多行时，失败的行会保留下来，而不是被丢掉：

```onion
val each = file"points.txt".eachLine(Pt::text())
println(Outcome::values(each).size + " read, " + Outcome::defects(each).size + " not")
```

上面的 `ensures result` 不是注释。编译器会在构建时用样本值运行 `roundtrip`，结果为假就是编译错误。参见 [Shape 指南](../guide/shapes.md)。

<!-- en: 3985b147e9 -->
## 下一步

- [Shape](../guide/shapes.md) - 与众不同的部分：边界、`Outcome` 和可逆性
- [语言指南](../guide/overview.md) - 深入了解语言功能
- [示例](../examples/overview.md) - 更完整的示例程序
- [工具参考](../tools/compiler.md) - 了解编译器选项
