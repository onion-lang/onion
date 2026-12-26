<!-- en: cd444f31cc -->
# 基本語法

本指南介紹 Onion 程式語言的基礎語法元素。

<!-- en: 5adaacd267 -->
## 註解

註解的寫法和 C、Java 相同：

```onion
// Single-line comment

/*
 * Multi-line comment
 * Spans multiple lines
 */
```

<!-- en: e68ef70099 -->
## 變數

<!-- en: cec8d298e8 -->
### 變數宣告

變數以 `val`（不可變）或 `var`（可變）宣告。有初始值時，區域宣告可以省略型別；否則請寫出型別：

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val price: Double = 19.99
val isActive: Boolean = true
```

指派會更新既有的變數，不會宣告新的變數。

<!-- en: 539baab165 -->
### 命名慣例

- 變數名稱使用 camelCase：`firstName`、`totalCount`
- 類別名稱使用 PascalCase：`Person`、`Calculator`
- 欄位以 `this.field` 存取

<!-- en: 0ecddfbb00 -->
## 基本型別

Onion 支援標準的 JVM 基本型別：

| 型別 | 說明 | 範例 |
|------|-------------|---------|
| `Int` | 32 位元整數 | `42` |
| `Long` | 64 位元整數 | `42L` |
| `Double` | 64 位元浮點數 | `3.14` |
| `Float` | 32 位元浮點數 | `3.14f` |
| `Boolean` | true 或 false | `true`, `false` |
| `Char` | 單一字元 | `'A'` |
| `Byte` | 8 位元整數 | `127` |
| `Short` | 16 位元整數 | `1000` |

<!-- en: 21c8d3ed4c -->
## 字面值

<!-- en: 8f0a5f2ffa -->
### 字串字面值

```onion
val greeting: String = "Hello, World!"
val multiline: String = "Line 1\nLine 2\nLine 3"
val withQuotes: String = "She said \"Hello\""
```

<!-- en: f10f5ce3bc -->
### 數字字面值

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

任何數字字面值都可以用底線分組：

```onion
val million = 1_000_000
val mask = 0xFF_FF
val flags = 0b1010_1010
val precise = 1_234.5
```

<!-- en: 19b7c161e6 -->
### 字元字面值

```onion
val letter: Char = 'A'
val newline: Char = '\n'
val tab: Char = '\t'
```

<!-- en: c9c81d809b -->
### 布林字面值

```onion
val isTrue: Boolean = true
val isFalse: Boolean = false
```

<!-- en: 9b8083ba20 -->
### Null 字面值

```onion
val nullable: String? = null   // null needs a nullable type (W0012 otherwise)
```

<!-- en: e844bf426f -->
## 運算子

<!-- en: d827676d34 -->
### 算術運算子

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
### 比較運算子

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
### 邏輯運算子

```onion
val a: Boolean = true
val b: Boolean = false

a && b  // false (logical AND)
a || b  // true  (logical OR)
!a      // false (logical NOT)
```

<!-- en: 9f815a4008 -->
### 指派運算子

```onion
var x: Int = 10

x = 20       // Simple assignment
x += 5       // Add and assign
x -= 3       // Subtract and assign
x *= 2       // Multiply and assign
```

<!-- en: 960869a9b6 -->
### 遞增／遞減

```onion
var count: Int = 0
count++      // 1
count--      // 0
```

<!-- en: 49522c30ca -->
### 轉型運算子

`as` 關鍵字用來轉型。要接著呼叫方法時，請加上括號：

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
### List 附加運算子

`<<` 運算子把元素附加到 list：

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "First"
list << "Second"
list << "Third"
```

對於 `StringBuilder`，`sb << "text"` 就是 `sb.append("text")`。

<!-- en: 370d505098 -->
## List 與 Map

在方括號之間寫出 list。這是您最常用的形式：標準函式庫接受並傳回 list，從不使用陣列。

```onion
val colors = ["red", "green", "blue"]
val scores = [95.5, 87.3, 91.0]
val empty: List[String] = []          // annotate when there is nothing to infer from
```

用 `[]` 讀寫元素，用 `.size` 取得大小：

```onion
val first = colors[0]      // "red"
val n = colors.size        // 3
```

map 字面值把鍵與值配對：

```onion
val ages = ["alice": 30, "bob": 25]
val lookup = ages["alice"]            // 30
val nothing: Map[String, Int] = [:]   // the empty map
```

List 內建管線，所以您很少需要索引：

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

完整內容請見[集合](collections.md)。

<!-- en: 38e2caa951 -->
### 陣列

陣列是存在的，但只有一個地方需要它：與 Java 溝通。常見的情況是 `main(args: String[])`、二進位輸入輸出的 `byte[]`，以及可變長度引數。

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val length: Int = buffer.length   // .length, not .size — arrays are the Java type
```

想用管線時，`args.toList` 會把陣列轉成 list。

<!-- en: 0c077656c3 -->
## 運算式

<!-- en: de218e72f2 -->
### 算術運算式

```onion
val result: Int = (10 + 5) * 2 - 3  // 27
val average: Double = (10 + 20 + 30) / 3.0
```

<!-- en: 3e077f50a5 -->
### 字串串接

```onion
val firstName: String = "Alice"
val lastName: String = "Smith"
val fullName: String = firstName + " " + lastName

val age: Int = 30
val message: String = "I am " + age + " years old"
```

<!-- en: 908c534a10 -->
### 方法呼叫

```onion
// Static method call
println("Hello")

// Instance method call
val text: String = "hello"
val upper: String = text.toUpperCase()
val len: Int = text.length
```

<!-- en: dc8be68e44 -->
### 建立物件

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
val array: String[] = new String[10]
val grid: Int[][] = new Int[2][3]    // 2 rows of 3
val rows: Int[][] = new Int[3][]     // 3 rows, each null until assigned
rows[0] = new Int[5]
```

<!-- en: 8f9ed94d94 -->
## 區塊元素

<!-- en: 3696e3efff -->
### 區塊中的運算式

任何運算式都可以直接寫在區塊中：

```onion
println("Hello")
var x: Int = 10
x = x + 1
```

<!-- en: e3a0c4c627 -->
### 區塊運算式

區塊以大括號包住：

```onion
{
  val temp: Int = 5
  println(temp)
  // temp is only visible in this block
}
```

<!-- en: e46e696e3c -->
## 作用域與可見性

<!-- en: 8b461c4c61 -->
### 區域變數

在方法或區塊中宣告的變數，只在該作用域內有效：

```onion
def method: void {
  val local: Int = 10
  // local is only visible here
}
```

<!-- en: f21919d478 -->
### 欄位

欄位以 `val` / `var` 宣告，並以 `this.field` 存取：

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
### 存取修飾

成員預設是私有的。用 `public:` 標示公開成員：

```onion
class Person {
  val ssn: String = "000-00-0000"  // Private by default

  public:
    val name: String = "Alice"  // Public

    def getName: String = this.name  // Public method
}
```

<!-- en: 2354489eaa -->
## 介面

介面宣告沒有主體的方法簽章。整個介面可以寫在一行，沒有主體的方法後面也可以在同一行接上結尾的 `}`：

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
## 模組系統

<!-- en: ad86c77e93 -->
### 匯入

匯入要在 Onion 程式碼中使用的 Java 類別：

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
### 完整名稱

您也可以不匯入，直接使用完整名稱：

```onion
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
```

<!-- en: c5077a3cc8 -->
## 下一步

- [變數與型別](variables-and-types.md) - 深入了解型別系統
- [流程控制](control-flow.md) - 條件與迴圈
- [函式](functions.md) - 函式定義與 lambda
