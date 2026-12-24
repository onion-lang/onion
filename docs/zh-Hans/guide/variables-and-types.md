<!-- en: 81688c829f -->
# 变量与类型

Onion 是静态类型语言，也就是说，每个变量的类型都在编译时确定。

<!-- en: a8bc8d5ab9 -->
## 类型标注

局部和顶层的 `val` / `var` 声明如果有初始值，可以省略类型。类的字段只有在值本身写明了类型时才能省略，例如 `new T(...)` 或字面量。没有初始值的声明必须写类型：

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val height: Double = 5.8
```

<!-- en: 81438b58a8 -->
## 类型系统

<!-- en: 6833dbbb5d -->
### 基本类型

Onion 支持 JVM 的全部基本类型：

```onion
val byteVal: Byte = 127
val shortVal: Short = 32767
val intVal: Int = 2147483647
val longVal: Long = 9223372036854775807L
val floatVal: Float = 3.14f
val doubleVal: Double = 3.14159
val charVal: Char = 'A'
val boolVal: Boolean = true
```

<!-- en: 54d1c6256f -->
### 引用类型

<!-- en: b952a1cbbd -->
#### 字符串类型

```onion
val message: String = "Hello, World!"
val empty: String = ""
val multiline: String = "Line 1\nLine 2"
```

<!-- en: fcd6f4e79d -->
#### 类类型

任何 Java 或 Onion 的类都可以用作类型：

```onion
import {
  java.util.ArrayList;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val file: File = new File("data.txt")
```

<!-- en: f70bc322ae -->
#### 接口类型

```onion
import {
  java.util.List;
  java.util.ArrayList;
}

val list: List[String] = new ArrayList[String]()  // Interface type
```

<!-- en: 24f58be676 -->
### 列表与映射类型

最常用的是 `List[T]` 和 `Map[K, V]`。两者都有字面量写法，所以你几乎不必写出类型：

```onion
val names = ["ann", "bo"]              // List[String], inferred
val ages  = ["ann": 30, "bo": 25]      // Map[String, Int], inferred

val empty: List[String] = []           // annotate when there is nothing to infer from
val blank: Map[String, Int] = [:]
```

标准库接收和返回的都是列表，因此在程序中流动的就是这些类型。

<!-- en: f0536133f2 -->
### 数组类型

数组用 `Type[]` 声明，主要用于与 Java 打交道：`main(args: String[])`、用于二进制 I/O 的 `byte[]`，以及可变参数：

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val n = buffer.length     // .length for an array, .size for a list
```

想重新使用流水线操作时，用 `args.toList` 把数组转换成列表。

<!-- en: ca815a5208 -->
### 空类型与可空类型

`null` 字面量可以赋给引用类型。为了更好地避免空值问题，请使用可空类型（`T?`）：

```onion
// Traditional (allows null implicitly)
val maybeString: String = null
val maybeObject: Object = null

// Recommended: Explicit nullable types
val safeName: String? = null        // Clearly nullable
val definite: String = "hello"      // Cannot be null
val upper: Object? = safeName?.toUpperCase()  // Safe call
```

可空类型和安全调用运算符（`?.`）的详细说明见[空安全](null-safety.md)。

<!-- en: 7dba8e4c01 -->
### 底类型（Nothing）

`Nothing` 是所有类型的子类型，用于永不返回的表达式，例如 `return`、`throw`、`break` 和 `continue`。

<!-- en: 9fe479f218 -->
## 类型转换

<!-- en: 7a55f9b963 -->
### 使用 `as` 运算符

用 `as` 转换运算符在类型之间转换：

```onion
// Numeric casting
val x: Double = 3.14
val y: Int = (x as Int)  // 3

// Object casting
val obj: Object = "Hello"
val str: String = (obj as String)

// Random number to Int
val random: Int = (Math::random() * 100) as Int
```

<!-- en: 4e39a8e450 -->
### 自动拓宽

较小的数值类型会自动拓宽为较大的类型：

```onion
val i: Int = 42
val l: Long = i  // Int → Long (automatic)
val d: Double = l  // Long → Double (automatic)
```

<!-- en: 328f1e44ee -->
### 显式收窄

收窄转换必须显式写出：

```onion
val d: Double = 3.14
val i: Int = (d as Int)  // Must use an explicit cast
```

<!-- en: df1b6d5baa -->
## 类型兼容性

<!-- en: d5897ab911 -->
### 赋值兼容性

满足以下条件之一时，值可以赋给变量：

1. 类型完全相同
2. 值的类型是变量类型的子类型
3. 适用自动拓宽（基本类型）

```onion
import { java.util.ArrayList; java.util.List; }

// Same type
val s1: String = "Hello"
val s2: String = s1  // OK

// Subtype
val arrayList: ArrayList[String] = new ArrayList[String]()
val list: List[String] = arrayList  // OK (ArrayList implements List)

// Widening
val i: Int = 42
val l: Long = i  // OK (Int → Long)
```

<!-- en: af0a3486c8 -->
## 变量的作用域

<!-- en: 73b57e1291 -->
### 局部变量

在方法或代码块中声明的变量：

```onion
def method: void {
  val local: Int = 10
  if true {
    val nested: Int = 20
    println(local)   // OK
    println(nested)  // OK
  }
  // println(nested)  // ERROR: nested not in scope
}
```

<!-- en: a39d4e674d -->
### 字段

用 `val` / `var` 声明字段，并通过 `this.field` 访问：

```onion
class Counter {
  var count: Int

  public:
    def this {
      this.count = 0  // Initialize member
    }

    def increment: void {
      this.count = this.count + 1  // Access member
    }

    def getCount: Int = this.count  // Return member value
}
```

<!-- en: 5f7e91f0c4 -->
### 静态变量

静态成员属于类，而不属于实例：

```onion
class MathUtils {
  public:
    static val PI: Double = 3.14159

    static def square(x: Double): Double = x * x
}

// Access static members
val pi: Double = MathUtils::PI
val result: Double = MathUtils::square(5.0)
```

<!-- en: aa5fc1d117 -->
### 多个文件中的顶层值

项目中的文件可以按名字互相使用顶层的 `val` 和 `var`，就像使用函数一样：

```onion
// src/config.on
val names = ["a", "b"]
def size(): Int = names.size
```

```onion
// src/main.on
println(names[0])   // a
println(size())     // 2
```

- **被运行的文件**会在执行其他语句的过程中，按顺序给它的值赋值。
- **其他文件**会一次性给出自己所有的值，时机是在读取其中某个值的函数、方法或类即将被使用之前。它们的其他语句不会运行，`args` 在那里是空的。
- 文件自己的名字优先。另外两个文件都声明了的名字会报 E0002。
- `src/` 中的其他文件可以给 `var` 赋值，`tests/` 中的测试只能读取它。
- 如果不同文件中的两个值互相需要对方的类型，就写明其中一个的类型：`val limit: Int = ...`。

已编译的库中的函数和值随它的模块一起导入。它的 `var` 是只读的：

```onion
import { geo.* }          // the library has `module geo`

println(area(3, 2))       // a top-level function of geo
println(names.size)       // a top-level value of geo
```

- 项目自己的名字优先，静态导入也优先。`max(1, 2)` 仍然是每个文件都会导入的 `Math::max`；要用库里的那个，请写 `geoMain::max(1, 2)`。
- 两个已导入的库都有的名字会找不到。请写出它所在的类：`geo.on` 中的 `area` 写作 `geoMain::area(3, 2)`。
- `internal def` 让函数只在自己的模块内可见。

<!-- en: 16601c5aae -->
## 类型推断

Onion 根据初始值推断局部和顶层 `val` / `var` 的类型。类的字段需要写明类型，除非值本身写明了类型，例如 `new T(...)` 或字面量：

```onion
// With explicit type
val name: String = "Alice"

// Inferred from the initializer
val age = 30         // Int
var greeting = "Hi"  // String
```

<!-- en: debba09019 -->
## 解构声明

`val (a, b) = expr` 按位置把名字绑定到记录的各个组成部分（`Map.Entry` 则通过 getKey/getValue）。用 `var` 时，这些绑定是可变的。初始值只求值一次；数量不符是编译错误。

```onion
record Point(x: Int, y: Int)

val (a, b) = new Point(1, 2)   // a = 1, b = 2
var (mx, my) = new Point(7, 8)
mx = mx + 1
```

`List` 和数组按索引拆开。如果元素比名字少，就会抛出异常：

```onion
val (key, value) = "name=Alice".split("=", 2)   // key = "name", value = "Alice"
```

`_` 用来忽略一个值，可以使用任意多次：`val (_, _, year) = date.split("/")`。`foreach`（[控制流](control-flow.md)）和[尾随 lambda](lambda-expressions.md#trailing-lambdas) 也可以用同样的方式拆开一个值。

<!-- en: 770dc7d410 -->
## 泛型类型（Java 泛型）

使用 Java 泛型类型时，用 `[]` 指定类型参数：

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
}

val list: ArrayList[String] = new ArrayList[String]
val map: HashMap[String, Int] = new HashMap[String, Int]
```

<!-- en: b3a86918f8 -->
### 以基本类型作为类型实参

类型实参可以是基本类型（例如 `Int`）。Onion 采用 JVM 的类型擦除，因此基本类型的实参会在调用边界处装箱/拆箱：

```onion
val list: ArrayList[Int] = new ArrayList[Int]
list.add(1)
val x: Int = list.get(0)
```

<!-- en: 87b300482b -->
### 类型实参的不变性

类型实参是**不变的**：即使 `Dog` 是 `Animal` 的子类型，`Box[Dog]` 也*不能*赋给 `Box[Animal]`。这可以防止堆污染（否则通过 `Box[Animal]` 就能存入不是 `Dog` 的对象）。只有类型实参完全相同才兼容：

```onion
class Animal { public: def this {} }
class Dog extends Animal { public: def this {} }

class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}

val bd: Box[Dog] = new Box(new Dog())
val same: Box[Dog] = bd        // OK: identical parameterization
// val wide: Box[Animal] = bd  // ERROR E0000: Box[Dog] is not a Box[Animal]
```

不变性针对的是类型*实参*；泛型类本身仍然遵循普通的子类型关系（例如 `ArrayList[String]` 是一种 `List[String]`）。

<!-- en: 7cf480db6d -->
## 函数类型

函数由 `Function0` 到 `Function10` 接口表示：

```onion
val func: (Int) -> Int = (x: Int) -> { return x * 2; }
val result: Int = func(5)  // 10
```

目标函数类型已知时，lambda 的参数可以省略类型。如果没有给出明确的函数类型，返回类型由函数体推断。

- `Function0` - 没有参数
- `Function1` - 一个参数
- `Function2` - 两个参数
- …… 直到 `Function10`

<!-- en: 13405cb5bd -->
## 下一步

- [空安全](null-safety.md) - 可空类型与安全调用运算符
- [控制流](control-flow.md) - if、while、for、match
- [函数](functions.md) - 函数定义与 lambda
- [类与对象](classes-and-objects.md) - 面向对象编程
