<!-- en: 6904097b73 -->
# 函数

Onion 中的函数用来封装可重用的代码。Onion 既支持具名函数（方法），也支持匿名函数（lambda）。

<!-- en: 9d24e45942 -->
## 函数定义

<!-- en: 2de40987e8 -->
### 基本函数

用 `def` 关键字定义函数：

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("Alice")
println(message)  // "Hello, Alice!"
```

<!-- en: dcbbbac98e -->
### 有多个参数的函数

```onion
def add(a: Int, b: Int): Int = a + b

val sum: Int = add(5, 3)
println(sum)  // 8
```

较长的参数列表可以换行：在 `(` 之后、`,` 之后，以及 `)` 之前。

```onion
def volume(
  width: Int,
  height: Int,
  depth: Int
): Int = width * height * depth

println(volume(2, 3, 4))  // 24
```

<!-- en: 00409adc3c -->
### 没有参数的函数

```onion
def getCurrentTime: String = "#{System::currentTimeMillis()}"

println(getCurrentTime())
```

<!-- en: 27000ce52e -->
### 没有返回值的函数

不返回值的函数，返回类型是 `void`：

```onion
def printMessage(msg: String): void {
  println("Message: " + msg)
}

printMessage("Hello")
```

<!-- en: adf6d2eb25 -->
### 参数默认值与命名参数

参数可以声明默认值；调用时可以省略这些参数，也可以按名字传参（顺序任意）。方法和构造函数都适用：

```onion
def greet(name: String, greeting: String = "Hello"): String {
  return greeting + ", " + name
}

greet("kota")                  // Hello, kota
greet("kota", "Yo")            // Yo, kota
greet(greeting = "Hi", name = "kota")
```

默认值在被调用的方法中求值，每次省略参数时都会求值。它可以使用：
- 在它之前声明的参数：`def range(from: Int, to: Int = from + 10)`
- 接收者的字段和方法，包括私有的：`def f(n: Int, m: Int = this.limit)`

默认值中用到自身或后面的参数，会报 `E0002`。

默认值属于编译时调用所解析到的方法，而不取决于对象在运行时的类：

```onion
class A {
public:
  def this {}
  def f(n: Int = 5): Int = n
}
class B extends A {
public:
  def this {}
  override def f(n: Int = 9): Int = n * 100
}

val b = new B()
val a: A = b
a.f()   // 500: A's default (5), then B's f
b.f()   // 900: B's default (9)
```

子类中的同名方法永远不会替换继承来的默认值。

<!-- en: 8d2888d715 -->
### 可变参数

末尾的 `Type...` 参数把多余的实参收集到数组中；直接传入数组也可以：

```onion
def join(parts: String...): String {
  var r = ""
  foreach p: String in parts { r = r + p }
  return r
}

join("a", "b", "c")   // "abc"
join(existingArray)   // array passes through
```

可变参数位置上的 lambda 会转换为元素类型，与其他位置相同：

```onion
def runAll(tasks: Runnable...): void {
  foreach t: Runnable in tasks { t.run() }
}

runAll(() -> println("first"), () -> println("second"))
```

<!-- en: 209b493212 -->
### 扩展方法

`extension` 块可以给已有的类型（包括 Java 类）添加方法，在调用处静态解析：

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}

println("hello".shout())   // HELLO!
```

块自己的类型参数写在关键字之后。它们在接收者类型和每个方法中都可用，调用时由接收者推断：

```onion
extension[K, V] Map[K, V] {
  def firstKey(): K? {
    foreach e in this.entrySet() { return e.getKey() }
    return null
  }
}

val ages: Map[String, Int] = ["ann": 31]
val name: String? = ages.firstKey()   // K is String
```

- 类型上界的写法与类相同：`extension[T extends Comparable[T]] List[T]`。
- 方法可以再添加自己的类型参数：`def pairWith[U](u: U): Map[T, U]`。
- `extension[T] List[T]` 与 `extension List[Int]` 同时存在时，对 `List[Int]` 的调用会产生歧义（E0006）；与 `extension List` 同时存在时也一样。
- 库的扩展随模块一起导入：`import { geo.text.* }`。项目的测试无需导入就能看到 `src/` 中的扩展，除非 `src/` 声明了模块。

下列扩展方法随 Onion 提供，无需导入。它们是用 Onion 编写的（`src/main/onion/onion/prelude/Prelude.on`）：

| 调用 | 结果 |
|---|---|
| `(0..<10).step(3)` | `[0, 3, 6, 9]`：区间中每隔 n 个取一个值 |
| `Map[K, V]` 上的 `m.toList` | `List[Map.Entry[K, V]]`，按映射的顺序 |
| `Int[]`、`Double[]` 等数组上的 `arr.toList` | `List[Int]`, `List[Double]`, ... |
| `Map[K, V]` 上的 `m.mapValues { ... }`、`m.filter { k, v -> ... }` 等 | 见[映射的方法](../reference/stdlib.md#map-methods) |
| `List[T]` 上的 `xs.groupBy { ... }`、`xs.countBy { ... }` | 从每个键到其元素或元素个数的 `Map` |
| `Set[T]` 上的 `a.union(b)`、`a.filter { ... }` 等 | 见[集的方法](../reference/stdlib.md#set-methods) |
| `Iterable[T]` 上的 `(1..5).map { ... }`、`it.foldl(0) { acc, x -> ... }` 等 | 见[Iterable 的方法](../reference/stdlib.md#iterable-methods) |

你自己定义的同名 `extension` 优先于它们。

<!-- en: 7473bfa133 -->
## 返回语句

<!-- en: 5500bc572e -->
### 显式返回

用 `return` 提前退出函数：

```onion
def max(a: Int, b: Int): Int {
  if a > b {
    return a
  }
  return b
}
```

<!-- en: a8303a19c0 -->
### 表达式函数体

简短的函数最好用 `=` 写成表达式函数体：

```onion
def square(x: Int): Int = x * x
```

<!-- en: 140bbbf7d8 -->
## 局部函数

写在方法或任意代码块中的 `def` 声明一个只有该代码块可见的函数：

```onion
def total(xs: List[Int]): Int {
  var sum = 0
  def add(x: Int): void { sum += x }
  def fact(k: Int): Int {
    if k <= 1 { return 1 }
    return k * fact(k - 1)
  }
  foreach x in xs { add(fact(x)) }
  return sum
}
```

- 它可以读取和修改周围的局部变量（如上面的 `sum`）。
- 它可以调用自己。从声明处到代码块结尾都可见。
- 紧挨着声明的函数可以按任意顺序互相调用（[示例](#local-functions-that-call-each-other)）。
- 在代码块内，它会遮蔽所有同名的函数和方法。传入它不能接受的实参是编译错误，不会再去尝试外层的函数。
- 它是一个函数值，因此可以传递：`val f: (Int) -> Int = fact`。
- 括号必须写，没有参数时也一样：`def now(): Long = ...`。
- 最后几个参数可以有默认值：`def log(text: String, level: Int = 1): void { ... }`。每次省略该参数的调用都会重新计算默认值。
- 实参按顺序给出，不能按名称给出。它不接受可变参数，也没有类型参数，但可以使用外层方法的类型参数。
- 返回位置上的自调用与方法中一样，会变成[循环](#tail-recursion)，不会让栈增长。

<!-- en: da65e290b9 -->
### 互相调用的局部函数

`sum` 调用在它之后声明的 `atom`：

```onion
def value(s: String): Int {
  var at = 0
  def sum(): Int {
    var n = atom()
    while at < s.length() && s[at] == '+' { at++; n += atom() }
    return n
  }
  def atom(): Int {
    if s[at] == '(' { at++; val n = sum(); at++; return n }
    at++
    return s[at - 1] - '0'
  }
  return sum()
}

println(value("1+(2+3)+4"))   // 10
```

这适用于紧挨着声明的函数。中间如果有别的语句，例如 `val`，这一组就结束了：上面的函数看不到下面的函数。

<!-- en: d0b7621d36 -->
## Lambda 表达式

<!-- en: f7478270b5 -->
### Lambda 语法

匿名函数使用 `(params) -> { body }` 语法。函数值的调用方式与普通函数相同，写作 `f(args)`：

```onion
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

val result: Int = double(5)  // 10
```

如果目标函数类型已知，可以省略参数类型：

```onion
val double: (Int) -> Int = (x) -> { return x * 2; }
```

没有给出明确的函数类型时，返回类型由推断得出：

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

<!-- en: 7fdd9b70b0 -->
### 有多个参数的 lambda

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val sum: Int = add(3, 7)  // 10
```

<!-- en: 334fecef6e -->
### 没有参数的 lambda

```onion
val sayHello: () -> String = () -> { println("Hello!"); return "done"; }

sayHello()
```

<!-- en: 07680e65a0 -->
### 调用自己的 lambda

具有函数类型的 `val` 可以在 lambda 里使用自己的名字：

```onion
val fact: (Int) -> Int = n -> if n <= 1 { 1 } else { n * fact(n - 1) }

println(fact(5))  // 120
```

必须写出类型。如果已经有一个可见的函数叫 `fact`，调用的就是那个函数。

<!-- en: 176abfa0c9 -->
## 闭包

Lambda 可以捕获外层作用域中的变量：

```onion
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1
    return count;
  };
}

val counter: () -> Int = makeCounter()
println(counter())  // 1
println(counter())  // 2
println(counter())  // 3
```

<!-- en: ff8688f098 -->
### 捕获循环变量

```onion
var i: Int = 0
val filter: (String) -> String = (line: String) -> {
  i = i + 1
  return line + " (line " + i + ")";
}

println(filter("First"))   // "First (line 1)"
println(filter("Second"))  // "Second (line 2)"
```

<!-- en: 57dfc6c85f -->
## 函数类型

可以使用 `Function0` 到 `Function10` 接口，也可以使用箭头类型语法 `(A, B) -> R`（只有一个参数时可以省略括号：`A -> R`）：

```onion
// Function with 1 parameter
val func1: Int -> Int = (x: Int) -> { return x * 2; }

// Function with 2 parameters
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

// Function with no parameters
val func0: () -> Int = () -> { return 42; }
```

数字表示参数的个数：
- `Function0` - 没有参数
- `Function1` - 一个参数
- `Function2` - 两个参数
- …… 直到 `Function10` - 十个参数

<!-- en: 4438d4847c -->
## 高阶函数

接受或返回其他函数的函数：

```onion
def applyTwice(f: (Int) -> Int, value: Int): Int {
  val temp: Int = f(value)
  return f(temp)
}

val increment: (Int) -> Int = (x: Int) -> { return x + 1; }
val result: Int = applyTwice(increment, 5)  // 7
```

<!-- en: 073e300c63 -->
## 递归函数

函数可以调用自己：

```onion
def factorial(n: Int): Int {
  if n <= 1 {
    return 1
  }
  return n * factorial(n - 1)
}

println(factorial(5))  // 120
```

<!-- en: b5735f3c4d -->
### 尾递归

**尾调用优化：**Onion 会自动把尾递归函数转换为循环，从而避免深层递归造成栈溢出。

用 `--verbose` 编译时，编译器会记录哪些方法做了尾递归优化。

尾递归函数可以处理很深的递归而不会栈溢出：

```onion
// Tail-recursive factorial with accumulator
def factorialTail(n: Int, acc: Int): Int {
  if (n <= 1) {
    return acc
  }
  return factorialTail(n - 1, n * acc)  // Tail call - optimized to loop
}

def factorial(n: Int): Int {
  return factorialTail(n, 1)
}

println(factorial(5))     // 120
println(factorial(1000))  // Works without stack overflow!
```

**什么是尾递归？**如果递归调用是返回之前的最后一个操作，它就处于“尾部位置”。编译器会自动识别这种模式，并把递归转换为高效的循环。

**好处：**
- 避免深层递归引发 `StackOverflowError`
- 栈空间占用恒定
- 性能与循环相当

**限制：**
- 直接的自递归会自动优化；互递归（两个或更多方法在尾部位置互相调用）*不会*自动识别
- 递归调用必须处于返回位置（调用之后没有其他操作）
- [局部函数](#local-functions)也会优化，[调用自己的 lambda](#lambda-that-calls-itself) 同样如此

<!-- en: 4bd7b91da8 -->
### 互递归

上面的自动识别不会发现互相尾调用的两个方法：每次调用的目标都是*另一个*方法，看上去从来不像“方法调用自己”。给这一组中的每个方法加上 `@TailRecursive` 即可启用优化；编译器会把它们合并成一个状态机方法，而不是循环：

```onion
class Parity {
private:
  @TailRecursive
  def isEven(n: Int): Boolean {
    if n == 0 { return true }
    return isOdd(n - 1)
  }

  @TailRecursive
  def isOdd(n: Int): Boolean {
    if n == 0 { return false }
    return isEven(n - 1)
  }
public:
  def check(n: Int): Boolean = isEven(n)
}

println(new Parity().check(100000))  // true, no stack overflow
```

只有当每个成员都是 `private`、返回类型和参数类型都相同，并且组内的每个尾调用都指向组内的另一个成员时，这一组才会被优化。加了注解但不满足这些要求并不是错误，只是注解不起作用；编译器会在编译时发出警告 `W0016` 提醒你，而不是等到最终出现 `StackOverflowError`。完整要求见[尾调用优化](../compiler/tail-call-optimization.md#mutual-recursion-with-tailrecursive)。

<!-- en: d80357b363 -->
## 方法重载

类中可以有多个同名但参数类型不同的方法：

```onion
class Calculator {
  public:
    def add(a: Int, b: Int): Int = a + b

    def add(a: Double, b: Double): Double = a + b

    def add(a: String, b: String): String = a + b
}

val calc: Calculator = new Calculator
println(calc.add(5, 3))           // 8
println(calc.add(2.5, 3.7))       // 6.2
println(calc.add("Hello", "!"))   // "Hello!"
```

<!-- en: 7fe1b3439e -->
## 静态方法

方法可以是静态的（属于类），而不属于实例：

```onion
class MathUtils {
  public:
    static def square(x: Int): Int = x * x

    static def cube(x: Int): Int = x * x * x
}

// Call static methods with ::
println(MathUtils::square(5))  // 25
println(MathUtils::cube(3))    // 27
```

<!-- en: 24c1feb7d8 -->
## 函数示例

<!-- en: 542dbb6421 -->
### 过滤函数

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def filterLines(lines: List[String], predicate: (String) -> Boolean): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach line: String in lines {
    if predicate(line) {
      result << line
    }
  }

  return result
}

val startsWithError: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

val lines: List[String] = ["INFO: OK", "ERROR: Failed", "ERROR: Timeout"]
val errors: List[String] = filterLines(lines, startsWithError)
```

<!-- en: 569c06a01e -->
### 映射函数

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def mapLines(lines: List[String], transform: (String) -> String): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach line: String in lines {
    result << transform(line)
  }

  return result
}

val toUpper: (String) -> String = (s: String) -> { return s.toUpperCase(); }

val lines: List[String] = ["hello", "world"]
val upper: List[String] = mapLines(lines, toUpper)
```

<!-- en: 0f443fd6dc -->
## 最佳实践

<!-- en: 4cdee96386 -->
### 单一职责

每个函数只做好一件事：

```onion
// Good: Each function has a single purpose
def readFile(path: String): String { ... }
def parseData(content: String): Data { ... }
def validateData(data: Data): Boolean { ... }

// Bad: Function does too much
def processFile(path: String): Boolean {
  // Reads, parses, validates, and saves
  ...
}
```

<!-- en: 44f668c5d2 -->
### 有描述性的名字

使用清楚、有描述性的函数名：

```onion
// Good
def calculateTotalPrice(items: Item[]): Double { ... }
def isValidEmail(email: String): Boolean { ... }

// Bad
def calc(arr: Item[]): Double { ... }
def check(s: String): Boolean { ... }
```

<!-- en: 65833d821b -->
### 保持函数简短

让函数尽量能在一屏内显示完：

```onion
def processOrder(order: Order): Boolean {
  if !validateOrder(order) {
    return false
  }

  if !chargePayment(order) {
    return false
  }

  if !shipOrder(order) {
    return false
  }

  true
}
```

<!-- en: ba2a621d7a -->
## 下一步

- [类与对象](classes-and-objects.md) - 类中的方法
- [Lambda 表达式](lambda-expressions.md) - 深入了解 lambda
- [示例](../examples/functional.md) - 函数式编程示例
