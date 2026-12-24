<!-- en: e8ec7d6bd8 -->
# Lambda 表达式

在 Onion 中，lambda 表达式可以简洁地创建匿名函数。

<!-- en: db4ac7975e -->
## lambda 的语法

lambda 写作 `(parameters) -> body`，其中主体可以是表达式，也可以是语句块：

```onion
// Expression body
val double = (x: Int) -> x * 2

// Bare single parameter (type inferred from the expected function type)
val triple: Int -> Int = x -> x * 3

// Multiple parameters
val add = (a: Int, b: Int) -> a + b

// Block body for multiple statements
val greet: () -> String = () -> { println("Hello!"); return "done"; }
```

<!-- en: 495dc7635d -->
### 尾随 lambda

如果 lambda 是调用的最后一个实参，可以把它写成花括号块，跟在调用后面。参数写在花括号内的 `->` 之前；没有参数的 lambda 不需要箭头，块中最后一个表达式就是它的值。这适用于实例调用、静态调用和不带限定的调用，中间有没有实参列表都可以：

```onion
list.map { x -> x * 2 }
list.fold(0) { acc, x -> acc + x }
val f: Future[Int] = Future::async { compute() }
val g: Future[Int] = Future::async { -> compute() }   // same, with an explicit arrow
Timing::measure("step") { expensiveOperation() }
```

lambda 之前的参数如果有默认值，可以省略；它前面的实参也可以按名字传入：

```onion
def retry(times: Int, wait: Int = 100, body: () -> Int): Int = body()

retry(3) { 5 }               // retry(3, body = () -> 5)
retry(times = 3) { 5 }
```

能按书写顺序接受这些实参的重载优先。

如果参数是记录、`Map.Entry`、列表或数组，可以当场拆开。圆括号标出各个部分，`_` 忽略其中一个：

```onion
val prices = ["tea", "milk"].zip([300, 200])
println(prices.map { (name, yen) -> "#{name}: #{yen}" })       // [tea: 300, milk: 200]
println(prices.fold(0) { total, (_, yen) -> total + yen })     // 500
```

- `{ (a, b) -> ... }` 接受**一个**由两部分组成的值。`{ a, b -> ... }` 接受**两个**值，映射自身的方法就是这样传入的：`ages.filter { name, age -> age > 20 }`。
- 该用其中一种却用了另一种时是 E0101，提示会给出正确的写法。

在条件位置（`if`、`while` 和 `do ... while` 的条件，`foreach ... in` 的集合，`match` 的被匹配值，`for` 的头部），单独的 `{` 是语句块，所以 `if flag { ... }` 和 `foreach x in xs { ... }` 的含义不变。在那里只有带箭头的形式才是 lambda；要在条件中传入不带箭头的 lambda，请给调用加上圆括号：

```onion
if xs.any { x -> x > 0 } { println("positive") }   // arrow form: a lambda
if (once { 1 }) == 1 { println("one") }             // parenthesized: a lambda
if ready { println("go") }                          // block of the if
```

在实参列表内，或其他任何需要值的地方，花括号 lambda 必须带箭头。`{ -> body }` 在那里是没有参数的 lambda，所以接受两个 lambda 的调用仍可以都用花括号形式。没有箭头时，`{ "c" }` 是值为 `"c"` 的块，而不是 lambda：

```onion
opt.fold({ -> "none" }, { s -> s.toUpperCase() })
val h: () -> Int = { -> 7 }
twice({ "c" })     // E0005: the argument is the String "c"
```

<!-- en: 3046f6048b -->
## 类型推断

如果目标函数类型已知，可以省略参数类型：

```onion
val add: (Int, Int) -> Int = (x, y) -> { return x + y; }
```

如果 lambda 没有明确的函数类型，返回类型由主体推断：

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

没有目标函数类型时，必须明确写出参数类型。

无论其他实参写在哪个位置，Lambda 也会从它们那里得到自己的参数类型：

```onion
def check[T](test: T -> Boolean, make: () -> T): Boolean = test.call(make.call())
def chain[T, U](x: T, f: T -> U, g: U -> Boolean): Boolean = g.call(f.call(x))

check((n) -> n > 2) { 3 }                  // `make` gives an Int, so `n` is an Int
chain(3, (x) -> "n" + x) { s -> s.length() == 2 }   // `f` gives a String, so `s` is a String
```

实参仍然按书写顺序执行。

<!-- en: 9386a1368a -->
## 调用 lambda

函数值直接用函数调用的语法来调用：

```onion
val double = (x: Int) -> x * 2
println(double(21))   // 42
```

在底层，函数值是实现了 `onion.Function0` .. `onion.Function10` 的对象，唯一的方法是 `call`；`double(21)` 会编译成 `double.call(21)`。Java 代码用这个名字调用它。

任何是函数的值都用同样的方式调用，`(` 要写在同一行：

```onion
def adder(n: Int): Int -> Int = x -> x + n
val steps: List[Int -> Int] = [adder(1), adder(10)]

println(adder(1)(2))             // 3
println(steps[1](5))             // 15
println(((x: Int) -> x * x)(7))  // 49
```

保存函数的字段也是如此。同名的方法或扩展方法优先：

```onion
class Rule(val check: Int -> Boolean) { }

val even = new Rule(n -> n % 2 == 0)
println(even.check(4))           // true
```

<!-- en: dce76680e1 -->
## 函数类型

可以用箭头类型语法 `(A, B) -> R` 给 lambda 标注类型。只有一个参数时可以省略圆括号（`A -> R`）：

```onion
// Function with 0 parameters
val func0: () -> Int = () -> { return 42; }
val value: Int = func0()

// Function with 1 parameter
val func1: Int -> Int = (x: Int) -> { return x * 2; }
val doubled: Int = func1(10)

// Function with 2 parameters
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val sum: Int = func2(3, 7)
```

函数类型可以放在圆括号中。`(Int -> Int)` 就是 `Int -> Int`，写在 `as` 之后更易读：

```onion
val stored: Object = (x: Int) -> x * 2
val twice = stored as (Int -> Int)
println(twice(21))   // 42
```

<!-- en: bd66163707 -->
### 返回 void 的函数

对只有副作用的 lambda，返回类型可以写成 `void` 或 `Unit`。运行时它们被擦除为 `Object`，所以 lambda 的主体返回 `null`：

```onion
def repeat(n: Int, block: () -> Unit): void {
  for var i: Int = 0; i < n; i = i + 1 {
    block()
  }
}

repeat(3, () -> { println("tick") })
```

没有代码会使用这种 lambda 的值，所以最后的 `try`、`if` 或 `match` 的各个分支不需要共同的类型。方法返回 `void` 的 Java 接口也是如此：

```onion
repeat(1) { try { Integer::parseInt("x") } catch e: Exception { println("not a number") } }
```

如果结果会被使用，每个分支仍必须给出值（`E0000`）。

<!-- en: c9a26fadc8 -->
## 传递函数或方法

在需要函数的地方，写出它的名字就够了：

```onion
def twice(n: Int): Int = n * 2

println([1, 2].map(twice))        // [2, 4]
val f: Int -> Int = twice
[1, 2].forEach(println)
```

这个名字可以是本文件、其他文件或导入的库中的函数，可以是当前类的方法，也可以是你导入的静态方法。同名的变量优先。

对其他类的方法，写作 `Type::method`：

```onion
val nums = ["1", "2"].map(Json::parse)       // s -> Json::parse(s)
val names = [" a ", "b "].map(String::trim)  // (s: String) -> s.trim()
["x", "y"].forEach(IO::println)
val larger: (Int, Int) -> Int = Math::max
```

- 静态方法接受函数的实参。实例方法的第一个实参是它的接收者。
- 如果两种方法同名，选择静态方法。
- 作为调用的实参时，使用参数最少的重载。要用其他重载，请写 lambda。
- 静态字段，或不需要实参就返回值的函数，仍然是那个值。
- `val f = String::trim` 是 E0004，`val f = twice` 是 E0002，因为没有任何信息说明所指的是哪种函数类型。

<!-- en: 8a805bdc18 -->
## Java 函数式接口（SAM 转换）

lambda 可以转换为任何只有一个抽象方法的 Java 接口：

```onion
val r: Runnable = () -> println("ran")
new Thread(r).start()

val cmp: Comparator[Integer] = (a, b) -> (b as Int) - (a as Int)
Collections::sort(xs, cmp)

// Argument position works too
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 7d154db864 -->
### 基本类型的类型实参

Onion 在泛型接口层面对基本类型的类型实参装箱，所以 `Comparator[Int]` 在内部表示为 `Comparator[Integer]`。lambda 的参数仍可以写成基本类型：

```onion
import { java.util.Comparator }

val cmp: Comparator[Int] = (a: Int, b: Int) -> a - b
Collections::sort(xs, cmp)

// The same lambda can be written directly at argument position.
Collections::sort(xs, (a: Int, b: Int) -> a - b)
```

编译器会把基本类型的参数与装箱后的接口签名对应起来，并自动生成所需的桥接方法。返回基本类型时也是如此：

```onion
import { java.util.function.Supplier }

val s: Supplier[Int] = () -> 42
```

<!-- en: c2cb8346fe -->
## 闭包

lambda 可以捕获外围作用域中的变量：

<!-- en: c509e36649 -->
### 简单的闭包

```onion
val multiplier: Int = 10
val multiply: (Int) -> Int = (x: Int) -> { return x * multiplier; }

println(multiply(5))  // 50
```

<!-- en: 4b554d65fb -->
### 可变的闭包

闭包可以修改捕获的变量：

```onion
var count: Int = 0
val increment: () -> Int = () -> {
  count = count + 1
  return count;
}

println(increment())  // 1
println(increment())  // 2
println(increment())  // 3
```

<!-- en: 4521bfba4a -->
### 计数器工厂

```onion
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1
    return count;
  };
}

val counter1: () -> Int = makeCounter()
val counter2: () -> Int = makeCounter()

println(counter1())  // 1
println(counter1())  // 2
println(counter2())  // 1
println(counter1())  // 3
```

<!-- en: 3563a451d1 -->
## 高阶函数

接受 lambda 作为参数的函数：

<!-- en: 6310b98a8f -->
### 过滤函数

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def filter(items: List[String], predicate: (String) -> Boolean): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach item: String in items {
    if predicate(item) {
      result << item
    }
  }

  return result
}

val lines: List[String] = [
  "INFO: System started",
  "ERROR: Connection failed",
  "INFO: Processing data",
  "ERROR: Timeout"
]

val isError: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

val errors: List[String] = filter(lines, isError)
foreach error: String in errors {
  println(error)
}
// Output:
// ERROR: Connection failed
// ERROR: Timeout
```

<!-- en: f46926caa9 -->
### 映射函数

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def map(items: List[String], transform: (String) -> String): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach item: String in items {
    result << transform(item)
  }

  return result
}

val words: List[String] = ["hello", "world", "onion"]
val toUpper: (String) -> String = (s: String) -> { return s.toUpperCase(); }

val upper: List[String] = map(words, toUpper)
foreach word: String in upper {
  println(word)
}
// Output:
// HELLO
// WORLD
// ONION
```

<!-- en: a80322774b -->
### 归约函数

```onion
import { java.util.List; }

def reduce(items: List[Int], operation: (Int, Int) -> Int, initial: Int): Int {
  var accumulator: Int = initial

  foreach item: Int in items {
    accumulator = operation(accumulator, item)
  }

  return accumulator
}

val numbers: List[Int] = [1, 2, 3, 4, 5]
val sum: (Int, Int) -> Int = (acc: Int, n: Int) -> { return acc + n; }

val total: Int = reduce(numbers, sum, 0)
println(total)  // 15
```

<!-- en: f818a3ffba -->
## 实用示例

<!-- en: 8231e5035b -->
### 过滤行

```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

def filterFile(filename: String, predicate: (String) -> Boolean): void {
  val reader: BufferedReader = new BufferedReader(
    new FileReader(filename)
  )

  var line: String? = null
  while (line = reader.readLine()) != null {
    if predicate(line) {
      println(line)
    }
  }

  reader.close()
}

// Filter lines starting with ERROR
val errorFilter: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

filterFile("logfile.txt", errorFilter)
```

<!-- en: 840ee27c53 -->
### 自定义排序比较器

```onion
import {
  java.util.ArrayList;
  java.util.Collections;
  java.util.Comparator;
}

class LambdaComparator conforms Comparator[Object] {
  val compareFunc: (Object, Object) -> Int

  public:
    def this(func: (Object, Object) -> Int) {
      this.compareFunc = func
    }

    def compare(a: Object, b: Object): Int = compareFunc(a, b)
}

val list: ArrayList[String] = new ArrayList[String]()
list << "banana"
list << "apple"
list << "cherry"

val alphabetical: (Object, Object) -> Int = (a: Object, b: Object) -> {
  val s1: String = (a as String)
  val s2: String = (b as String)
  return s1.compareTo(s2);
}

val comparator: LambdaComparator = new LambdaComparator(alphabetical)
Collections::sort(list, comparator)

foreach item: Object in list {
  println((item as String))
}
// Output:
// apple
// banana
// cherry
```

<!-- en: fa8e633f5d -->
### 事件处理器

```onion
import {
  javax.swing.JButton;
  java.awt.event.ActionListener;
  java.awt.event.ActionEvent;
}

class LambdaActionListener conforms ActionListener {
  val handler: (ActionEvent) -> Int

  public:
    def this(h: (ActionEvent) -> Int) {
      this.handler = h
    }

    def actionPerformed(event: ActionEvent): void {
      handler(event)
    }
}

val button: JButton = new JButton("Click me")

val onClick: (ActionEvent) -> Int = (event: ActionEvent) -> {
  println("Button was clicked!")
  return 0
}

val listener: LambdaActionListener = new LambdaActionListener(onClick)
button.addActionListener(listener)
```

<!-- en: b570f1fa73 -->
## 使用 lambda 的最佳实践

<!-- en: 297e99483a -->
### 保持 lambda 简短

```onion
// Good: Simple, focused lambda
val isEven: (Int) -> Boolean = (n: Int) -> { return n % 2 == 0; }

// Bad: Complex lambda (use named function instead)
val complex: (Int) -> Int = (n: Int) -> {
  val temp: Int = n * 2
  val result: Int = temp + 10
  if result > 100 {
    return result / 2;
  } else {
    return result * 3;
  }
}
```

<!-- en: b37fd52d7f -->
### 使用有描述性的变量名

```onion
// Good
val filterErrors: (String) -> Boolean = (logLine: String) -> { return logLine.startsWith("ERROR"); }

// Bad
val f: (String) -> Boolean = (x: String) -> { return x.startsWith("ERROR"); }
```

<!-- en: fb012a786b -->
### 尽可能避免副作用

```onion
// Good: Pure function
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

// Less ideal: Side effect
var count: Int = 0
val incrementCounter: () -> Int = () -> {
  count = count + 1  // Modifies external state
  return count
}
```

<!-- en: 8968c2b685 -->
## 下一步

- [函数](functions.md) - 具名函数与方法
- [类与对象](classes-and-objects.md) - 面向对象编程
- [示例](../examples/functional.md) - 函数式编程的示例
