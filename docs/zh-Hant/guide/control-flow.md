<!-- en: 91544410c9 -->
# 流程控制

Onion 提供多種流程控制結構，用於條件、迴圈與模式比對。

<!-- en: f00e805083 -->
## 條件陳述式

<!-- en: 4fad95e061 -->
### 流程控制也是運算式

流程控制的各種形式都是運算式。區塊的值是最後一個運算式，`return`/`throw`/`break`/`continue` 的型別是底型別（絕不產生值）。迴圈的值是 `void`。

```onion
val label: String = if age >= 18 { "Adult" } else { "Minor" }

val word: String = {
  val base = "a"
  base + "!"
}
```

<!-- en: 4f3f76b076 -->
### If-Else

基本的條件執行：

```onion
val age: Int = 18

if age >= 18 {
  println("Adult")
} else {
  println("Minor")
}
```

<!-- en: 6ebcea8014 -->
### If-Else If-Else

多個條件：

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
### 條件中的指派

您可以在一個運算式中指派並測試：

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
## 迴圈

<!-- en: 5247c5dcb1 -->
### While 迴圈

條件為真時持續執行：

```onion
var count: Int = 0
while count < 5 {
  println("Count: " + count)
  count = count + 1
}
```

輸出：
```
Count: 0
Count: 1
Count: 2
Count: 3
Count: 4
```

<!-- en: 72fb5a5fe9 -->
### For 迴圈

傳統的 C 風格 for 迴圈：

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println(i)
}
```

語法：`for init; condition; update { body }`

<!-- en: d4e41addba -->
### Do-While 迴圈

主體至少執行一次，之後才檢查條件。`continue` 跳到檢查，`break` 則離開：

```onion
var i = 0
do {
  i = i + 1
} while i < 3
```

<!-- en: aa9b70dd48 -->
### Foreach 迴圈

走訪 list、陣列、String 的字元，或任何具有 `iterator()` 的東西：

```onion
val fruits = ["apple", "banana", "cherry"]

foreach fruit: String in fruits {
  println("Fruit: " + fruit)
}
```

用於集合：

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

範圍不必建立陣列就能走訪，`a..b` 包含結尾，`a..<b` 不包含；map 則解構成鍵值對：

```onion
foreach i: Int in 0..<5 { println("" + i) }     // 0 1 2 3 4

val ages = ["alice": 30, "bob": 25]
foreach (name, age) in ages {
  println(name + " is " + age)
}
```

日期、`Long` 和字元也有範圍，`in` 則詢問一個值是否在範圍之內：

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 2026-01-31, 2026-02-01
foreach c in 'a'..'e' { print(c) }                       // abcde
println(0.5 in 0.0..<1.0)                                // true
```

其他元素若是記錄、項目、list 或陣列，也會拆開：

```onion
record Point(x: Int, y: Int, z: Int)
foreach (x, y, z) in [new Point(1, 2, 3)] { println(x + y + z) }   // 6
foreach (key, value) in ["a=1", "b=2"].map { s -> s.split("=") } { println(key) }
```

<!-- en: 7de67cf867 -->
## 模式比對

<!-- en: 788164a69b -->
### Match

類似 switch 的模式比對，每個 case 可有多個值：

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

`match` 也可以產生值：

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
### 範圍

`case 90..100 =>` 接受兩個界限之間的每個值，兩端都包含。`80..<90` 不含結尾。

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

- 界限的比較方式和 `<=`、`<` 相同，因此也適用於 `String` 或 `LocalDate`：`case start..end =>`。
- `null` 不在任何範圍內。
- 範圍無法完整涵蓋任何型別，因此當成值使用的 `match` 仍需要 `case _ =>`。

<!-- en: 9b7f23766e -->
### 可能為 null 的值

`case null =>` 接受 `T?` 的 null。其他 case 必須涵蓋其餘情況，就和 `T` 一樣：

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

沒有 `case null =>` 也沒有 `case _ =>` 時，對 `T?` 的 `match` 是 E0070。

<!-- en: 2ed8f76c66 -->
### 一個 case 多個值

把多個值放在同一個 case：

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
### 以運算式比對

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
### 型別模式、解構與守衛

`match` 也能比對型別與記錄結構。型別模式會在該分支中以窄化後的型別繫結新名稱：

```onion
o match {
  case s: String => println("string of length " + s.length())
  case i: Integer => println("int " + i)
  case _ => println("something else")
}
```

記錄依位置解構（`_` 忽略元件），而 `if` 可為任何模式加上守衛：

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

模式可以巢狀，包括型別模式，因此元件可以就地窄化，並以窄化後的型別使用：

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

元件也可以是一個值，以 `==` 比較：字面值、`null`、`Color::RED`，或像 `limit + 1` 這樣的運算式：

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

- 這樣的 case 並未涵蓋它的記錄：少了最後一個 `case`，這個 `match` 就是 E0042。
- 多個 case 可以合起來涵蓋一個記錄：`F(true, _)`、`F(false, true)` 和 `F(false, false)` 不需要 `case _`。
- 單獨的名稱一定是繫結，因此常數請寫出所屬類別：`Color::RED`。

被比對的值的型別是 `sealed` 介面時，編譯器會檢查是否窮舉（E0042），並列出尚未涵蓋的子型別；所有情況都處理後就不需要 `case _`。

<!-- en: 472410891e -->
### 比對巢狀的 Java 型別

型別模式可以像 Java 原始碼那樣用點號指名巢狀的 Java 類別：`Result.Ok`、`onion.Result.Ok`、`Map.Entry`。標準函式庫自己的和型別就是這樣逐一比對的：`onion.Result`（`Ok`/`Err`）、`onion.Outcome`（`Ok`/`Bad`）和 `onion.Option`（`Some`/`None`）：

```onion
def describe(r: Result[Int, String]): String = r match {
  case o: Result.Ok => "ok " + (o.value() + 1)    // o: Result.Ok[Int, String]
  case e: Result.Err => "failed: " + e.error()
}
```

繫結會還原被比對值的型別引數，和 Onion 的 `enum` 一樣，因此 `o.value()` 是 `Int`，`e.error()` 是 `String`。這三個介面都是 `sealed` 的 Java 介面，而窮舉檢查也會讀取 Java 類別的 `permits` 清單：上例若少了 `Result.Err`，這個 match 就是 E0042；兩個 case 都在時則不需要 `case _`。您自己 jar 中的密封階層也是如此。

巢狀類別也可以用帶點號的名稱匯入，可加可不加別名，之後就能用簡單名稱：

```onion
import {
  onion.Result.Ok
  onion.Result.Err as Failed
}
```

帶點號的名稱依 Java 的方式解讀：能指名頂層類別的最長前綴優先，其餘是其中的成員類別，因此 `a.b.C.D` 會先被視為類別 `a.b.C` 中的 `D`，再考慮類別 `a.b` 中的 `C.D`。未知的成員（`Result.Okk`）是 E0003，並從外層類別的成員中提出建議（`did you mean: Result.Ok`）。

解構適用於任何記錄，包括已編譯函式庫中的記錄，以帶點號的名稱書寫：`case Result.Ok(v) => v`。

<!-- en: 93dbef94cc -->
### 正規表示式模式

正規表示式字面值本身就是模式：`case re"..." (g1, g2)` 以**錨定**的正規表示式比對 `String`（整個字串都必須相符），並把擷取群組繫結為 `String` 區域變數。守衛可以使用這些繫結的群組：

```onion
request match {
  case re"GET (\S+) HTTP/(\S+)" (path, ver) => handleGet(path, ver)
  case re"POST (\S+)" (path) => handlePost(path)
  case re"(\d+)-(\d+)" (lo, hi) if Integer::parseInt(lo) < 20 => low(lo, hi)
  case re"PING" => pong()   // exact-match test
  case _ => bad()
}
```

由於模式是字面值，它會在編譯時驗證：格式錯誤的正規表示式是 E0059，擷取群組與繫結的數量不符是 E0060。內容是原始字串，`\d` 不需要雙重跳脫。

<!-- en: 2a48c18871 -->
## do 記法（單子組合）

do 記法為 `Option`、`Result`、`Future` 等單子型別的串接運算提供清楚的語法。它會展開成 `flatMap`/`map` 呼叫。

<!-- en: 64e9a022f0 -->
### 基本語法

```onion
do[MonadType] {
  x <- expr1   // Bind: extract value from monad
  y <- expr2   // Chain multiple bindings
  yield result   // Return: wrap result in monad
}
```

<!-- en: ee371df477 -->
### 搭配 Option

串接可能失敗的運算：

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
### 搭配 Result

優雅地處理錯誤：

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
### 搭配 Future

組合非同步運算：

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
### 搭配 List（串列綜合運算）

`do[List]` 會走訪各繫結的所有組合，也就是 list comprehension：

```onion
val pairs = do[List] {
  x <- [1, 2]
  y <- ["a", "b"]
  yield x + y
}
// [1a, 1b, 2a, 2b]
```

<!-- en: f6d7b5825a -->
### 中間值與副作用

do 區塊只能有 `x <- expr` 繫結和最後的 `yield`。沒有 `val`/`var`，也沒有單獨的陳述式。

- 要為中間值命名，請用繫結：`doubled <- Option::some(x * 2)`。
- 在 `do[Result]` 中，`y <- Result::ok(e)`（或 `Result::successful(e)`）等同 `val y = e`；區塊的錯誤型別由其他繫結決定。這只適用於 `onion.Result`，不適用於您自己名為 `Result` 的類別。
- 要執行副作用，請放在 `yield` 區塊中、結果之前。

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

輸出：
```
Valid: 42
42
```

<!-- en: a22c073db5 -->
### 遇到錯誤即中止

任何一步失敗，整個 do 區塊就會中止：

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
## Break 與 Continue

<!-- en: 27e7f3b3b4 -->
### Break 陳述式

提早離開迴圈：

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
### Continue 陳述式

跳到下一次迭代：

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  if i % 2 == 0 {
    continue  // Skip even numbers
  }
  println(i)  // Print odd numbers only
}
```

輸出：`1 3 5 7 9`

<!-- en: 1837eea4d8 -->
### 帶標籤的 Break 與 Continue

迴圈可以帶標籤：`name: while ...`、`name: for ...`、`name: foreach ...` 或 `name: do { ... } while ...`。`break name` / `continue name`（標籤必須與 `break`/`continue` 在同一行）會作用於指定的外層迴圈，而不是最內層的。這是從巢狀迴圈中離開或繼續外層迴圈的唯一方法。引用不屬於任何外層迴圈的標籤會是 `[E0058]`。

`break name` 會完全離開帶標籤的迴圈：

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

輸出：
```
0,0
0,1
0,2
1,0
```

`continue name` 會略過兩個迴圈主體的其餘部分，直接進入帶標籤迴圈的下一次迭代：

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

輸出：
```
0,0
1,0
2,0
```

帶標籤的 `break`/`continue` 也會正確離開它與目標迴圈之間的任何 `synchronized` 區塊和 `try`（包括 try-with-resources）：監視器會釋放、資源會關閉，和正常離開時完全一樣。

<!-- en: f1798268cb -->
## 例外處理

<!-- en: db5b2636c7 -->
### Try-Catch

用 try-catch 區塊處理例外：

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
### 多個 Catch 區塊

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
### 多型別 Catch

用一個處理區塊應付多種例外型別：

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
### Try-With-Resources

在 `try` 後的括號中宣告的資源，會在離開區塊時自動關閉，無論是正常離開或因例外離開。多個資源以宣告的相反順序關閉；`catch`/`finally` 照常搭配：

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

資源的型別需要有 `close(): void` 方法（來自 Java 的 `AutoCloseable` / `Closeable` 可直接使用）。

<!-- en: d81e833c93 -->
### 取得例外資訊

```onion
try {
  val result: Int = 10 / 0
} catch e: ArithmeticException {
  println("Error: " + e.getMessage())
  println("Type: " + e.getClass().getName())
}
```

<!-- en: aae7097a88 -->
## 流程控制的最佳做法

<!-- en: 9d3767a844 -->
### 提早返回

用提早返回減少巢狀：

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
### 守衛子句

及早驗證前提條件：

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
### 避免過深的巢狀

與其使用層層巢狀的條件，不如寫成扁平的程式碼：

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

- [函式](functions.md) - 函式定義與 lambda
- [類別與物件](classes-and-objects.md) - Onion 的物件導向程式設計
- [範例](../examples/basic.md) - 看看流程控制的實際運用
