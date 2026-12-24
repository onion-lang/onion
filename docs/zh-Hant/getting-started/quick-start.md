<!-- en: 1b80019c20 -->
# 快速入門

本指南介紹 Onion 的基本功能，讓您很快就能上手。

<!-- en: 60cd8713c2 -->
## 變數與型別

Onion 是靜態型別語言。區域的 `val` / `var` 宣告可以寫型別標註，有初始值時也可以省略：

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
## 流程控制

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
### While 迴圈

```onion
var i: Int = 0
while i < 5 {
  println(i)
  i = i + 1
}
```

<!-- en: 387dcc6b5a -->
### For 迴圈

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println("Count: " + i)
}
```

<!-- en: e8f96be3f1 -->
### Foreach 迴圈

```onion
val names: java.util.List[String] = ["Alice", "Bob", "Charlie"]
foreach name: String in names {
  println("Hello, " + name)
}
```

<!-- en: 8ad39685c3 -->
### Match（模式比對）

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
## 函式

<!-- en: 5551b8c5bd -->
### 基本函式

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("World")
println(message)
```

<!-- en: ef684bfe77 -->
### Lambda 運算式

```onion
// Lambda syntax: (params) -> { body }
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val result: Int = add(5, 3)  // 8
println(result)
```

<!-- en: 6700d53fb5 -->
### 有多個參數的函式

```onion
def multiply(a: Int, b: Int): Int = a * b

println(multiply(6, 7))  // 42
```

<!-- en: 6985cd4223 -->
## List 與 Map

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

管線是內建的，所以您很少需要索引：

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

標準函式庫接受並回傳 List。陣列是為了與 Java 溝通而存在的，例如 `main(args: String[])` 與 `byte[]`；List 用 `.size` 的地方，陣列用 `.length`。

<!-- en: 42b1456afd -->
## 類別與物件

<!-- en: 68d284783b -->
### 基本類別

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

重點：
- 透過 `this.field` 存取欄位
- 成員預設為私有
- 用 `public:` 標示公開成員
- `def this` 宣告建構子

<!-- en: 7f72ddf620 -->
### 繼承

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

語法：
- `class Child extends Parent` - 擴充類別
- `class Impl conforms Interface` - 實作介面
- `class Multi extends Parent conforms Interface` - 兩者兼具
- `forward val m: Interface` - 委派給 `m`，自動實作 `Interface`

<!-- en: b5ca04976f -->
## Java 互通

Onion 可以無縫使用 Java 函式庫：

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
### 常用的 Java 類別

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
## 例外處理

```onion
try {
  val value: Int = JInteger::parseInt("not a number")
  println(value)
} catch e: NumberFormatException {
  println("Invalid number format: " + e.getMessage)
}
```

<!-- en: 7d8adcd05c -->
## 型別轉換

使用 `as` 關鍵字轉換型別。要接著呼叫方法時，請加上括號：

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
## 模組系統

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
## Shape：讀取雜亂的資料

這是 Onion 與上述語言不同的地方。`shape` 子句描述文字與記錄如何對應，兩個方向都來自這一份描述：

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

讀取會回傳 `Outcome`：一個值，或者無法得到值的**每一個**原因：

```onion
val o = Pt::text().parse("3,x")
if o.isOk() { println(o.get().x()) }
else        { println(o.describe()) }
// <input>:1: : expected match of /(-?\d+),(-?\d+)/, found 3,x
```

失敗訊息知道自己來自何處、原本期待什麼。`null` 兩者都說不出來。

讀取許多行時，失敗的行會保留下來，而不是被丟棄：

```onion
val each = file"points.txt".eachLine(Pt::text())
println(Outcome::values(each).size + " read, " + Outcome::defects(each).size + " not")
```

上面的 `ensures result` 不是註解。編譯器在建置時會以樣本值執行 `roundtrip`，結果為 false 就是編譯錯誤。請見 [Shape 指南](../guide/shapes.md)。

<!-- en: 3985b147e9 -->
## 下一步

- [Shape](../guide/shapes.md) - 與眾不同的部分：邊界、`Outcome`、可逆性
- [語言指南](../guide/overview.md) - 深入了解語言功能
- [範例](../examples/overview.md) - 更多完整的範例程式
- [工具參考](../tools/compiler.md) - 了解編譯器選項
