<!-- en: 91544410c9 -->
# 控制流

Onion 提供了多种控制流结构，用于条件判断、循环和模式匹配。

<!-- en: f00e805083 -->
## 条件语句

<!-- en: 4fad95e061 -->
### 控制流也是表达式

控制流的各种形式都是表达式。代码块的值是最后一个表达式的值，`return`/`throw`/`break`/`continue` 的类型是底类型（它们从不产生值）。循环的值是 `void`。

```onion
val label: String = if age >= 18 { "Adult" } else { "Minor" }

val word: String = {
  val base = "a"
  base + "!"
}
```

<!-- en: 4f3f76b076 -->
### if-else

基本的条件执行：

```onion
val age: Int = 18

if age >= 18 {
  println("Adult")
} else {
  println("Minor")
}
```

<!-- en: 6ebcea8014 -->
### if-else if-else

多个条件：

```onion
val score: Int = 85

if score >= 90 {
  println("Grade: A")
} else if score >= 80 {
  println("Grade: B")
} else if score >= 70 {
  println("Grade: C")
} else if score >= 60 {
  println("Grade: D")
} else {
  println("Grade: F")
}
```

<!-- en: f8ea4708df -->
### 在条件中赋值

可以在一个表达式里同时赋值和判断：

```onion
import {
  java.io.BufferedReader;
  java.io.InputStreamReader;
}

val reader: BufferedReader = new BufferedReader(
  new InputStreamReader(System::in)
)

var line: String? = null
while (line = reader.readLine()) != null {
  println("Read: " + line)
}
```

<!-- en: 98a40227ba -->
## 循环

<!-- en: 5247c5dcb1 -->
### while 循环

条件为真时反复执行：

```onion
var count: Int = 0
while count < 5 {
  println("Count: " + count)
  count = count + 1
}
```

输出：
```
Count: 0
Count: 1
Count: 2
Count: 3
Count: 4
```

<!-- en: 72fb5a5fe9 -->
### for 循环

传统的 C 风格 for 循环：

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println(i)
}
```

语法：`for init; condition; update { body }`

<!-- en: d4e41addba -->
### do-while 循环

至少执行一次循环体，之后再检查条件。`continue` 跳到条件检查，`break` 退出循环：

```onion
var i = 0
do {
  i = i + 1
} while i < 3
```

<!-- en: aa9b70dd48 -->
### foreach 循环

遍历列表、数组、字符串中的字符，或任何带有 `iterator()` 的对象：

```onion
val fruits = ["apple", "banana", "cherry"]

foreach fruit: String in fruits {
  println("Fruit: " + fruit)
}
```

用于集合：

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "First"
list << "Second"
list << "Third"

foreach item: Object in list {
  println((item as String))
}
```

区间在遍历时不会创建数组（`a..b` 包含终点，`a..<b` 不包含终点），映射则可以拆成键值对：

```onion
foreach i: Int in 0..<5 { println("" + i) }     // 0 1 2 3 4

val ages = ["alice": 30, "bob": 25]
foreach (name, age) in ages {
  println(name + " is " + age)
}
```

日期、`Long` 和字符也有区间，`in` 则询问一个值是否在区间之内：

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 2026-01-31, 2026-02-01
foreach c in 'a'..'e' { print(c) }                       // abcde
println(0.5 in 0.0..<1.0)                                // true
```

其他元素如果是记录、映射条目、列表或数组，也可以拆开：

```onion
record Point(x: Int, y: Int, z: Int)
foreach (x, y, z) in [new Point(1, 2, 3)] { println(x + y + z) }   // 6
foreach (key, value) in ["a=1", "b=2"].map { s -> s.split("=") } { println(key) }
```

<!-- en: 7de67cf867 -->
## 模式匹配

<!-- en: 788164a69b -->
### match

类似 switch 的模式匹配，每个分支可以有多个值：

```onion
val day: Int = 3

day match {
  case 1 =>
    println("Monday")
  case 2 =>
    println("Tuesday")
  case 3 =>
    println("Wednesday")
  case 4 =>
    println("Thursday")
  case 5 =>
    println("Friday")
  case 6 | 7 =>
    println("Weekend")
  case _ =>
    println("Invalid day")
}
```

`match` 也可以产生一个值：

```onion
val grade: String = score match {
  case 90..100 =>
    "A"
  case 80..<90 =>
    "B"
  case _ =>
    "F"
}
```

<!-- en: 3c7bb213c3 -->
### 区间

`case 90..100 =>` 匹配两端之间的所有值，两端都包含在内。`80..<90` 不包含终点。

```onion
def kind(c: Char): String = c match {
  case 'a'..'z' | 'A'..'Z' => "letter"
  case '0'..'9' => "digit"
  case _ => "other"
}

def level(load: Double): String = load match {
  case 0.0..<0.5 => "low"
  case 0.5..<0.9 => "busy"
  case _ => "full"
}
```

- 边界的比较方式与 `<=` 和 `<` 相同，所以 `String` 或 `LocalDate` 也可以用：`case start..end =>`。
- `null` 不属于任何区间。
- 区间不能完整覆盖任何类型，因此把 `match` 当作值使用时仍然需要 `case _ =>`。

<!-- en: 9b7f23766e -->
### 可能为 null 的值

`case null =>` 接收 `T?` 的 null。其余的 case 必须像处理 `T` 那样覆盖剩下的情况：

```onion
def label(n: Int?): String = n match {
  case null => "none"
  case 0 => "zero"
  case k => "#{k + 1}"      // k is an Int here, not an Int?
}

def show(p: Pair[Int, String]?): String = p match {
  case null => "none"
  case Pair(id, name) => "#{id}: #{name.trim()}"
}
```

如果既没有 `case null =>` 也没有 `case _ =>`，对 `T?` 的 `match` 就是 E0070。

<!-- en: 2ed8f76c66 -->
### 一个分支匹配多个值

把多个值归入同一个分支：

```onion
val num: Int = (Math::random() * 10) as Int

num match {
  case 0 | 1 | 2 | 3 =>
    println("Low")
  case 4 | 5 | 6 =>
    println("Medium")
  case 7 | 8 | 9 =>
    println("High")
  case _ =>
    println("Other")
}
```

<!-- en: 0189587d1d -->
### match 与表达式

```onion
val score: Int = 85
var grade: String? = null

score match {
  case 90..100 =>
    grade = "A"
  case 80..<90 =>
    grade = "B"
  case 70..<80 =>
    grade = "C"
  case _ =>
    grade = "F"
}

println("Grade: " + grade)
```

<!-- en: d85e2e5ab3 -->
### 类型模式、解构与守卫

`match` 还可以按类型和记录结构匹配。类型模式会绑定一个新名字，它在该分支中具有收窄后的类型：

```onion
o match {
  case s: String => println("string of length " + s.length())
  case i: Integer => println("int " + i)
  case _ => println("something else")
}
```

记录按位置解构（`_` 忽略一个组成部分），`if` 可以给任何模式加上守卫：

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Rect(w: Int, h: Int) conforms Shape

val shape: Shape = new Circle(12)
shape match {
  case Circle(r) if r > 10 => println("big circle")
  case Circle(r) => println("circle " + r)
  case Rect(w, _) => println("rect of width " + w)
}
```

模式可以嵌套，类型模式也不例外，所以可以就地收窄某个组成部分，并以收窄后的类型使用它：

```onion
sealed interface E {}
record Num(v: Int) conforms E
record Add(l: E, r: E) conforms E
record Wrap(x: Object)

e match {
  case Add(l, n: Num) => println("added " + n.v())  // n is a Num here
  case Add(l, r) => println("added something else")
  case n: Num => println("just " + n.v())
}

// Works for a component whose declared type is not a record, which a
// nested constructor pattern cannot express:
w match {
  case Wrap(s: String) => println(s.toUpperCase())
  case Wrap(o) => println("not a string")
}
```

组成部分也可以是一个用 `==` 比较的值：字面量、`null`、`Color::RED`，或 `limit + 1` 这样的表达式：

```onion
sealed interface Expr {}
record Lit(n: Int) conforms Expr
record Bin(op: String, l: Expr, r: Expr) conforms Expr

def eval(e: Expr): Int = e match {
  case Lit(n) => n
  case Bin("+", l, r) => eval(l) + eval(r)
  case Bin("*", l, r) => eval(l) * eval(r)
  case Bin(op, _, _) => throw new Exception("unknown operator: " + op)
}
```

- 这样的分支并不能覆盖整个记录：去掉最后一个 `case`，这个 `match` 就会报 E0042。
- 几个分支可以合起来覆盖一个记录：有了 `F(true, _)`、`F(false, true)` 和 `F(false, false)`，就不需要 `case _`。
- 单独的名字总是绑定变量，所以常量要写成限定形式：`Color::RED`。

如果被匹配的值的类型是 `sealed` 接口，编译器会检查是否穷尽（E0042），并列出没有覆盖到的子类型。所有情况都处理之后，就不需要 `case _`。

<!-- en: 472410891e -->
### 匹配嵌套的 Java 类型

类型模式可以像 Java 源码那样，用点号写出嵌套的 Java 类：`Result.Ok`、`onion.Result.Ok`、`Map.Entry`。标准库自己的和类型就是这样按情形匹配的：`onion.Result`（`Ok`/`Err`）、`onion.Outcome`（`Ok`/`Bad`）和 `onion.Option`（`Some`/`None`）：

```onion
def describe(r: Result[Int, String]): String = r match {
  case o: Result.Ok => "ok " + (o.value() + 1)    // o: Result.Ok[Int, String]
  case e: Result.Err => "failed: " + e.error()
}
```

绑定的变量会恢复被匹配值的类型实参，与 Onion 的 `enum` 一样，所以 `o.value()` 是 `Int`，`e.error()` 是 `String`。这三个接口都是 `sealed` 的 Java 接口，穷尽性检查也会读取 Java 类的 `permits` 列表：如果去掉上面的 `Result.Err`，这个匹配就会报 E0042；两种情形都写出时则不需要 `case _`。你自己的 jar 中的 sealed 层次结构也是如此。

嵌套类也可以用带点号的名字导入，起不起别名都行，之后就能用简单名字：

```onion
import {
  onion.Result.Ok
  onion.Result.Err as Failed
}
```

带点号的名字按 Java 的方式解读：取能表示顶层类的最长前缀，其余部分是它内部的成员类。因此 `a.b.C.D` 首先是类 `a.b.C` 中的 `D`，其次才是类 `a.b` 中的 `C.D`。未知的成员（`Result.Okk`）会报 E0003，并从外层类的成员中给出建议（`did you mean: Result.Ok`）。

任何记录都可以解构，包括已编译的库中的记录，写它带点号的名字即可：`case Result.Ok(v) => v`。

<!-- en: 93dbef94cc -->
### 正则表达式模式

正则字面量是一等的模式：`case re"..." (g1, g2)` 把 `String` 与一个**锚定的**正则表达式匹配（整个字符串都必须匹配），并把捕获组绑定为 `String` 局部变量。守卫可以使用绑定的捕获组：

```onion
request match {
  case re"GET (\S+) HTTP/(\S+)" (path, ver) => handleGet(path, ver)
  case re"POST (\S+)" (path) => handlePost(path)
  case re"(\d+)-(\d+)" (lo, hi) if Integer::parseInt(lo) < 20 => low(lo, hi)
  case re"PING" => pong()   // exact-match test
  case _ => bad()
}
```

因为模式是字面量，所以在编译时就会检查：正则表达式写错是 E0059，捕获组与绑定的数量不一致是 E0060。内容是原始文本，`\d` 不需要双重转义。

<!-- en: 2a48c18871 -->
## do 记法（单子组合）

do 记法用清晰的语法把 `Option`、`Result`、`Future` 等单子类型上的操作串联起来。它会被转换成 `flatMap`/`map` 调用。

<!-- en: 64e9a022f0 -->
### 基本语法

```onion
do[MonadType] {
  x <- expr1   // Bind: extract value from monad
  y <- expr2   // Chain multiple bindings
  yield result   // Return: wrap result in monad
}
```

<!-- en: ee371df477 -->
### 用于 Option

串联可能失败的操作：

```onion
def findUser(id: Int): Option[User] { /* ... */ }
def getEmail(user: User): Option[String] { /* ... */ }

val email: Option[String] = do[Option] {
  user <- findUser(42)
  email <- getEmail(user)
  yield email
}

// Equivalent to:
// findUser(42).flatMap((user) -> getEmail(user).map((email) -> email))
```

<!-- en: 4a4c792ba2 -->
### 用于 Result

优雅地处理错误：

```onion
def parseNumber(s: String): Result[Int, String] { /* ... */ }
def divide(a: Int, b: Int): Result[Int, String] { /* ... */ }

val result: Result[Int, String] = do[Result] {
  x <- parseNumber("10")
  y <- parseNumber("2")
  z <- divide(x, y)
  yield z
}
```

<!-- en: 247211eded -->
### 用于 Future

组合异步操作：

```onion
def fetchUser(id: Int): Future[User] { /* ... */ }
def fetchPosts(user: User): Future[List[String]] { /* ... */ }

val posts: Future[List[String]] = do[Future] {
  user <- fetchUser(42)
  posts <- fetchPosts(user)
  yield posts
}
```

<!-- en: d55f381280 -->
### 用于 List（列表推导）

`do[List]` 遍历各个绑定的所有组合，也就是列表推导：

```onion
val pairs = do[List] {
  x <- [1, 2]
  y <- ["a", "b"]
  yield x + y
}
// [1a, 1b, 2a, 2b]
```

<!-- en: f6d7b5825a -->
### 中间值与副作用

do 块中只能有 `x <- expr` 绑定和最后的 `yield`。其中不能有 `val`/`var`，也不能有单独的语句。

- 要给中间值命名，就把它绑定出来：`doubled <- Option::some(x * 2)`。
- 在 `do[Result]` 中，`y <- Result::ok(e)`（或 `Result::successful(e)`）等同于 `val y = e`；这时块的错误类型由其他绑定决定。这只适用于 `onion.Result`，不适用于你自己定义的名为 `Result` 的类。
- 要执行副作用，就把它放在 `yield` 块中、结果之前。

```onion
def parseNumber(s: String): Option[Int] = Option::some(JInteger::parseInt(s))
def validateRange(n: Int): Option[Int] = if n < 100 { Option::some(n) } else { Option::none() }

val result: Option[Int] = do[Option] {
  x <- parseNumber("21")
  doubled <- Option::some(x * 2)   // an intermediate value
  y <- validateRange(doubled)
  yield {
    println("Valid: " + y)         // a side effect
    y
  }
}
println(result.get())
```

输出：
```
Valid: 42
42
```

<!-- en: a22c073db5 -->
### 出错时短路

任何一步失败，整个 do 块都会立即结束：

```onion
val result: Option[Int] = do[Option] {
  x <- Option::some(10)    // Success
  y <- Option::none()      // Fails here - short circuits
  z <- Option::some(30)    // Never executed
  yield x + y + z
}
// result is Option::none()
```

<!-- en: 589f10c26d -->
## break 与 continue

<!-- en: 27e7f3b3b4 -->
### break 语句

提前退出循环：

```onion
var i: Int = 0
while true {
  if i >= 5 {
    break
  }
  println(i)
  i = i + 1
}
```

<!-- en: 80fb453194 -->
### continue 语句

跳到下一次循环：

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  if i % 2 == 0 {
    continue  // Skip even numbers
  }
  println(i)  // Print odd numbers only
}
```

输出：`1 3 5 7 9`

<!-- en: 1837eea4d8 -->
### 带标签的 break 与 continue

循环可以带标签：`name: while ...`、`name: for ...`、`name: foreach ...` 或 `name: do { ... } while ...`。`break name` / `continue name`（标签必须与 `break`/`continue` 在同一行）作用于指定的外层循环，而不是最内层的循环。要从嵌套循环内部退出或继续外层循环，这是唯一的办法。引用的标签如果不属于任何外层循环，就会报 `[E0058]`。

`break name` 完全退出带标签的循环：

```onion
outer: for var i: Int = 0; i < 3; i = i + 1 {
  for var j: Int = 0; j < 3; j = j + 1 {
    if i == 1 && j == 1 {
      break outer
    }
    println(i + "," + j)
  }
}
```

输出：
```
0,0
0,1
0,2
1,0
```

`continue name` 跳过两层循环体的剩余部分，直接进入带标签循环的下一次循环：

```onion
outer: for var i: Int = 0; i < 3; i = i + 1 {
  for var j: Int = 0; j < 3; j = j + 1 {
    if j == 1 {
      continue outer
    }
    println(i + "," + j)
  }
}
```

输出：
```
0,0
1,0
2,0
```

带标签的 `break`/`continue` 也会正确离开它与带标签循环之间的所有 `synchronized` 块和 `try`（包括 try-with-resources）：监视器会被释放，资源会被关闭，与正常离开时完全一样。

<!-- en: f1798268cb -->
## 异常处理

<!-- en: db5b2636c7 -->
### try-catch

用 try-catch 块处理异常：

```onion
import { java.lang.NumberFormatException; }

val input: String = "not a number"

try {
  val number: Int = JInteger::parseInt(input)
  println("Parsed: " + number)
} catch e: NumberFormatException {
  println("Invalid number: " + e.getMessage())
}
```

<!-- en: 26deef558d -->
### 多个 catch 块

```onion
import {
  java.io.FileReader;
  java.io.FileNotFoundException;
  java.io.IOException;
}

try {
  val reader: FileReader = new FileReader("file.txt")
  // Use reader...
} catch e: FileNotFoundException {
  println("File not found: " + e.getMessage())
} catch e: IOException {
  println("IO error: " + e.getMessage())
}
```

<!-- en: 60df600088 -->
### 一次捕获多种异常

用一个处理块应对多种异常类型：

```onion
try {
  risky()
} catch e: IllegalArgumentException | IllegalStateException {
  println("bad state or argument: " + e.getMessage())
} catch e: Exception {
  println("anything else")
}
```

<!-- en: 82485388b8 -->
### try-with-resources

写在 `try` 后面括号里的资源会在离开代码块时自动关闭，无论是正常离开还是因为异常。多个资源按声明的相反顺序关闭；`catch`/`finally` 可以照常搭配使用：

```onion
import { java.io.* }

try (val reader = new BufferedReader(new FileReader("file.txt"))) {
  println(reader.readLine())
} catch e: IOException {
  println("IO error: " + e.getMessage())
}

try (val a = openA(); val b = openB()) {
  // b closes first, then a
}
```

资源的类型需要有 `close(): void` 方法（Java 的 `AutoCloseable` / `Closeable` 可以直接使用）。

<!-- en: d81e833c93 -->
### 获取异常信息

```onion
try {
  val result: Int = 10 / 0
} catch e: ArithmeticException {
  println("Error: " + e.getMessage())
  println("Type: " + e.getClass().getName())
}
```

<!-- en: aae7097a88 -->
## 控制流的最佳实践

<!-- en: 9d3767a844 -->
### 尽早返回

用提前返回来减少嵌套：

```onion
def processData(data: String): Int {
  if data == null {
    return 0
  }

  if data.length() == 0 {
    return 0
  }

  // Process data...
  return data.length()
}
```

<!-- en: 26721a7557 -->
### 守卫子句

尽早检查前置条件：

```onion
def divide(a: Int, b: Int): Int {
  if b == 0 {
    println("Error: Division by zero")
    return 0
  }

  return a / b
}
```

<!-- en: ebc8d9eadc -->
### 避免过深的嵌套

与层层嵌套的条件相比，优先写扁平的代码：

```onion
// Bad: Deep nesting
if condition1 {
  if condition2 {
    if condition3 {
      // Code here
    }
  }
}

// Good: Early returns or guard clauses
if !condition1 { return }
if !condition2 { return }
if !condition3 { return }
// Code here
```

<!-- en: cd577e93da -->
## 下一步

- [函数](functions.md) - 函数定义与 lambda
- [类与对象](classes-and-objects.md) - Onion 中的面向对象编程
- [示例](../examples/basic.md) - 看看控制流的实际运用
