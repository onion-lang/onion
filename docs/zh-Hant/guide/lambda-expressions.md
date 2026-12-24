<!-- en: e8ec7d6bd8 -->
# Lambda 運算式

Lambda 運算式是在 Onion 中建立匿名函式的簡潔方式。

<!-- en: db4ac7975e -->
## Lambda 語法

Lambda 寫成 `(parameters) -> body`，主體可以是運算式或區塊：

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
### 尾隨 Lambda

當 lambda 是呼叫的最後一個引數時，可以寫成大括號區塊，接在呼叫後面。參數寫在大括號內的 `->` 之前，沒有參數的 lambda 完全不需要箭頭：區塊的最後一個運算式就是它的值。這適用於實例呼叫、靜態呼叫與不加限定的呼叫，中間有沒有引數列都可以：

```onion
list.map { x -> x * 2 }
list.fold(0) { acc, x -> acc + x }
val f: Future[Int] = Future::async { compute() }
val g: Future[Int] = Future::async { -> compute() }   // same, with an explicit arrow
Timing::measure("step") { expensiveOperation() }
```

lambda 之前有預設值的參數可以省略，它之前的引數也可以具名：

```onion
def retry(times: Int, wait: Int = 100, body: () -> Int): Int = body()

retry(3) { 5 }               // retry(3, body = () -> 5)
retry(times = 3) { 5 }
```

依書寫順序接受引數的多載優先。

若參數是記錄、`Map.Entry`、list 或陣列，可以就地拆開。括號標示各部分，`_` 忽略其中一個：

```onion
val prices = ["tea", "milk"].zip([300, 200])
println(prices.map { (name, yen) -> "#{name}: #{yen}" })       // [tea: 300, milk: 200]
println(prices.fold(0) { total, (_, yen) -> total + yen })     // 500
```

- `{ (a, b) -> ... }` 接受由兩部分組成的**一個**值。`{ a, b -> ... }` 接受**兩個**值，也就是 map 自己的方法所給的：`ages.filter { name, age -> age > 20 }`。
- 該用一種卻用了另一種時是 E0101，並附上正確寫法的提示。

在條件位置（`if`、`while` 和 `do ... while` 的條件、`foreach ... in` 的集合、`match` 的對象、`for` 的標頭），單獨的 `{` 是陳述式區塊，因此 `if flag { ... }` 和 `foreach x in xs { ... }` 的意義一如往常。在那裡只有帶箭頭的形式才是 lambda；要在條件中傳入沒有箭頭的 lambda，請把呼叫放進括號：

```onion
if xs.any { x -> x > 0 } { println("positive") }   // arrow form: a lambda
if (once { 1 }) == 1 { println("one") }             // parenthesized: a lambda
if ready { println("go") }                          // block of the if
```

在引數列中，或任何其他需要值的地方，大括號 lambda 需要箭頭。`{ -> body }` 在那裡是沒有參數的 lambda，因此接受兩個 lambda 的呼叫，兩個都可以用大括號形式。沒有箭頭時，`{ "c" }` 是值為 `"c"` 的區塊，而不是 lambda：

```onion
opt.fold({ -> "none" }, { s -> s.toUpperCase() })
val h: () -> Int = { -> 7 }
twice({ "c" })     // E0005: the argument is the String "c"
```

<!-- en: 3046f6048b -->
## 型別推論

已知目標函式型別時，可以省略參數型別：

```onion
val add: (Int, Int) -> Int = (x, y) -> { return x + y; }
```

若 lambda 沒有明確的函式型別，傳回型別由主體推論：

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

沒有目標函式型別可用時，必須寫出參數型別。

lambda 也會從其他引數取得參數型別，不論它們在什麼位置：

```onion
def check[T](test: T -> Boolean, make: () -> T): Boolean = test.call(make.call())
def chain[T, U](x: T, f: T -> U, g: U -> Boolean): Boolean = g.call(f.call(x))

check((n) -> n > 2) { 3 }                  // `make` gives an Int, so `n` is an Int
chain(3, (x) -> "n" + x) { s -> s.length() == 2 }   // `f` gives a String, so `s` is a String
```

引數仍依書寫順序執行。

<!-- en: 9386a1368a -->
## 呼叫 Lambda

函式值直接以函式呼叫的語法呼叫：

```onion
val double = (x: Int) -> x * 2
println(double(21))   // 42
```

函式值在底層是實作 `onion.Function0` .. `onion.Function10` 的物件，唯一的方法是 `call`；`double(21)` 會編譯成 `double.call(21)`。Java 程式碼以這個名稱呼叫它。

任何本身是函式的值都以同樣方式呼叫，`(` 要在同一行：

```onion
def adder(n: Int): Int -> Int = x -> x + n
val steps: List[Int -> Int] = [adder(1), adder(10)]

println(adder(1)(2))             // 3
println(steps[1](5))             // 15
println(((x: Int) -> x * x)(7))  // 49
```

存放函式的欄位也是如此。同名的方法或擴充方法優先：

```onion
class Rule(val check: Int -> Boolean) { }

val even = new Rule(n -> n % 2 == 0)
println(even.check(4))           // true
```

<!-- en: dce76680e1 -->
## 函式型別

Lambda 的型別可用箭頭語法 `(A, B) -> R` 書寫。只有一個參數時可省略括號（`A -> R`）：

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

函式型別可以放在括號中。`(Int -> Int)` 就是 `Int -> Int`，放在 `as` 之後較易讀：

```onion
val stored: Object = (x: Int) -> x * 2
val twice = stored as (Int -> Int)
println(twice(21))   // 42
```

<!-- en: bd66163707 -->
### 不傳回值的函式

只為副作用而寫的 lambda，傳回型別可以寫成 `void` 或 `Unit`。執行時它們會抹除成 `Object`，因此 lambda 主體傳回 `null`：

```onion
def repeat(n: Int, block: () -> Unit): void {
  for var i: Int = 0; i < n; i = i + 1 {
    block()
  }
}

repeat(3, () -> { println("tick") })
```

沒有人取用這種 lambda 的值，因此最後的 `try`、`if` 或 `match` 的各分支不需要共同的型別。方法傳回 `void` 的 Java 介面也是如此：

```onion
repeat(1) { try { Integer::parseInt("x") } catch e: Exception { println("not a number") } }
```

會用到結果的地方，每個分支仍必須給出值（`E0000`）。

<!-- en: c9a26fadc8 -->
## 傳入函式或方法

在需要函式的地方，寫它的名稱就夠了：

```onion
def twice(n: Int): Int = n * 2

println([1, 2].map(twice))        // [2, 4]
val f: Int -> Int = twice
[1, 2].forEach(println)
```

這個名稱可以是本檔案、其他檔案或匯入函式庫中的函式、所在類別的方法，或您匯入的靜態方法。同名的變數優先。

要用其他類別的方法，請寫 `Type::method`：

```onion
val nums = ["1", "2"].map(Json::parse)       // s -> Json::parse(s)
val names = [" a ", "b "].map(String::trim)  // (s: String) -> s.trim()
["x", "y"].forEach(IO::println)
val larger: (Int, Int) -> Int = Math::max
```

- 靜態方法接受函式的引數。實例方法的第一個引數是接收者。
- 兩種方法同名時，選用靜態方法。
- 作為呼叫的引數時，會使用參數最少的多載。要用別的多載請寫 lambda。
- 靜態欄位，或不需引數就傳回值的函式，仍然是那個值。
- `val f = String::trim` 是 E0004，`val f = twice` 是 E0002，因為看不出要哪一種函式型別。

<!-- en: 8a805bdc18 -->
## Java 函式介面（SAM 轉換）

Lambda 可以轉換成任何只有一個抽象方法的 Java 介面：

```onion
val r: Runnable = () -> println("ran")
new Thread(r).start()

val cmp: Comparator[Integer] = (a, b) -> (b as Int) - (a as Int)
Collections::sort(xs, cmp)

// Argument position works too
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 7d154db864 -->
### 基本型別作為型別引數

Onion 在泛型介面層級把基本型別引數裝箱，因此 `Comparator[Int]` 在內部表示為 `Comparator[Integer]`。您仍可用基本型別書寫 lambda 的參數：

```onion
import { java.util.Comparator }

val cmp: Comparator[Int] = (a: Int, b: Int) -> a - b
Collections::sort(xs, cmp)

// The same lambda can be written directly at argument position.
Collections::sort(xs, (a: Int, b: Int) -> a - b)
```

編譯器會把基本型別的參數對應到裝箱後的介面簽章，並自動產生必要的橋接方法。傳回型別是基本型別時也一樣：

```onion
import { java.util.function.Supplier }

val s: Supplier[Int] = () -> 42
```

<!-- en: c2cb8346fe -->
## 閉包

Lambda 可以捕捉外層作用域的變數：

<!-- en: c509e36649 -->
### 簡單的閉包

```onion
val multiplier: Int = 10
val multiply: (Int) -> Int = (x: Int) -> { return x * multiplier; }

println(multiply(5))  // 50
```

<!-- en: 4b554d65fb -->
### 可變的閉包

閉包可以修改捕捉到的變數：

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
### 計數器工廠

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
## 高階函式

接受 lambda 作為參數的函式：

<!-- en: 6310b98a8f -->
### Filter 函式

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
### Map 函式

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
### Reduce 函式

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
## 實用範例

<!-- en: 8231e5035b -->
### 篩選各行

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
### 自訂排序比較器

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
### 事件處理器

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
## Lambda 的最佳做法

<!-- en: 297e99483a -->
### 讓 Lambda 保持簡短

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
### 使用具描述性的變數名稱

```onion
// Good
val filterErrors: (String) -> Boolean = (logLine: String) -> { return logLine.startsWith("ERROR"); }

// Bad
val f: (String) -> Boolean = (x: String) -> { return x.startsWith("ERROR"); }
```

<!-- en: fb012a786b -->
### 盡可能避免副作用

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

- [函式](functions.md) - 具名函式與方法
- [類別與物件](classes-and-objects.md) - 物件導向程式設計
- [範例](../examples/functional.md) - 函數式程式設計範例
