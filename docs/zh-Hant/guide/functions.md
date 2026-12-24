<!-- en: 6904097b73 -->
# 函式

Onion 的函式讓您封裝可重複使用的程式碼。Onion 支援具名函式（方法）與匿名函式（lambda）。

<!-- en: 9d24e45942 -->
## 函式定義

<!-- en: 2de40987e8 -->
### 基本函式

用 `def` 關鍵字定義函式：

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("Alice")
println(message)  // "Hello, Alice!"
```

<!-- en: dcbbbac98e -->
### 有多個參數的函式

```onion
def add(a: Int, b: Int): Int = a + b

val sum: Int = add(5, 3)
println(sum)  // 8
```

很長的參數列可以換行：在 `(` 之後、`,` 之後，以及 `)` 之前。

```onion
def volume(
  width: Int,
  height: Int,
  depth: Int
): Int = width * height * depth

println(volume(2, 3, 4))  // 24
```

<!-- en: 00409adc3c -->
### 沒有參數的函式

```onion
def getCurrentTime: String = "#{System::currentTimeMillis()}"

println(getCurrentTime())
```

<!-- en: 27000ce52e -->
### 沒有傳回值的函式

不傳回值的函式，傳回型別是 `void`：

```onion
def printMessage(msg: String): void {
  println("Message: " + msg)
}

printMessage("Hello")
```

<!-- en: adf6d2eb25 -->
### 預設參數值與具名引數

參數可以宣告預設值；呼叫時可以省略，或以名稱傳入引數（順序不拘）。兩者都適用於方法與建構子：

```onion
def greet(name: String, greeting: String = "Hello"): String {
  return greeting + ", " + name
}

greet("kota")                  // Hello, kota
greet("kota", "Yo")            // Yo, kota
greet(greeting = "Hi", name = "kota")
```

每次省略引數時，預設值都在被呼叫的方法中求值。它可以使用：
- 在它之前宣告的參數：`def range(from: Int, to: Int = from + 10)`
- 接收者的欄位與方法，包括私有的：`def f(n: Int, m: Int = this.limit)`

預設值若引用自己或後面的參數，就是 `E0002`。

預設值屬於編譯時該呼叫所解析到的方法，而不是執行時物件的類別：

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

子類別的同名方法絕不會取代繼承來的預設值。

<!-- en: 8d2888d715 -->
### 可變長度引數

結尾的 `Type...` 參數會把多餘的引數收集成陣列；也可以直接傳入陣列：

```onion
def join(parts: String...): String {
  var r = ""
  foreach p: String in parts { r = r + p }
  return r
}

join("a", "b", "c")   // "abc"
join(existingArray)   // array passes through
```

在可變長度引數位置的 lambda，會像其他地方一樣轉換成元素型別：

```onion
def runAll(tasks: Runnable...): void {
  foreach t: Runnable in tasks { t.run() }
}

runAll(() -> println("first"), () -> println("second"))
```

<!-- en: 209b493212 -->
### 擴充方法

`extension` 區塊為既有型別（包括 Java 類別）加上方法，並在呼叫處靜態解析：

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}

println("hello".shout())   // HELLO!
```

區塊在關鍵字之後宣告自己的型別參數。它們的作用範圍包括接收者型別與每個方法，呼叫時由接收者推論：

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

- 上限的寫法和類別相同：`extension[T extends Comparable[T]] List[T]`。
- 方法可以加上自己的型別參數：`def pairWith[U](u: U): Map[T, U]`。
- `extension[T] List[T]` 與 `extension List[Int]` 並存時，對 `List[Int]` 的呼叫會有歧義（E0006），與 `extension List` 並存時也是如此。
- 函式庫的擴充會隨模組一起匯入：`import { geo.text.* }`。專案的測試不必匯入就能看到 `src/` 的擴充，除非 `src/` 宣告了模組。

以下擴充方法隨 Onion 提供，不需要匯入。它們以 Onion 撰寫（`src/main/onion/onion/prelude/Prelude.on`）：

| 呼叫 | 結果 |
|---|---|
| `(0..<10).step(3)` | `[0, 3, 6, 9]`：範圍中每隔 n 個取一個值 |
| 對 `Map[K, V]` 使用 `m.toList` | `List[Map.Entry[K, V]]`，依 map 的順序 |
| 對 `Int[]`、`Double[]` 等使用 `arr.toList` | `List[Int]`, `List[Double]`, ... |
| 對 `Map[K, V]` 使用 `m.mapValues { ... }`、`m.filter { k, v -> ... }` 等 | 請見 [Map 的方法](../reference/stdlib.md#map-methods) |
| 對 `List[T]` 使用 `xs.groupBy { ... }`、`xs.countBy { ... }` | 從每個鍵對應到其元素或元素個數的 `Map` |
| 對 `Set[T]` 使用 `a.union(b)`、`a.filter { ... }` 等 | 請見 [Set 的方法](../reference/stdlib.md#set-methods) |
| 對 `Iterable[T]` 使用 `(1..5).map { ... }`、`it.foldl(0) { acc, x -> ... }` 等 | 請見 [Iterable 的方法](../reference/stdlib.md#iterable-methods) |

您自己的同名 `extension` 優先於它們。

<!-- en: 7473bfa133 -->
## Return 陳述式

<!-- en: 5500bc572e -->
### 明確的 Return

用 `return` 提早離開函式：

```onion
def max(a: Int, b: Int): Int {
  if a > b {
    return a
  }
  return b
}
```

<!-- en: a8303a19c0 -->
### 運算式主體

簡短的函式建議用 `=` 寫成運算式主體：

```onion
def square(x: Int): Int = x * x
```

<!-- en: 140bbbf7d8 -->
## 區域函式

在方法或任何區塊中的 `def`，會宣告只有該區塊看得到的函式：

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

- 它可以讀取並指派周圍的區域變數（上例的 `sum`）。
- 它可以呼叫自己。從宣告處到區塊結尾都看得到它。
- 緊接著宣告的函式可以用任何順序互相呼叫（[範例](#local-functions-that-call-each-other)）。
- 在區塊中，它會遮蔽同名的函式或方法。傳入它無法接受的引數是編譯錯誤，不會改試外層的函式。
- 它是函式值，因此可以傳遞：`val f: (Int) -> Int = fact`。
- 括號是必要的，沒有參數時也一樣：`def now(): Long = ...`。
- 最後幾個參數可以有預設值：`def log(text: String, level: Int = 1): void { ... }`。每次省略該參數的呼叫都會重新計算預設值。
- 引數依順序給出，不能以名稱給出。它不接受可變參數，也沒有型別參數，但可以使用外層方法的型別參數。
- 在返回位置呼叫自己會變成[迴圈](#tail-recursion)，和方法一樣，不會讓堆疊增長。

<!-- en: da65e290b9 -->
### 互相呼叫的區域函式

`sum` 呼叫在它之後宣告的 `atom`：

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

這適用於緊接著宣告的函式。中間若有其他陳述式，例如 `val`，這一組就到此為止：上面的函式看不到下面的函式。

<!-- en: d0b7621d36 -->
## Lambda 運算式

<!-- en: f7478270b5 -->
### Lambda 語法

匿名函式使用 `(params) -> { body }` 語法。呼叫函式值和呼叫任何函式一樣，寫成 `f(args)`：

```onion
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

val result: Int = double(5)  // 10
```

已知目標函式型別時，可以省略參數型別：

```onion
val double: (Int) -> Int = (x) -> { return x * 2; }
```

沒有明確寫出函式型別時，會推論傳回型別：

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

<!-- en: 7fdd9b70b0 -->
### 有多個參數的 Lambda

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val sum: Int = add(3, 7)  // 10
```

<!-- en: 334fecef6e -->
### 沒有參數的 Lambda

```onion
val sayHello: () -> String = () -> { println("Hello!"); return "done"; }

sayHello()
```

<!-- en: 07680e65a0 -->
### 呼叫自己的 Lambda

具有函式型別的 `val` 可以在 lambda 中使用自己的名稱：

```onion
val fact: (Int) -> Int = n -> if n <= 1 { 1 } else { n * fact(n - 1) }

println(fact(5))  // 120
```

型別是必要的。如果已經有名為 `fact` 的函式可用，呼叫的就是那個函式。

<!-- en: 176abfa0c9 -->
## 閉包

Lambda 可以捕捉外層作用域的變數：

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
### 捕捉迴圈變數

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
## 函式型別

您可以使用 `Function0` 到 `Function10` 介面，或箭頭型別語法 `(A, B) -> R`（只有一個參數時可省略括號：`A -> R`）：

```onion
// Function with 1 parameter
val func1: Int -> Int = (x: Int) -> { return x * 2; }

// Function with 2 parameters
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

// Function with no parameters
val func0: () -> Int = () -> { return 42; }
```

數字表示參數個數：
- `Function0` - 沒有參數
- `Function1` - 一個參數
- `Function2` - 兩個參數
- ……一直到 `Function10` - 十個參數

<!-- en: 4438d4847c -->
## 高階函式

接受或傳回其他函式的函式：

```onion
def applyTwice(f: (Int) -> Int, value: Int): Int {
  val temp: Int = f(value)
  return f(temp)
}

val increment: (Int) -> Int = (x: Int) -> { return x + 1; }
val result: Int = applyTwice(increment, 5)  // 7
```

<!-- en: 073e300c63 -->
## 遞迴函式

函式可以呼叫自己：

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
### 尾端遞迴

**尾端呼叫最佳化：** Onion 會自動把尾端遞迴函式轉成迴圈，避免很深的遞迴造成堆疊溢位。

以 `--verbose` 編譯時，編譯器會記錄哪些方法套用了尾端遞迴最佳化。

尾端遞迴函式可以處理很深的遞迴而不會堆疊溢位：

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

**什麼是尾端遞迴？** 遞迴呼叫若是返回前的最後一個動作，就位於「尾端位置」。編譯器會自動偵測這種模式，把遞迴轉成有效率的迴圈。

**好處：**
- 避免很深的遞迴造成 `StackOverflowError`
- 堆疊用量固定
- 效能與迴圈相當

**限制：**
- 直接的自我遞迴會自動最佳化；相互遞迴（兩個以上的方法在尾端位置互相呼叫）*不會*自動偵測
- 遞迴呼叫必須位於返回位置（呼叫之後沒有其他運算）
- [區域函式](#local-functions)也會最佳化，[呼叫自己的 lambda](#lambda-that-calls-itself) 也是

<!-- en: 4bd7b91da8 -->
### 相互遞迴

兩個互相尾端呼叫的方法不會被上述的自動偵測找到，因為每個呼叫的目標都是*另一個*方法，看起來不像「方法呼叫自己」。把這一組的每個方法都標上 `@TailRecursive` 即可啟用；編譯器會把它們合併成單一的狀態機方法，而不是迴圈：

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

只有當每個成員都是 `private`、傳回型別與參數型別都相同，而且組內的每個尾端呼叫都以組內另一個成員為目標時，這一組才會最佳化。標註了卻不符合條件並不是錯誤，標註只是沒有作用；編譯器會在編譯時發出警告 `W0016`，而不是讓您日後遇到 `StackOverflowError`。完整條件請見[尾端呼叫最佳化](../compiler/tail-call-optimization.md#mutual-recursion-with-tailrecursive)。

<!-- en: d80357b363 -->
## 方法多載

類別可以有多個同名但參數型別不同的方法：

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
## 靜態方法

方法可以是靜態的（屬於類別），而不屬於實例：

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
## 函式範例

<!-- en: 542dbb6421 -->
### Filter 函式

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
### Map 函式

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
## 最佳做法

<!-- en: 4cdee96386 -->
### 單一職責

每個函式應該只做好一件事：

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
### 描述性的名稱

使用清楚、具描述性的函式名稱：

```onion
// Good
def calculateTotalPrice(items: Item[]): Double { ... }
def isValidEmail(email: String): Boolean { ... }

// Bad
def calc(arr: Item[]): Double { ... }
def check(s: String): Boolean { ... }
```

<!-- en: 65833d821b -->
### 讓函式保持簡短

盡量讓函式能放進一個畫面：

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

- [類別與物件](classes-and-objects.md) - 類別中的方法
- [Lambda 運算式](lambda-expressions.md) - 深入了解 lambda
- [範例](../examples/functional.md) - 函數式程式設計範例
