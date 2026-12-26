<!-- en: a8d8d8ed39 -->
# Null 安全

Onion 提供受 Kotlin 啟發的 null 安全功能，幫助您在編譯時就避開 `NullPointerException`。

<!-- en: 13e59bea01 -->
## 可為 null 的型別

Onion 的型別預設不能存放 `null`。要允許 `null`，請加上 `?` 後綴：

```onion
// Non-nullable: not meant to hold null
val name: String = "Alice"
// val name: String = null  // W0012 warning — see "Null Literal Checking" below

// Nullable: can be null
val maybeName: String? = null  // OK
val anotherName: String? = "Bob"  // Also OK
```

把 `null` 字面值指派給不可為 null 的型別，得到的是**警告**而不是錯誤，這樣在一般 JVM 程式碼中仍可使用 `null`，例如 `val anything: Object = null`。其中的取捨，以及如何在您自己的建置中把它變成錯誤，請見[檢查 null 字面值](#null-literal-checking-w0012)。

<!-- en: c8678c83ac -->
### 型別相容性

- `T` 可以轉成 `T?`（擴大）
- `T?` **不能**轉成 `T`（必須明確處理）

```onion
val s: String = "hello"
val nullable: String? = s  // OK: String → String?

val maybeS: String? = "world"
// val nonNull: String = maybeS  // Compile error: String? → String
```

<!-- en: 9b752e24eb -->
## 安全呼叫運算子（`?.`）

安全呼叫運算子讓您安全地存取可能為 null 的值的方法或屬性。目標為 `null` 時，整個運算式傳回 `null`，而不是擲出例外。

<!-- en: 71bac31eb8 -->
### 基本用法

```onion
val s: String? = null
val upper: Object? = s?.toUpperCase()  // Returns null, no exception!

val s2: String? = "hello"
val upper2: Object? = s2?.toUpperCase()  // Returns "HELLO"
```

<!-- en: 80bcb9f4c4 -->
### 帶引數的方法呼叫

```onion
val s: String? = "hello world"
val sub: Object? = s?.substring(0, 5)  // Returns "hello"

val nullS: String? = null
val nullSub: Object? = nullS?.substring(0, 5)  // Returns null
```

<!-- en: 6b8bf7b61a -->
### 對不可為 null 的型別使用安全呼叫

不可為 null 的型別也可以用 `?.`（不過用處不大，因為它們不會是 `null`）：

```onion
val s: String = "hello"
val upper: Object? = s?.toUpperCase()  // Works, returns "HELLO"
```

<!-- en: 1923018995 -->
## 搭配 Elvis 運算子（`?:`）

安全呼叫運算子很適合搭配 Elvis 運算子來提供預設值：

```onion
val name: String? = null

// If name is null, use "unknown"
val displayName: String = name ?: "unknown"

// Chain safe call with Elvis
val s: String? = null
val upper: String = s?.toUpperCase() ?: "DEFAULT"  // Returns "DEFAULT"

val s2: String? = "hello"
val upper2: String = s2?.toUpperCase() ?: "DEFAULT"  // Returns "HELLO"
```

<!-- en: e455a1c483 -->
### Elvis 與可為 null 的基本型別

Elvis 運算子也適用於可為 null 的*基本*型別。結果是拆箱後的基本型別，因此可以直接指派給不可為 null 的 `Int`、`Long`、`Double` 等：

```onion
val n: Int? = null
val v: Int = n ?: -1        // -1

val m: Int? = 42
val w: Int = m ?: -1        // 42
```

它和傳回基本型別的方法的安全呼叫很搭：呼叫得到裝箱的 `Integer?`，接收者為 `null` 時由 `?:` 提供基本型別的替代值：

```onion
val s: String? = null
val len: Int = s?.length() ?: -1    // -1 (s is null)

val s2: String? = "hello"
val len2: Int = s2?.length() ?: -1  // 5
```

<!-- en: a7cf810943 -->
### 不同型別的替代值

值與替代值會取兩者共有的型別：

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

val circles: Map[String, Circle] = [:]
val shape: Shape = circles["a"] ?: new Square(2)

val found: Option[Circle] = Option::none()
val other: Shape = found.getOrElse(new Square(2))
```

- `orElse`、`orElseGet`、`recover` 和 `recoverWith` 也是如此，適用於 `Option`、`Result`、`Outcome` 或 `Future`。
- 空的字面值會採用值的型別：對 `Map[String, List[Int]]` 寫 `m[key] ?: []`，得到的是 `List[Int]`。
- 兩個型別的共同點若只有 `Object`，就是錯誤：`?:` 是 E0001，方法是 E0005。

<!-- en: 68d181a7ae -->
### Elvis 右側的控制運算式

`?:` 的右側可以是任何運算式，包括 `throw` 和 `return` 等控制運算式。因此在缺少值時，`?:` 可以簡潔地立即失敗或提早離開：

```onion
def firstName(s: String?): String {
  // If s is null, throw instead of producing a value
  val name: String = s ?: throw new RuntimeException("nil")
  return name
}

def lenOrDefault(s: String?, default: Int): Int {
  // If s is null, return early from the method
  val v: String = s ?: return default
  return v.length()
}
```

在迴圈中，`continue` 跳過缺少的值，`break` 結束迴圈：

```onion
def total(prices: List[Int?]): Int {
  var sum = 0
  foreach p in prices {
    val price = p ?: continue
    sum += price
  }
  return sum
}
```

<!-- en: 52352b7af3 -->
## 用 `if` 檢查 null

您可以用一般的 `if` 陳述式檢查 `null`：

```onion
val name: String? = getUserName()

if name != null {
  // Inside this block, we know name is not null
  println("Hello, " + name)
} else {
  println("Hello, guest")
}
```

<!-- en: b2942c4ee0 -->
### 否定的條件

`!(cond)` 會對調被窄化的分支，適合提早離開的寫法：

```onion
def f(s: String?): String {
  if !(s != null) {
    return "nil"
  } else {
    return "n" + s.length()   // s narrowed to String here
  }
}

if !(o is String) { return "not a string" }
```

<!-- en: 6b01bf0b7b -->
### 可為 null 欄位的智慧轉型

null 檢查不只窄化區域變數，也會窄化不可變（`val`）的可為 null 欄位。在 `if field != null { ... }` 區塊中，型別為 `T?` 的 `val` 欄位會當成 `T`，因此可以直接呼叫它的方法：

```onion
class Person {
  val name: String?
public:
  def this(name: String?) { this.name = name }
  def nameLength(): Int {
    if name != null {
      return name.length()   // name narrowed to String here
    } else {
      return -1
    }
  }
}

println(new Person("Alice").nameLength())  // 5
println(new Person(null).nameLength())     // -1
```

可變（`var`）欄位**不會**窄化，因為它的值在檢查與使用之間可能改變（這樣寫會是 E0041）。請先存進區域的 `val`，區域變數一定會窄化：

```onion
class Counter {
  var label: String?
public:
  def this(label: String?) { this.label = label }
  def show(): Int {
    val l = label            // snapshot into a local val
    if l != null {
      return l.length()      // l narrowed to String
    } else {
      return -1
    }
  }
}

println(new Counter("hi").show())   // 2
println(new Counter(null).show())   // -1
```

可變（`var`）的**區域變數**也會窄化，只要它在檢查與使用之間沒有重新指派。因此只指派一次，或只在別處重新指派的 `var`，在需要的地方仍會窄化：

```onion
def firstNonEmpty(lines: List[String]): String {
  var found: String? = null
  foreach line: String in lines {
    if found == null && line.length() > 0 {
      found = line
    }
  }
  if found != null {
    return found            // found (a var) narrowed to String here
  }
  return "(none)"
}
```

在檢查過的分支中，窄化會持續到變數重新指派為止。可能重新指派它的陳述式（巢狀的 `if`、迴圈）會結束後續的窄化：

```onion
var shortest: String? = null
foreach s: String in words {
  if shortest == null {
    shortest = s
  } else {
    if shortest.length() > s.length() { shortest = s }   // narrowed in the condition
    // shortest is String? again here: the `if` above may have reassigned it
  }
}
```

這也涵蓋讀取迴圈的慣用寫法 `while (line = next()) != null { ... }`，其中 `line` 在迴圈主體的開頭就已窄化。在使用*之後*重新指派不會取消窄化，但被閉包捕捉的 `var` 在閉包中仍是可為 null 的，因為閉包可能在變數改變之後才執行。

<!-- en: 8944988a39 -->
### 檢查另一個值裡面的值

對於記錄的元件和 `val` 欄位，只要是經由不會改變的值取得，檢查同樣有效：

```onion
record Address(city: String?)
record User(name: String, address: Address?)

def label(u: User): String {
  if u.address()?.city() != null {
    return u.address().city().toUpperCase()   // neither is null here
  }
  return "unknown"
}

println(label(new User("Ann", new Address("Oslo"))))   // OSLO
println(label(new User("Bob", null)))                  // unknown
```

- `x?.a() != null` 也表示 `x` 不是 null。
- `is` 的作用相同：在 `if e.left() is Num` 之後，`e.left()` 是 `Num`。
- 路徑的起點是從不重新指派的區域變數、`this`，或頂層的 `val`。
- 途中若有 `var`，或您自己寫的方法，路徑就到此為止，因為第二次讀取的結果可能不同。請把值存進 `val`，再檢查它。

<!-- en: 4078164b5b -->
### null 檢查在哪裡窄化

凡是控制流程保證被檢查的值不是 null 的地方，null 檢查都會窄化，不只是 `if` 的 `then` 分支。以下全都會窄化 `x`：

```onion
if x != null && x.length() > 0 { ... }   // right operand of && (x is non-null there)
val ok = x == null || x.length() == 0    // right operand of || (x is non-null when the left is false)
while x != null { x.length() }           // while body (runs only when x != null)
for var i: Int = 0; x != null; i = i + 1 { x.length() }   // for body, same reason
v match { case s if s != null => s.length() ... }        // a case body, guarded by its `if`
```

`while`/`for` 的窄化會依循流程，因此慣用的指標前進迴圈可以運作：在前進*之前*的使用已窄化，重新指派則從那一點起取消窄化：

```onion
var cur: Node? = head
while cur != null {
  visit(cur.value)   // cur narrowed to Node here
  cur = cur.next     // advance; narrowing cleared past this point
}
```

以 `if x == null || cond { return }` 把關時，沒有返回的那條路徑上 `x` 會窄化，所以提早返回之後 `x` 就不是 null。

<!-- en: 80f3035ead -->
## 安全呼叫的傳回型別

安全呼叫運算式的傳回型別一定可為 null（`T?`），因為目標為 `null` 時它會傳回 `null`：

```onion
val s: String? = "hello"

// toUpperCase() returns String, but s?.toUpperCase() returns String?
val upper: Object? = s?.toUpperCase()
```

基本型別的傳回值會裝箱（例如 `Int` 變成 `Integer?`）：

```onion
val s: String? = "hello"
val len: Object? = s?.length()  // Returns boxed Integer (5), not primitive int
```

<!-- en: b60765a699 -->
## 完整範例

```onion
class Main {
public:
  static def main(args: String[]): void {
    // Nullable type declaration
    val maybeString: String? = null
    println("maybeString is null: " + (maybeString == null))

    val definiteString: String? = "hello"
    println("definiteString is null: " + (definiteString == null))

    // Safe call returns nullable result
    val upper: Object? = definiteString?.toUpperCase()
    if upper != null {
      println("Upper: " + upper)
    }

    // Safe call on null returns null
    val nullResult: Object? = maybeString?.toUpperCase()
    if nullResult == null {
      println("nullResult is null as expected")
    }

    // Safe call with arguments
    val sub: Object? = definiteString?.substring(0, 3)
    if sub != null {
      println("Substring: " + sub)
    }
  }
}
```

輸出：
```
maybeString is null: true
definiteString is null: false
Upper: HELLO
nullResult is null as expected
Substring: hel
```

<!-- en: 91bed560e6 -->
## 最佳做法

1. **優先使用不可為 null 的型別** - 只有當 `null` 是有意義的值時才用 `T?`
2. **用 `?.` 串接** - 以安全呼叫鏈避免巢狀的 null 檢查
3. **用 `?:` 提供預設值** - 以 Elvis 運算子給出合理的預設值
4. **及早檢查** - 在函式邊界驗證可為 null 的輸入

<!-- en: 8795fd3e66 -->
## 與其他語言比較

| 功能 | Onion | Kotlin | Java |
|---------|-------|--------|------|
| 可為 null 的型別 | `T?` | `T?` | `@Nullable T` |
| 安全呼叫 | `?.` | `?.` | N/A |
| 安全索引 | `?[i]` | N/A | N/A |
| Elvis 運算子 | `?:` | `?:` | N/A |
| 非 null 斷言 | `!!` | `!!` | N/A |

<!-- en: c277914bf8 -->
## 檢查 null 字面值（W0012）

把 `null` 字面值指派給不可為 null 的型別會發出警告：

```onion
val s: String = null     // W0012: declare as String? or avoid null
val ok: String? = null   // fine
```

警告涵蓋宣告、指派、引數與傳回值。用 `--warn error` 可把它升級為錯誤，用 `--Wno null-to-non-nullable` 可將它關閉。

Java 的 API 不會檢查，因為編譯器不知道它們是否接受 null：

- Java 方法傳回的值。
- 傳給 Java 方法的 `null` 引數：`String::format("%s", null)` 和 `Http::encodeUrl(null)` 不會發出警告。
- 但參數若是接收者自己的型別引數則例外：對 `List[String]` 寫 `xs.add(null)` 會發出警告，因為 `String` 是您選的。該型別引數是基本型別時，則是錯誤（E0000）而不是警告：對 `List[Int]` 寫 `xs.add(null)`、對 `(Int) -> T` 寫 `f(null)`。`Int` 絕不會是 null；要存放 `null`，請把型別引數寫成 `Int?`（`List[Int?]`）。

以 Onion 撰寫的方法會發出警告，即使它是分開編譯的（專案的 `tests/` 呼叫 `src/`，或 Onion 函式庫的 jar）。

<!-- en: db52893ae6 -->
### 為什麼是警告而不是錯誤

這裡寫的值在編譯時就確定是 `null`，之後取用它必定會發生 `NullPointerException`，看起來當成錯誤會更好。之所以是警告，是因為同一項檢查涵蓋的好幾個地方，`null` 也是*正當*的值：

- `val anything: Object = null`，這是一般的 JVM 程式碼。
- 型別只是型別變數 `T` 的欄位或區域變數，沒有實例時 `null` 是唯一可用的值（請見 issue #283）。

我們試過把它當成錯誤，但放棄了：12 個測試套件中有 23 個測試因此失敗，而且幾乎都是上述的正當用法，不是潛在的 NPE。如果您自己的程式碼沒有這類情況，`--warn error` 能讓您的建置採用嚴格的行為，而不會強加在 Java 互通上。

如果只想在最重要的地方嚴格，請避免在不可為 null 的*宣告*中使用 `null`（`val s: String = null`），日後意外的 NPE 就是由這種寫法產生的；把 `null` 留給文件明確說明可接受它的 API 引數。

<!-- en: 9114c028bc -->
## 對可為 null 的型別，`==` 是 null 安全的值相等

即使運算元在靜態上可為 null，`==` 仍是**值相等**（等同 `java.util.Objects.equals`）。兩者皆為 null 時相等，只有一個是 null 時不相等，其餘則以 `equals` 比較。**不必先檢查 null：**

```onion
def compute(): String? = null

class Test {
public:
  static def main(args: String[]): void {
    val a: String? = compute()
    if a == "expected" { println("match") } else { println("no match") }
  }
}
```

輸出：
```
no match
```

即使型別沒有寫 `?` 也一樣。鍵不存在時 `Map` 會給出 `null`，Java 方法也可能如此：

```onion
val ages: Map[String, Int] = ["ann": 30]
println(ages["bob"] == 30)        // false
println(ages["bob"] != 30)        // true
```

需要比較參考同一性而非值相等時，請使用 `===`。

<!-- en: 8ead6d8f65 -->
## 安全索引（`?[]`）與非 null 斷言（`!!`）

`xs?[i]` 對可為 null 的接收者取索引：`xs` 為 null 時得到 null，否則得到元素（擴大為可為 null）。適用於陣列、`List` 和 map，並可與 `?.` 串接：

```onion
val xs: List[String]? = loadOrNull()
val first = xs?[0]
val rest = xs?[1..]       // a slice works the same way
val len = names?[0]?.length()
```

`expr!!` 斷言該值不是 null：靜態型別去掉一層可為 null 的性質；若值其實是 null，就在斷言處擲出 `NullPointerException`。請優先使用 `?.`、`?:` 或 null 檢查；只有當您比型別系統更清楚時才用 `!!`：

```onion
val s: String? = definitelyThere()
println(s!!.length())
```

<!-- en: 79d0d76a16 -->
## 能區分 null 的泛型

型別參數與可為 null 性質的互動方式和 Kotlin 相同。

<!-- en: 0c5f5f41e0 -->
### 單獨的 `[T]` 包含可為 null 的型別

沒有寫上限的型別參數，`String` 和 `String?` 都可以作為型別引數：

```onion
class Box[T] {
  val item: T
public:
  def this(item: T) { this.item = item }
  def get(): T { return this.item }
}

val maybe: String? = null
val box = new Box[String?](maybe)   // OK: T := String?
val out: String? = box.get()
```

由於 `T` 可能以可為 null 的型別具現化，在泛型主體中不能直接取用型別 `T` 的值（E0057）：

```onion
def show(): String {
  return this.item.toString()       // E0057: item may be null
}
```

請使用安全呼叫、Elvis 運算子或 null 檢查，也就是用於 `T?` 的同一套工具：

```onion
def safe(): String? { return this.item?.toString() }
def fallback(): String { return (this.item ?: "fb").toString() }
def checked(): String {
  val it = this.item
  if it != null { return it.toString() } else { return "<null>" }
}
```

<!-- en: a44d492030 -->
### `[T extends B]` 讓 T 不可為 null

寫出上限會把參數限制為不可為 null 的型別：可為 null 的型別引數會被拒絕，在主體中則可以自由取用 `T` 的值：

```onion
class Sorted[T extends Comparable] {
  val item: T
public:
  def this(item: T) { this.item = item }
  def show(): String { return this.item.toString() }  // OK
}

new Sorted[String]("ok")      // OK
new Sorted[String?](maybe)    // E0000: String? does not satisfy the bound
```

`[T extends Object]` 也是如此；與單獨的 `[T]` 不同，它會拒絕可為 null 的引數。

<!-- en: 7c8dbbb534 -->
### `[T extends B?]` 有上限，但重新允許 null

```onion
class Cache[T extends Comparable?] { ... }   // accepts String and String?
```

<!-- en: 9a1ed86a39 -->
### 推論

型別引數推論會在引數需要時繫結可為 null 的型別，並合併混合的情況：

```onion
static def first[T](a: T, b: T): T { return a }

first(maybe, "solid")   // T := String?  (String? + String merge)
```

來自 Java 類別的型別變數是*平台*參數：它們是否可為 null 是未知的，因此接受可為 null 的引數，也仍可直接取用（與其他地方對待 Java 值的方式一致）。

<!-- en: ca7fb99e77 -->
### 拆箱可能為 null 的值（W0015）

把 null 拆箱成 `Int` 會擲出例外，因此會發出警告，除非該值或讀取它的集合是由 Onion 產生的：

```onion
def f(n: Int): Int = n
val made = [1, 2]
val java = Arrays::asList(new Integer[2])   // holds two nulls

f(made[0])          // no warning
f(java[0])          // W0015: Java made the list
f(["a": 1]["b"])    // W0015: a lookup that finds nothing is null
```

請用預設值或檢查來處理：

```onion
f(java[0] ?: 0)
val n = java[0]
if n != null { f(n) }
```

- 一定會警告：以 null 表示「這裡沒有東西」的查詢（`map[k]`、`Map.get`、`Deque.poll()`）。
- 讀取元素（`xs[i]`、`List.get`、`Iterator.next`、`Map.Entry.getValue`）則取決於集合。型別標註不會改變這一點：`val l: List[Int] = Arrays::asList(..)` 仍是 Java 產生的 list。
- 宣告為 `List[Int]` 的參數、欄位或方法結果，直接從中讀取元素時會被信任。傳遞 Java 的 list 之前，請先檢查它。
- 檢查對區域變數有效。請先把欄位或頂層的 `var` 讀進 `val`。
- 對 `List[Int]` 寫 `xs.add(null)` 無法編譯。但拿到這個 list 的 Java 程式碼仍可能放入 null，而從 `xs` 讀取時不會對此發出警告。

<!-- en: f39894bfc6 -->
### 可能傳回 null 的函式庫呼叫

標準函式庫中以 null 表示「這裡沒有東西」的呼叫，其型別可為 null。未經檢查就使用結果會是 E0070：

```onion
def agent(req: Server.Request): String = req.header("User-Agent") ?: "unknown"

def port(config: Object): Int = Json::getInt(config, "port") ?: 8080
```

| 何時為 null | 呼叫 |
|---|---|
| 標頭、選項或路徑不存在 | 伺服器請求或回應的 `header(name)`、`Args` 的 `option(name)`、`Config::get` |
| 鍵不存在，或其值是別的型別 | `Json::get`、`getString`、`getInt` 等取值方法、`asObject`、`asArray` |
| 文字無法剖析 | `Json::parseOrNull`, `Yaml::parseOrNull`, `Toml::parseOrNull`, `Xml::parseOrNull` |
| 沒有更多可讀的內容 | `Net` 的 `readLine()`，channel 的 `receive()` 與 `receiveTimeout(n)` |
| 沒有值 | `orNull()`、`minOrNull()`、`maxOrNull()`，以及 `Json::value` 的 `asString()` 和 `raw()` |

`Json::parse` 的型別是單純的 `Object`，但文件 `null` 會剖析為 null。

<!-- en: d073f7005b -->
## 下一步

- [流程控制](control-flow.md) - if、while、for、match
- [函式](functions.md) - 函式定義與 lambda
- [變數與型別](variables-and-types.md) - 型別系統總覽
