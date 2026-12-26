<!-- en: cd444f31cc -->
# 基本语法

本指南介绍 Onion 编程语言的基本语法元素。

<!-- en: 5adaacd267 -->
## 注释

注释的写法与 C 和 Java 相同：

```onion
// Single-line comment

/*
 * Multi-line comment
 * Spans multiple lines
 */
```

<!-- en: e68ef70099 -->
## 变量

<!-- en: cec8d298e8 -->
### 变量声明

变量用 `val`（不可变）或 `var`（可变）声明。局部声明如果有初始值，可以省略类型；否则要写明类型：

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val price: Double = 19.99
val isActive: Boolean = true
```

赋值只更新已有的变量，不会声明新变量。

<!-- en: 539baab165 -->
### 命名约定

- 变量名使用 camelCase：`firstName`、`totalCount`
- 类名使用 PascalCase：`Person`、`Calculator`
- 字段通过 `this.field` 访问

<!-- en: 0ecddfbb00 -->
## 基本类型

Onion 支持标准的 JVM 基本类型：

| 类型 | 说明 | 示例 |
|------|-------------|---------|
| `Int` | 32 位整数 | `42` |
| `Long` | 64 位整数 | `42L` |
| `Double` | 64 位浮点数 | `3.14` |
| `Float` | 32 位浮点数 | `3.14f` |
| `Boolean` | 真或假 | `true`, `false` |
| `Char` | 单个字符 | `'A'` |
| `Byte` | 8 位整数 | `127` |
| `Short` | 16 位整数 | `1000` |

<!-- en: 21c8d3ed4c -->
## 字面量

<!-- en: 8f0a5f2ffa -->
### 字符串字面量

```onion
val greeting: String = "Hello, World!"
val multiline: String = "Line 1\nLine 2\nLine 3"
val withQuotes: String = "She said \"Hello\""
```

<!-- en: f10f5ce3bc -->
### 数值字面量

```onion
val decimal: Int = 42
val hex: Int = 0xFF
val binary: Int = 0b1010
val octal: Int = 077
val longValue: Long = 100L
val byteValue: Byte = 5B
val shortValue: Short = 5S
val doubleValue: Double = 3.14
val floatValue: Float = 3.14f
val scientific: Double = 1.23e10
```

任何数值字面量都可以用下划线给数字分组：

```onion
val million = 1_000_000
val mask = 0xFF_FF
val flags = 0b1010_1010
val precise = 1_234.5
```

<!-- en: 19b7c161e6 -->
### 字符字面量

```onion
val letter: Char = 'A'
val newline: Char = '\n'
val tab: Char = '\t'
```

<!-- en: c9c81d809b -->
### 布尔字面量

```onion
val isTrue: Boolean = true
val isFalse: Boolean = false
```

<!-- en: 9b8083ba20 -->
### 空字面量

```onion
val nullable: String? = null   // null needs a nullable type (W0012 otherwise)
```

<!-- en: e844bf426f -->
## 运算符

<!-- en: d827676d34 -->
### 算术运算符

```onion
val a: Int = 10
val b: Int = 3

val sum: Int = a + b        // 13
val diff: Int = a - b       // 7
val product: Int = a * b    // 30
val quotient: Int = a / b   // 3
val remainder: Int = a % b  // 1
```

<!-- en: 179f176bec -->
### 比较运算符

```onion
val x: Int = 5
val y: Int = 10

x == y  // false (equal)
x != y  // true  (not equal)
x < y   // true  (less than)
x > y   // false (greater than)
x <= y  // true  (less than or equal)
x >= y  // false (greater than or equal)
```

<!-- en: 6da96c262f -->
### 逻辑运算符

```onion
val a: Boolean = true
val b: Boolean = false

a && b  // false (logical AND)
a || b  // true  (logical OR)
!a      // false (logical NOT)
```

<!-- en: 9f815a4008 -->
### 赋值运算符

```onion
var x: Int = 10

x = 20       // Simple assignment
x += 5       // Add and assign
x -= 3       // Subtract and assign
x *= 2       // Multiply and assign
```

<!-- en: 960869a9b6 -->
### 自增/自减

```onion
var count: Int = 0
count++      // 1
count--      // 0
```

<!-- en: 49522c30ca -->
### 类型转换运算符

`as` 关键字用于类型转换。要接着调用方法时，需要加括号：

```onion
val x: Double = 3.14
val y: Int = x as Int  // Cast to Int (3)

val random: Double = Math::random()
val randomInt: Int = (random * 100) as Int

// When chaining method calls, parentheses are required
val btn: Object = getButton()
val text: String = (btn as JButton).getText()
```

<!-- en: 2bbb3ae3c8 -->
### 列表追加运算符

`<<` 运算符向列表追加元素：

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "First"
list << "Second"
list << "Third"
```

对于 `StringBuilder`，`sb << "text"` 就是 `sb.append("text")`。

<!-- en: 370d505098 -->
## 列表与映射

列表写在方括号之间。大多数时候你用的就是它：标准库接收和返回的都是列表，从不使用数组。

```onion
val colors = ["red", "green", "blue"]
val scores = [95.5, 87.3, 91.0]
val empty: List[String] = []          // annotate when there is nothing to infer from
```

用 `[]` 读写元素，用 `.size` 取得大小：

```onion
val first = colors[0]      // "red"
val n = colors.size        // 3
```

映射字面量把键和值配成对：

```onion
val ages = ["alice": 30, "bob": 25]
val lookup = ages["alice"]            // 30
val nothing: Map[String, Int] = [:]   // the empty map
```

列表自带流水线操作，因此你几乎不需要索引：

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

完整内容见[集合](collections.md)。

<!-- en: 38e2caa951 -->
### 数组

数组是存在的，但只在一个地方需要它：与 Java 打交道。常见情形是 `main(args: String[])`、用于二进制 I/O 的 `byte[]`，以及可变参数。

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val length: Int = buffer.length   // .length, not .size — arrays are the Java type
```

想重新使用流水线操作时，`args.toList` 可以把数组变成列表。

<!-- en: 0c077656c3 -->
## 表达式

<!-- en: de218e72f2 -->
### 算术表达式

```onion
val result: Int = (10 + 5) * 2 - 3  // 27
val average: Double = (10 + 20 + 30) / 3.0
```

<!-- en: 3e077f50a5 -->
### 字符串拼接

```onion
val firstName: String = "Alice"
val lastName: String = "Smith"
val fullName: String = firstName + " " + lastName

val age: Int = 30
val message: String = "I am " + age + " years old"
```

<!-- en: 908c534a10 -->
### 方法调用

```onion
// Static method call
println("Hello")

// Instance method call
val text: String = "hello"
val upper: String = text.toUpperCase()
val len: Int = text.length
```

<!-- en: dc8be68e44 -->
### 创建对象

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
val array: String[] = new String[10]
val grid: Int[][] = new Int[2][3]    // 2 rows of 3
val rows: Int[][] = new Int[3][]     // 3 rows, each null until assigned
rows[0] = new Int[5]
```

<!-- en: 8f9ed94d94 -->
## 代码块的元素

<!-- en: 3696e3efff -->
### 代码块中的表达式

任何表达式都可以直接出现在代码块中：

```onion
println("Hello")
var x: Int = 10
x = x + 1
```

<!-- en: e3a0c4c627 -->
### 块表达式

代码块用花括号括起来：

```onion
{
  val temp: Int = 5
  println(temp)
  // temp is only visible in this block
}
```

<!-- en: e46e696e3c -->
## 作用域与可见性

<!-- en: 8b461c4c61 -->
### 局部变量

在方法或代码块中声明的变量只在该作用域内有效：

```onion
def method: void {
  val local: Int = 10
  // local is only visible here
}
```

<!-- en: f21919d478 -->
### 字段

字段用 `val` / `var` 声明，通过 `this.field` 访问：

```onion
class Example {
  var count: Int
  val name: String = "default"

  public:
    def increment: void {
      this.count = this.count + 1
    }
}
```

<!-- en: 372ecccc04 -->
### 访问修饰符

成员默认是私有的。用 `public:` 标记公有成员：

```onion
class Person {
  val ssn: String = "000-00-0000"  // Private by default

  public:
    val name: String = "Alice"  // Public

    def getName: String = this.name  // Public method
}
```

<!-- en: 2354489eaa -->
## 接口

接口声明没有方法体的方法签名。整个接口可以写在一行里，没有方法体的方法后面也可以在同一行接上结尾的 `}`：

```onion
interface Shape { def area(): Double }

class Circle extends Object conforms Shape {
  val r: Double
public:
  def this(r: Double) { this.r = r }
  override def area(): Double = 3.14 * this.r * this.r
}

val s: Shape = new Circle(2.0)
println(s.area())   // 12.56
```

<!-- en: e29c4f55b3 -->
## 模块系统

<!-- en: ad86c77e93 -->
### 导入语句

导入 Java 类，以便在 Onion 代码中使用：

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val map: HashMap[String, String] = new HashMap[String, String]()
val file: File = new File("data.txt")
```

<!-- en: ccc8759435 -->
### 全限定名

也可以不导入，直接使用全限定名：

```onion
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
```

<!-- en: c5077a3cc8 -->
## 下一步

- [变量与类型](variables-and-types.md) - 深入了解类型系统
- [控制流](control-flow.md) - 条件与循环
- [函数](functions.md) - 函数定义与 lambda
