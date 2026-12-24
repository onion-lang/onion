<!-- en: 81688c829f -->
# 變數與型別

Onion 是靜態型別語言，也就是說，每個變數的型別都在編譯時決定。

<!-- en: a8bc8d5ab9 -->
## 型別標註

區域與頂層的 `val` / `var` 宣告在有初始值時可以省略型別。類別的欄位只有在值本身指出型別時才能省略，例如 `new T(...)` 或字面值。沒有初始值的宣告一定要寫型別：

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val height: Double = 5.8
```

<!-- en: 81438b58a8 -->
## 型別系統

<!-- en: 6833dbbb5d -->
### 基本型別

Onion 支援所有 JVM 基本型別：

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
### 參考型別

<!-- en: b952a1cbbd -->
#### 字串型別

```onion
val message: String = "Hello, World!"
val empty: String = ""
val multiline: String = "Line 1\nLine 2"
```

<!-- en: fcd6f4e79d -->
#### 類別型別

任何 Java 或 Onion 類別都可以當作型別：

```onion
import {
  java.util.ArrayList;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val file: File = new File("data.txt")
```

<!-- en: f70bc322ae -->
#### 介面型別

```onion
import {
  java.util.List;
  java.util.ArrayList;
}

val list: List[String] = new ArrayList[String]()  // Interface type
```

<!-- en: 24f58be676 -->
### List 與 Map 型別

平常使用的是 `List[T]` 與 `Map[K, V]`，兩者都有字面值形式，所以您幾乎不必寫出型別：

```onion
val names = ["ann", "bo"]              // List[String], inferred
val ages  = ["ann": 30, "bo": 25]      // Map[String, Int], inferred

val empty: List[String] = []           // annotate when there is nothing to infer from
val blank: Map[String, Int] = [:]
```

標準函式庫接受並傳回 list，因此在您的程式中流動的就是這些型別。

<!-- en: f0536133f2 -->
### 陣列型別

陣列以 `Type[]` 宣告，主要用來與 Java 溝通：`main(args: String[])`、二進位輸入輸出的 `byte[]`、可變長度引數：

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val n = buffer.length     // .length for an array, .size for a list
```

想用管線時，`args.toList` 會把它轉成 list。

<!-- en: ca815a5208 -->
### Null 型別與可為 null 的型別

`null` 字面值可以指派給參考型別。為了更好的 null 安全，請使用可為 null 的型別（`T?`）：

```onion
// Traditional (allows null implicitly)
val maybeString: String = null
val maybeObject: Object = null

// Recommended: Explicit nullable types
val safeName: String? = null        // Clearly nullable
val definite: String = "hello"      // Cannot be null
val upper: Object? = safeName?.toUpperCase()  // Safe call
```

可為 null 的型別與安全呼叫運算子（`?.`）的詳細說明，請見 [Null 安全](null-safety.md)。

<!-- en: 7dba8e4c01 -->
### 底型別（Nothing）

`Nothing` 是所有型別的子型別，用於不會返回的運算式，例如 `return`、`throw`、`break` 和 `continue`。

<!-- en: 9fe479f218 -->
## 轉型

<!-- en: 7a55f9b963 -->
### 使用 `as` 運算子

用 `as` 轉型運算子在型別之間轉換：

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
### 自動擴大轉換

較小的數值型別會自動轉換成較大的：

```onion
val i: Int = 42
val l: Long = i  // Int → Long (automatic)
val d: Double = l  // Long → Double (automatic)
```

<!-- en: 328f1e44ee -->
### 明確縮小轉換

縮小轉換必須明確寫出：

```onion
val d: Double = 3.14
val i: Int = (d as Int)  // Must use an explicit cast
```

<!-- en: df1b6d5baa -->
## 型別相容性

<!-- en: d5897ab911 -->
### 指派相容性

符合下列情況時，值可以指派給變數：

1. 型別完全相同
2. 值的型別是變數型別的子型別
3. 適用自動擴大轉換（基本型別）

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
## 變數作用域

<!-- en: 73b57e1291 -->
### 區域變數

在方法或區塊中宣告的變數：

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
### 欄位

用 `val` / `var` 宣告欄位，並以 `this.field` 存取：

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
### 靜態變數

靜態成員屬於類別，不屬於實例：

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
### 多個檔案中的頂層值

專案中的檔案可以用名稱看到彼此的頂層 `val` 與 `var`，和函式一樣：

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

- **被執行的檔案**會依序求出它的值，與它的其他陳述式交錯進行。
- **其他檔案**則在讀取其中某個值的函式、方法或類別即將被使用之前，一次求出所有的值。它的其他陳述式不會執行，而 `args` 在那裡是空的。
- 檔案自己的名稱優先。若另外兩個檔案都宣告了同一個名稱，就是 E0002。
- `var` 可以由 `src/` 的其他檔案設定。`tests/` 中的測試只能讀取它。
- 當不同檔案中的兩個值互相需要對方的型別時，請寫出其中一個的型別：`val limit: Int = ...`。

已編譯函式庫的函式與值會隨模組一起匯入。它的 `var` 是唯讀的：

```onion
import { geo.* }          // the library has `module geo`

println(area(3, 2))       // a top-level function of geo
println(names.size)       // a top-level value of geo
```

- 您自己專案的名稱優先，靜態匯入也優先。`max(1, 2)` 仍然是每個檔案都會匯入的 `Math::max`；要用函式庫的，請寫 `geoMain::max(1, 2)`。
- 兩個匯入的函式庫都有的名稱會找不到。請寫出它的類別：`geo.on` 中的 `area` 寫成 `geoMain::area(3, 2)`。
- `internal def` 讓函式只留在自己的模組內。

<!-- en: 16601c5aae -->
## 型別推論

Onion 由初始值推論區域或頂層 `val` / `var` 的型別。類別的欄位必須寫出型別，除非值本身已指出型別，例如 `new T(...)` 或字面值：

```onion
// With explicit type
val name: String = "Alice"

// Inferred from the initializer
val age = 30         // Int
var greeting = "Hi"  // String
```

<!-- en: debba09019 -->
## 解構宣告

`val (a, b) = expr` 會把名稱依位置繫結到記錄的各個元件（或透過 getKey/getValue 繫結到 `Map.Entry`）。`var` 讓這些繫結可變。初始值只求值一次；數量不符是編譯錯誤。

```onion
record Point(x: Int, y: Int)

val (a, b) = new Point(1, 2)   // a = 1, b = 2
var (mx, my) = new Point(7, 8)
mx = mx + 1
```

`List` 和陣列依索引拆開。長度少於名稱數量時會擲出例外：

```onion
val (key, value) = "name=Alice".split("=", 2)   // key = "name", value = "Alice"
```

`_` 會忽略一個值，要用幾次都可以：`val (_, _, year) = date.split("/")`。`foreach`（[流程控制](control-flow.md)）和[尾隨 lambda](lambda-expressions.md#trailing-lambdas) 也用同樣的方式拆開值。

<!-- en: 770dc7d410 -->
## 泛型型別（Java 泛型）

使用 Java 泛型型別時，以 `[]` 指定型別參數：

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
}

val list: ArrayList[String] = new ArrayList[String]
val map: HashMap[String, Int] = new HashMap[String, Int]
```

<!-- en: b3a86918f8 -->
### 基本型別作為型別引數

型別引數可以是基本型別（例如 `Int`）。Onion 使用 JVM 的型別抹除，因此基本型別的引數會在呼叫邊界裝箱與拆箱：

```onion
val list: ArrayList[Int] = new ArrayList[Int]
list.add(1)
val x: Int = list.get(0)
```

<!-- en: 87b300482b -->
### 型別引數的不變性

型別引數是**不變的**：即使 `Dog` 是 `Animal` 的子型別，`Box[Dog]` 也*不能*指派給 `Box[Animal]`。這可以防止堆積污染（否則透過 `Box[Animal]` 就能存入不是 `Dog` 的東西）。只有完全相同的參數化才相容：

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

不變性適用於型別*引數*；泛型類別本身仍遵循一般的子型別關係（例如 `ArrayList[String]` 是 `List[String]`）。

<!-- en: 7cf480db6d -->
## 函式型別

函式以 `Function0` 到 `Function10` 介面表示：

```onion
val func: (Int) -> Int = (x: Int) -> { return x * 2; }
val result: Int = func(5)  // 10
```

目標函式型別已知時，lambda 參數可以省略型別。沒有明確寫出函式型別時，傳回型別由主體推論。

- `Function0` - 沒有參數
- `Function1` - 一個參數
- `Function2` - 兩個參數
- ……一直到 `Function10`

<!-- en: 13405cb5bd -->
## 下一步

- [Null 安全](null-safety.md) - 可為 null 的型別與安全呼叫運算子
- [流程控制](control-flow.md) - if、while、for、match
- [函式](functions.md) - 函式定義與 lambda
- [類別與物件](classes-and-objects.md) - 物件導向程式設計
