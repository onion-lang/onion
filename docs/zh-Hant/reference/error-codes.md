<!-- en: 00bf233eb5 -->
# Onion 編譯器錯誤代碼

Onion 用固定的代碼報告編譯錯誤。本頁說明最常見的代碼，並給出修正方法。

<!-- en: 5524f9afb0 -->
## 內部錯誤

<!-- en: 3314a98f47 -->
### `I0000`：編譯器內部錯誤

編譯器的某個階段拋出了意外的例外。這是編譯器的 bug，不是您的程式的問題。請把原始碼縮減成最小的重現範例，並提交 issue。

<!-- en: c0a3d9009b -->
## 型別錯誤

<!-- en: 2ad12e0615 -->
### `E0000`：型別不相容

在需要某種型別的地方使用了另一種型別的值。

```onion
val x: Int = "hello"   // E0000: String where Int expected
```

修正：明確轉換這個值，例如用 `Integer::parseInt(s)`。在需要 `T` 的地方使用可為 null 的值（`T?`）屬於 [`E0070`](#e0070--nullable-value-used-without-a-null-check)。

<!-- en: 1b63cbafde -->
### `E0001`：運算元型別不相容

對某個型別使用了它不支援的運算子。

```onion
val b = true + 1   // E0001
```

<!-- en: b1b5297577 -->
### `E0066`：不允許使用原始泛型型別

使用泛型型別時沒有寫型別引數。Onion 不允許原始泛型型別，請明確寫出型別引數。

```onion
val xs: List = [1]        // E0066: raw List
val ok: List[Int] = [1]   // fixed
```

<!-- en: 1776eed498 -->
### `E0067`：缺少 return

有回傳值的方法使用了區塊主體，而執行可能到達末尾卻沒有回傳值。請讓每條路徑都回傳，或者改用運算式主體。

```onion
class C {
public:
  static def f(): Int { 5 + 10 }   // E0067: value is never returned
}
```

修正方法：
- 明確寫出 `return`：`{ return 5 + 10 }`。
- 使用運算式主體：`def f(): Int = 5 + 10`。

<!-- en: 5dbc166ad4 -->
### `E0027`：型別無法裝箱

在需要值的地方使用了 `void` 型別的運算式（即呼叫 `void` 方法的結果），例如用作字串串接的運算元。`void` 沒有裝箱形式，所以沒有東西可以裝箱。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a" + IO::println("b")   // E0027: IO::println returns void
    return 0
  }
}
```

修正：不要把 `void` 呼叫的結果當作值，把它寫成單獨的陳述式。

<!-- en: 80a2a545f6 -->
### `E0028`：需要左值

賦值的左邊不是可以賦值的位置（區域變數、欄位或陣列元素），例如方法呼叫的結果或字面值。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    "a".length() = 3   // E0028: the left side isn't an assignable location
    return 0
  }
}
```

修正：改為給變數、欄位或陣列元素賦值。

<!-- en: 2b86ccbae6 -->
### `E0036`：不能給 val 賦值

用 `val` 宣告的繫結在初次賦值之後又被重新賦值（或遞增、遞減）。它可以是區域變數，也可以是在建構子之外寫入的實例欄位。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: Int = 1
    x = 2   // E0036: x is a val, not a var
    return x
  }
}
```

修正：如果它需要變化，就宣告為 `var`；實例的 `val` 欄位只能在建構子裡賦值一次。

<!-- en: a9e08f9a7c -->
### `E0030`：型別不是泛型

給不接受型別引數的型別寫了型別引數。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String[Int] = null   // E0030: String takes no type arguments
    return 0
  }
}
```

修正：去掉型別引數（寫 `String`，而不是 `String[Int]`）。

<!-- en: 7506e97078 -->
### `E0031`：型別引數的個數不相符

使用泛型型別時，型別引數的個數不對。

```onion
class Box[T] { public: def this {} }
class Test {
public:
  static def main(args: String[]): Int {
    val b = new Box[String, String]()   // E0031: Box takes 1, not 2
    return 0
  }
}
```

寫在可為 null 的型別標註裡時也會報告，例如 `val b: Box[String, String]? = null`。

<!-- en: 8e26e72290 -->
### `E0032`：型別引數必須是參考型別

`void` 不能作為型別引數。目前的語法無法寫出這種情況：`new Box[void]()` 和 `type T = void` 都是語法錯誤，所以您應該不會看到這個代碼。

<!-- en: ca4fbcf9fb -->
### `E0033`：方法不是泛型

呼叫不接受型別引數的方法時寫了型別引數。

```onion
class Test {
public:
  static def main(args: String[]): Int { return "abc".length[String]() }   // E0033
}
```

修正：從呼叫中去掉型別引數（`"abc".length()`）。

<!-- en: 6e26d4585f -->
### `E0034`：方法型別引數的個數不相符

呼叫泛型方法時，明確寫出的型別引數的個數不對。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val l = java.util.Collections::emptyList[String, String]()   // E0034: expects 1, not 2
    return 0
  }
}
```

<!-- en: 7073727327 -->
### `E0035`：擦除後的 JVM 簽章衝突

兩個多載的參數型別在 Onion 中不同，在 JVM 上卻相同。泛型會被擦除，所以 `List[String]` 和 `List[Integer]` 在那裡是同一個型別。

```onion
class C {
public:
  def this {}
  def f(x: java.util.List[String]): Int = 1
  def f(x: java.util.List[Integer]): Int = 2   // E0035: both erase to f(List)I
}
```

修正：讓其中一個多載使用不同的參數個數或不同的類別，或者把它們合併成一個方法。

<!-- en: 9e66fdcb0d -->
## 解析錯誤

<!-- en: 0631ffd10c -->
### `E0002`：找不到變數

參考的區域變數在作用域中不存在。如果有相近的名字，編譯器會給出建議。

```onion
val userName = "ok"
println(usrName)   // E0002, suggests userName
```

<!-- en: 515520e2e5 -->
### `E0003`：找不到類別

無法解析型別名。請檢查拼寫和匯入。

```onion
val xs = new ArrayLst[String]()   // E0003, suggests ArrayList
```

`extension` 區塊在關鍵字後面宣告它的型別參數。沒有在那裡宣告的型別引數會被當作普通的型別參考來解析：

```onion
extension List[T] {               // E0003: T is not declared
  def second: T = this[1]
}

extension[T] List[T] {            // OK
  def second: T = this[1]
}
```

診斷會附上提示，給出兩種寫法：`extension[T] List[T] { ... }` 用於所有 `List`，`extension List[Int] { ... }` 用於一個具體的實例化。

<!-- en: 5a05a09e39 -->
### `E0004`：找不到欄位

目標型別上沒有這個名字的欄位。請檢查拼寫和欄位的可見性。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a".noSuchField   // E0004
    return 0
  }
}
```

<!-- en: 913dd27f9e -->
### `E0005`：找不到方法

沒有方法與這次呼叫相符。如果有同名但引數型別不同的方法，訊息會列出可用的簽章。如果這次呼叫能存取到名字相近的方法，訊息會給出建議。

如果只可能是一個簽章，提示會指出哪個引數的型別不對、缺少哪個引數，或引數太多。對於建構子，`E0021` 也是如此。

<!-- en: 08969cb260 -->
### `E0006`：方法有歧義

兩個多載同樣適用於這次呼叫，誰也不比誰更具體。常見原因是引數的靜態型別（例如 `null` 或共同的父型別）同時符合多個互不相關的參數型別。

```onion
class A {}
class B {}
class Test {
public:
  static def foo(x: A): Int = 1
  static def foo(x: B): Int = 2
  static def main(args: String[]): Int {
    foo(null)   // E0006: applicable to both foo(A) and foo(B)
    return 0
  }
}
```

修正：用型別轉換指定多載（`foo(null as A)`），或者重新命名、合併其中一個多載，使候選只剩一個。

<!-- en: f878bac269 -->
### `E0011`：全域變數重複定義

兩個頂層的 `var`/`val` 宣告同名，不論有沒有 `static` 之類的修飾詞。

```onion
static var x: Int = 1
static var x: Int = 2   // E0011: x already defined
```

<!-- en: a54b867d99 -->
### `E0012`：函式重複定義

兩個頂層 `def` 函式的名字和參數型別都相同。參數型別不同的多載仍然可以。

```onion
def foo(x: Int): Int { return x }
def foo(x: Int): Int { return x + 1 }   // E0012: foo(Int) already defined

def bar(x: Int): Int { return x }
def bar(x: String): String { return x }   // fine: different parameter types
```

<!-- en: bd86b73700 -->
### `E0013`：方法不可存取

從看不到它的類別裡呼叫了 `private`（或可見性不足的）方法、建構子或靜態方法。

```onion
class C {
private:
  static def s(): Int = 1
}
def main(args: String[]): void { IO::println(C::s()) }   // E0013
```

`internal` 方法只能在它的模組裡呼叫；沒有存取修飾詞的 Java 方法只能從與其套件同名的模組裡呼叫。從其他地方呼叫都是 E0013。

<!-- en: 63f2415443 -->
### `E0014`：欄位不可存取

從宣告欄位的類別之外讀寫了非公開的欄位。

```onion
class Plain {
  var value: String
public:
  def this(v: String) { value = v }
}
val p = new Plain("orig")
p.value = "changed"   // E0014: value is not public
```

<!-- en: 2aab41ba18 -->
### `E0015`：類別不可存取

在一個值上選取成員，而它的靜態型別是另一個模組宣告的 `internal` 類別。可見性以模組為單位：`internal` 類別只在宣告它的模組（類別名前面用點分隔的前綴）內可見。

```onion
module pkg.a
internal class Hidden {
public:
  var n: Int
  def this { n = 1 }
}
```

```onion
module pkg.b
import { pkg.a.Hidden }
class UseIt {
public:
  static def main(args: String[]): Int {
    val h: Hidden = null
    return h.n   // E0015: Hidden is internal to pkg.a
  }
}
```

寫出這種類別的名字也是 E0015（`new Hidden()`、`val h: Hidden`），從另一個套件寫出非公開的 Java 類別的名字也一樣。

在最外層的外圍型別之外寫出 `private:` 區段中的巢狀型別，也會報告這個代碼：

```onion
class Outer {
private:
  record Secret(n: Int)
}
val s = new Outer.Secret(1)   // E0015: Secret is private to Outer
```

<!-- en: eee40cc424 -->
### `E0016`：循環繼承

類別或介面的父型別鏈（`extends`/`conforms`）直接或經過中間型別繞回了自己。

```onion
class A extends B {
}
class B extends A {   // E0016: A -> B -> A cyclicity
}
```

修正：打破循環，其中一個不能再擴充另一個。

<!-- en: ac45a89506 -->
### `E0018`：非法繼承

類別或介面用 `extends`/`conforms` 指定了不允許的父型別：父型別是 `final`，或者介面的位置上寫了類別（或反過來），或者父型別是在別處編譯的 `sealed` 型別。lambda 也不能實作 sealed 介面。

```onion
class A extends java.lang.String { public: def this {} }   // E0018: String is final
```

修正：擴充非 `final` 的類別；`conforms` 只用於介面，`extends` 只用於類別。

<!-- en: c3265b83e1 -->
### `E0019`：非法的方法呼叫

透過實例（`obj.m(...)` 或 `obj?.m(...)`）而不是類別呼叫了 `static` 方法。

```onion
class A {
public:
  def this {}
  static def s(): Int = 1
}
class Test {
public:
  static def main(args: String[]): Int { return new A().s() }   // E0019
}
```

修正：透過類別來呼叫，即 `A::s()`。

<!-- en: d20cdcdd83 -->
### `E0071`：在實例上使用靜態呼叫

寫了 `s::m()`，而 `s` 是區域變數，不是型別。這是 Java 和 Kotlin 使用者在實例上使用 `::` 的習慣。編譯器不會報告籠統的「找不到型別」，而是直接指出修正方法。

```onion
class Test {
public:
  static def main(args: String[]): void {
    val s: String = "hi"
    IO::println(s::length())   // E0071: s is a variable, not a type
  }
}
```

修正：呼叫實例方法用 `.`（`s.length()`）；`::` 只用於型別的靜態成員。與區域變數同名的真實型別仍會正確解析，只有對變數使用 `::` 時才會報告。

<!-- en: d28529afef -->
### `E0091`：把類別當作值使用

在需要值的地方使用了類別名，通常是在 `.` 的前面。它與 `E0071` 正好相反。

```onion
static def main(args: String[]): void {
  IO::println(System.currentTimeMillis())   // E0091: System is a class, not a variable
}
```

修正：靜態成員用 `::`（`System::currentTimeMillis()`）。`.` 用於實例的成員。

<!-- en: 910411e56c -->
### `E0092`：不能實例化基本型別

對基本型別（`Int`、`Long`、`Double`、`Boolean`、`Byte`、`Short`、`Char`、`Float`）使用了 `new`。

```onion
static def main(args: String[]): void {
  val d = new Double(1.5)   // E0092: Double is primitive, not a class
}
```

修正：直接寫字面值（`val d = 1.5`）。需要物件的地方會自動裝箱。包裝類別是 `JByte`、`JShort`、`JCharacter`、`JInteger`、`JLong`、`JFloat`、`JDouble` 和 `JBoolean`。

<!-- en: e2c59631e7 -->
### `E0020`：不能回傳值

回傳型別不是 `void` 的方法裡出現了單獨的 `return;`，或者在需要值的地方 `return` 了 `void` 型別的運算式。

```onion
class Test {
public:
  static def f(): Int { return }   // E0020: f must return an Int
  static def main(args: String[]): Int { return 0 }
}
```

修正：回傳宣告型別的值（`return 0`），或者把方法的回傳型別改為 `void`。

<!-- en: 945c18c891 -->
### `E0021`：找不到建構子

沒有建構子與引數相符。編譯器會列出可用的建構子。

<!-- en: 8cd040d089 -->
### `E0022`：建構子有歧義

兩個建構子多載同樣適用於這個 `new` 呼叫。常見原因是引數的靜態型別（例如 `null`）同時符合多個互不相關的參數型別。

```onion
class C {
public:
  def this(a: String) {}
  def this(b: StringBuilder) {}
}
class Test {
public:
  static def main(args: String[]): Int { val c = new C(null); return 0 }   // E0022
}
```

修正：用型別轉換指定多載（`new C(null as String)`），或者修改、合併其中一個建構子，使候選只剩一個。

<!-- en: a77751308b -->
### `E0023`：需要介面

在需要介面型別的位置寫了非介面（例如類別）型別。這種位置有 `forward` 委託欄位的宣告型別，以及 `{ ... }` 閉包字面值的目標型別。

```onion
class A {
  forward val x: String   // E0023: String is a class, not an interface
public:
  def this { x = "a" }
}
```

修正：把欄位或目標宣告為介面型別；如果不需要委託，就去掉 `forward`。

<!-- en: 6e193d5afd -->
### `E0037`：沒有實作抽象方法

類別沒有實作它 `conforms` 的介面（或它 `extends` 的抽象類別）宣告的抽象方法，而類別本身也沒有宣告為 `abstract`。

```onion
interface I { def m(): Int }
class A conforms I {   // E0037: A must implement m() or be declared abstract
public:
  def this {}
}
```

修正：實作缺少的方法，或者把類別宣告為 `abstract`。

<!-- en: 17173b592d -->
### `E0038`：不能實例化抽象類別

`new` 的物件是宣告為 `abstract` 的類別，不論它自己有沒有抽象方法。

```onion
abstract class Shape {
public:
  abstract def area(): Int
}
class Test {
public:
  static def main(args: String[]): Int {
    val s: Shape = new Shape();   // E0038: Shape is abstract
    return 0
  }
}
```

修正：改為實例化具體的子類別。

<!-- en: 6ffe46f5a9 -->
### `E0039`：不能覆寫 final 方法

標有 `override` 的方法要覆寫的是父類別宣告為 `final` 的方法。

```onion
class A {
public:
  def this {}
  final def m(): Int = 1
}
class B extends A {
public:
  def this {}
  override def m(): Int = 2   // E0039: A.m is final
}
```

修正：去掉 `override`；如果確實需要覆寫，就去掉父類別方法的 `final`。

<!-- en: 2cc5877bd4 -->
### `E0068`：找不到覆寫的目標

標有 `override` 的方法其實沒有覆寫任何東西：它的父類別和介面都沒有宣告同名（且簽章相同）的方法。

```onion
class Base {
public:
  def helper(): Int { return 1; }
}
class Sub extends Base {
public:
  override def notInBase(): Int { return 2; }   // E0068: no such method on Base
}
```

修正：把方法的名字或簽章改成與被覆寫的方法一致；如果它是新方法，就去掉 `override`。

<!-- en: 739ae71fad -->
### `E0072`：抽象方法有主體

明確宣告為 `abstract` 的方法又有主體。`abstract` 和主體互相矛盾，所以編譯器會拒絕它，而不是悄悄丟掉主體。

```onion
abstract class B {
public:
  abstract def foo(): Int { return 99 }   // E0072: abstract method cannot have a body
}
```

修正：想保留主體就去掉 `abstract`（成為具體方法），想保持抽象就去掉主體。介面的預設方法（有主體，沒有 `abstract` 關鍵字）不受影響。

<!-- en: 125af1186a -->
### `E0040`：不能在基本型別上呼叫方法

方法呼叫的目標是 `void` 型別的運算式，通常是在沒有回傳值的呼叫後面直接接了另一個呼叫。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    IO::println("a").toString()   // E0040: println returns void
    return 0
  }
}
```

修正：把兩個呼叫拆成單獨的陳述式。

<!-- en: 100a2c6d31 -->
### `E0041`：無效的方法呼叫目標

方法呼叫（或 `[...]` 索引）的目標運算式的型別不能作為接收者，例如還沒有解包的可為 null 類別型別（`T?`），或者沒有具體上界的萬用字元型別。

```onion
class Box {
public:
  def this {}
}
class Test {
public:
  static def main(args: String[]): Int {
    val b: Box? = null;
    val v = b[0];   // E0041: Box? is not a valid method call target
    return 0
  }
}
```

修正：先排除 `null`（`if b != null { ... }`、`b ?: default`，或 `b?.method()`/`b?[...]`），讓接收者具有確定的非 null 型別。

<!-- en: 87d02d73c4 -->
### `E0061`：`from re"..."` 或 `shape` 子句不支援的記錄的組成部分型別

把文字讀成記錄的子句遇到了它無法讀取的組成部分型別。

```onion
record Inner(x: Int)
record R(a: String, b: Inner) from re"(\S+) (\S+)"   // E0061: Inner is not a supported component type
```

| 子句 | 它能讀取的組成部分型別 |
|---|---|
| `from re"..."`, `shape name = re"..."`, `shape name = config` | `String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、`Short`、`Byte`；列舉；`java.time` 的值；`BigDecimal`、`BigInteger`、`UUID`、`URI`；以及以上任何型別的 `T?` |
| `shape name = json`, `yaml`, `toml` | 與上面相同；自己帶有這種 shape 的記錄；以上型別的 `List[T]` 和 `Map[String, T]`；以及以上任何型別的 `T?` |

缺失的 `T?` 組成部分是 `null`。下面這些在任何子句中都是 E0061：鍵不是字串的 `Map`、陣列、`List[List[S]]`、`List[S?]`，以及沒有 shape 的記錄：

```onion
record Inner(x: Int)                                   // no json shape
record R(a: String, b: Inner) { shape doc = json }     // E0061: shape doc = json cannot read Inner
```

一個記錄的所有 shape 讀取相同的組成部分。因此帶有 `List[String]` 的記錄不能同時有正規表示式 shape。訊息會指出是哪個子句失敗。

修正：使用表中的型別，或者給巢狀的記錄加上它自己的 `shape doc = json`。

<!-- en: 060bb28f85 -->
### `E0062`：`derive!` 不支援的記錄的組成部分型別

`derive!(Json)` 和 `derive!(Yaml)` 讀寫只有一個值的組成部分：`String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、`Short`、`Byte`、列舉、`java.time` 的值、`BigDecimal`、`BigInteger`、`UUID`、`URI`，以及以上任何型別的 `T?`。

```onion
record Inner(z: Int)
record Bad(a: String, b: Inner) derive!(Json)   // E0062: Inner cannot be serialized
```

`T?` 組成部分把缺失的鍵或 `null` 讀作 `null`，寫回時也寫 `null`。型別錯誤的值仍會讓整個記錄失敗：

```onion
record Person(name: String, nickname: String?) derive!(Json)
Person::fromJson("{\"name\": \"Ko\"}")                 // ok: nickname() is null
Person::fromJson("{\"name\": \"Ko\", \"nickname\": 5}") // null: nickname present as a number
```

修正：使用上面列出的型別。對於清單和巢狀的記錄，用 `shape doc = json` 代替 `derive!`。

<!-- en: 9f1941d6d1 -->
### `E0063`：未知的 `derive!` 標記

`derive!(...)` 指定了編譯器沒有實作的格式。支援的標記是 `Json` 和 `Yaml`，可以單獨使用，也可以一起寫成 `derive!(Json, Yaml)`。

```onion
record U(a: String) derive!(Bogus)   // E0063: unknown derive! marker Bogus
```

修正：使用 `derive!(Json)`、`derive!(Yaml)` 或 `derive!(Json, Yaml)`，或者去掉這個子句。

<!-- en: 473176fc53 -->
### `E0086`：記錄的組成部分重複

一個記錄的兩個組成部分同名。

```onion
record R(a: Int, a: Int)   // E0086: duplicated record component a in R
```

修正：重新命名其中一個。

<!-- en: 2378ff4fa3 -->
### `E0073`：不能直接走訪 Map

`foreach` 走訪陣列或帶有 `iterator()` 的物件；`Map` 兩者都不是。

```onion
val m = ["a": 1]
foreach k: String in m { println(k) }   // E0073
```

用解構的寫法走訪項目，或者選擇一個檢視：

```onion
foreach (k, v) in m { println(k + "=" + v) }
foreach k: String in m.keySet() { println(k) }
```

<!-- en: 530349b5f7 -->
### `E0076`：未知的 shape 格式

`shape name = <format>` 子句指定了編譯器不認識的文件格式。猜測會得到一個什麼也讀不到的 shape，所以編譯器報錯，並列出支援的格式。

```onion
record Pt(x: Int, y: Int) {
  shape doc = xml      // E0076: supported formats are json, yaml, toml, config
}
```

如果要寫行內模式，請寫 `shape name = re"..."`。

<!-- en: bd1e29e83a -->
## 能力錯誤

`tool` 宣告用 `requires { ... }` 子句劃定邊界。編譯器推斷整個主體的效果（包括經過普通函式間接產生的），並與宣告對照。

<!-- en: 506f57cf61 -->
### `E0077`：tool 執行了沒有宣告的效果

主體執行了 `requires` 子句沒有涵蓋的效果。診斷會指出缺少的效果、被呼叫者和呼叫位置。

```onion
tool sneaky(src: String, dst: String): void
  requires { read(src) }
{
  Files::writeText(dst, Files::readText(src))   // E0077: performs `write` (writeText)
}
```

如果效果是由程式中更深處的函式執行的，訊息會顯示通向它的呼叫，例如 `calling app.Report.save -> onion.Files::writeText`。

修正：加上缺少的能力，即 `requires { read(src), write(dst) }`。

<!-- en: 426bd26ef8 -->
### `E0078`：宣告了主體不可能用到的能力

`requires` 中的某個能力沒有用到：主體裡沒有任何東西執行它。誠實的邊界只列出實際會發生的事。

```onion
tool overclaim(src: String): String
  requires { read(src), net }   // E0078: `net` is unused
{
  return Files::readText(src)
}
```

修正：去掉沒有用到的能力。

<!-- en: 124a0adf71 -->
### `E0079`：無效的能力項目

`requires` 的項目不是有效的能力：效果名稱未知，給不接受引數的效果寫了引數，或者引數不是這個 tool 的參數名稱。

```onion
tool t(): Int requires { teleport } { return 0 }
  // E0079: `teleport` is not an effect

tool t2(x: String): Int requires { console(x) } { IO::println(x); return 0 }
  // E0079: `console` does not take a parameter argument

tool t3(src: String): String requires { read(nope) } { return Files::readText(src) }
  // E0079: `nope` does not name a parameter
```

效果的詞彙是 `read write net exec env clock rand console unknown`；只有 `read`、`write`、`net` 和 `exec` 接受引數。

<!-- en: 9d132cf860 -->
## null 安全錯誤

<!-- en: 9cbdf1d028 -->
### `E0057`：型別參數可能為 null

單獨的型別參數 `[T]` 可以用可為 null 的型別來實例化，所以沒有 null 檢查或非 null 上界時，不能直接存取它的成員。

```onion
class Box[T] {
public:
  def size(x: T): Int = x.toString().length()   // E0057
}
```

修正方法：
- 使用 `?.` / `?:` / `if x != null`。
- 宣告非 null 上界：`class Box[T extends Object]`。

<!-- en: 8124d25ebf -->
### `E0070`：沒有 null 檢查就使用可為 null 的值

在不允許 `null` 的地方使用了可為 null 的型別（`T?`）的值，而且沒有做 null 檢查。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String? = "abc"
    return x.length   // E0070: x may be null
  }
}
```

用以下任一方法修正：

- 用 `?.` 或 `?[` 安全地存取
- 用 `?:` 提供預設值
- 用 `!!` 斷言它不為 null
- 先檢查：`if x != null { ... }`

這個代碼涵蓋可為 null 的值的以下用法：

| 用法 | 範例 |
|---|---|
| 存取成員、索引 | `x.length`, `b[i]`, `b[i] = v` |
| 運算元 | `n + 1`, `-n`, `n++`, `n += 1` |
| 條件或 `match` 守衛 | 用 `Boolean?` 寫 `if flag { }` |
| `foreach` 的集合、範圍的邊界、陣列的大小 | `foreach x in xs { }`, `1..n`, `new Int[n]` |
| 解構 | `val (a, b) = p` |
| `match` 的值，除非有模式接受一切 | `s match { case "a" => 1 }` |
| `throw`，或 `try` 的資源 | `throw e`, `try (val r = res) { }` |
| 在型別不可為 null 的地方賦值、初始化或回傳 | `val s: String = name` |

`catch e: E?` 也是 E0070。捕捉到的例外永遠不會是 null，所以請去掉 `?`。

**頂層的 `var`：** 如果函式或 lambda 也會給這個變數賦值，null 檢查就不起作用。檢查之後它可能又變成 `null`：

```onion
var s: String? = "hi"
def clear(): void { s = null }
if s != null {
  IO::println(s.length)   // E0070
}
```

先把它複製到 `val`（`val t = s`），再檢查 `t`。

<!-- en: 3efb4700d6 -->
### `E0081`：tool 的參數無法從命令列讀取

`tool` 的命令列來自它的參數，所以每個參數都必須能從命令列引數讀取。

```onion
record P(x: Int)

tool takeRec(p: P): Int requires { console } { IO::println("" + p.x()); return 0 }
// E0081: parameter `p` has type P, which cannot be read from an argument.
//        Supported: String, Int, Long, Double, Float, Boolean, Short, Byte,
//        an enum of the same module, or a List of these.
```

`String[]` 同樣是 E0081：請寫 `List[String]`。沒有預設值的清單會接收剩下的所有引數，所以必須是最後一個必要參數。有預設值時，它是可以重複的旗標：

```onion
tool greet(names: List[String], titles: List[String] = []) requires { console } {
  foreach n in names { println("Hello, " + (titles + [n]).join(" ")) }
}
// $ onion greet.on ann bob --titles Dr.
```

<!-- en: 0fed4b0d9c -->
### `E0082`：tool 名重複

兩個 `tool` 同名。函式多載沒有問題，但命令列**只按名字**選擇 tool，所以第二個永遠無法呼叫，`--contract` 也會列出兩個無法區分的同名 tool。

```onion
tool same(a: Int): Int requires { console } { IO::println("A"); return 0 }
tool same(b: String): Int requires { console } { IO::println("B"); return 0 }
// E0082: duplicate tool name `same`.
```

<!-- en: f0f707e8c3 -->
### `E0093`：兩個參數對應同一個命令列旗標

`def main` 自動 CLI 或 `tool` 的旗標參數，既接受自己的名字，也接受 kebab-case 形式（`makeSample` 對應 `--makeSample` 和 `--make-sample`）。如果兩個旗標參數的寫法相同，其中一個就永遠無法設定，所以編譯時會報告第二個。

```onion
def main(parseURL: Int = 1, parseUrl: Int = 2): void { IO::println(parseURL + parseUrl) }
// E0093: parameters `parseURL` and `parseUrl` of `main` would both answer to the
//        command-line flag `--parse-url`.
```

重新命名其中一個。位置參數（沒有預設值的參數）沒有旗標，不在檢查範圍內。

<!-- en: e855469fd9 -->
### `E0094`：`main` 的參數型別無法由自動 CLI 讀取

頂層自動 CLI `main` 的參數型別不是支援的純量（`String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、`Short`、`Byte`），不是同一模組的列舉，也不是由它們組成的 `List`。`String[]` 可以作為最後一個參數。

```onion
def main(name: String, count: Int = 3, opts: Map[String, String] = [:]): Int {
  return 0
}
// E0094: `main` cannot derive a command line: parameter `opts` has type
//        Map[String,String], which cannot be read from an argument.
```

請使用純量，或用 `List[String]` 收集末尾的引數（例如 `def main(cmd: String, files: List[String])`）。

可變參數（`files: String...`）也是 E0094：請寫 `files: String[]`。`tool` 中同樣的錯誤報告為 `E0081`。

<!-- en: bc27e069e1 -->
### `E0095` — `main` 的 `String[]` 或 `List` 參數位置不對

`String[]` 或沒有預設值的 `List` 會接收剩下的所有引數。這裡還有另一個參數需要值，或者 `String[]` 與旗標並列。

```onion
def main(args: String[], flag: Boolean = false): void {
  IO::println("BODY RAN")
}
// E0095: `main` has a String[] or List parameter, `args`, that is not in a
//        supported position.
```

| 參數 | 可以放在哪裡 |
|---|---|
| `args: String[]` | 單獨使用，或放在必要參數之後的最後位置 |
| `files: List[String]` | 必要參數中的最後一個；旁邊可以有旗標 |
| `tags: List[String] = []` | 任何位置：它是可以重複的旗標 |

把這個範例改成 `args: List[String]` 就能編譯。

<!-- en: b00b3a1a24 -->
## try/catch 錯誤

<!-- en: d68ad4965a -->
### `E0083`：無法到達的 catch 子句

後面的 `catch` 子句的例外型別與前面某個子句相同，或是它的子型別，因此永遠不會執行，因為前面的子句會先處理。

```onion
try {
  risky()
} catch e: RuntimeException {
  handle(e)
} catch e: IllegalArgumentException {
  // E0083: IllegalArgumentException is a RuntimeException, already caught above
}
```

把更具體的型別放在前面，或者去掉無法到達的子句。同一個多重捕捉子句（`catch e: A | B`）裡的各個型別不會互相檢查。

<!-- en: d1efabd4d9 -->
## 擴充方法錯誤

<!-- en: 33b32a0268 -->
### `E0084`：擴充方法重複

一個 `extension` 區塊裡有兩個名字和參數型別都相同的方法。

```onion
extension Double {
  def pct(): String = "" + this
  def pct(): String = "" + this   // E0084: duplicated extension method pct() on Double
}
```

修正：刪除或重新命名其中一個。參數型別不同的方法是普通的多載。

<!-- en: bfa6cf332b -->
### `E0102`：同一接收者型別的 `extension` 區塊重複

一個檔案裡有兩個接收者型別完全相同的 `extension` 區塊。

```onion
extension List[Int] { def foo(): Int = 1 }
extension List[Int] { def bar(): Int = 2 }   // E0102: an extension block for List[int] is already defined
```

修正：把方法放在一個區塊裡。`extension List[Int]` 和 `extension List[String]` 是不同的型別，可以並存。

<!-- en: e5ecf3c965 -->
### `E0103`：對無法拆開的元素使用 `foreach (a, b)`

`foreach (a, b) in xs` 走訪 `Map`（或任何自帶 `entrySet()` 的類別）的項目。對於其他物件，它像 `val (a, b) = p` 那樣拆開每個元素：記錄、`Map.Entry`、`List` 或陣列。其他型別的元素就是這個錯誤。

```onion
record P(x: Int, y: Int)
foreach (x, y) in [new P(1, 2), new P(3, 4)] { println(x + y) }   // 3, 7
foreach (a, b) in [1, 2, 3] { println(a) }                        // E0103: List[Int]
```

修正：給整個元素起一個名字。

```onion
foreach a in [1, 2, 3] { println(a) }
```

<!-- en: 4ded780655 -->
### `E0104`：覆寫改變了基本型別的回傳型別

方法或記錄的組成部分的存取方法用不同的回傳型別覆寫了繼承來的方法，而兩個型別中有一個是基本型別。在 JVM 上這不算覆寫，所以透過父型別呼叫時會執行繼承來的方法。

```onion
interface Shape { def area(): JInteger }
record Circle(area: Int) conforms Shape   // E0104: area(): Int cannot override Shape.area(): JInteger
```

修正：使用繼承來的型別（`area: JInteger`），或者重新命名組成部分或方法。

<!-- en: 1c11eaf1bd -->
### `E0105`：關閉契約時出現了契約子句

程式中有 `requires`、`ensures`、`invariant` 或 `history` 子句，卻用 `--contracts off` 編譯。悄悄忽略契約會造成誤解，所以這是錯誤。

```onion
class Counter {
  var n: Int
public:
  def get(): Int ensures result == n { return n }   // E0105: contracts are off
}
```

修正：用 `--contracts check`（預設）編譯，或者去掉這個子句。

<!-- en: fd5bfdefd8 -->
### `E0106`：契約不是純的

契約運算式呼叫了會做 I/O、寫記憶體，或效果推斷無法擔保的東西。契約陳述什麼成立，不能改變任何東西。如果程式中的方法是純的，就可以呼叫它。

```onion
import { java.util.* }
class A {
public:
  def f(xs: List[Int]): Int requires xs.add(1) { return 0 }   // E0106: List.add writes to memory
}
```

修正：呼叫純方法（`xs.size`、`xs.get(0)`），或者把這些工作移出契約。

<!-- en: b0cd559f54 -->
### `E0107`：`old(...)` 的位置不對

`old(e)` 是進入方法時 `e` 的值。它只在 `ensures` 或 `history` 中有這個含義。`requires` 或 `invariant` 沒有更早的狀態可看。

```onion
class A {
  var n: Int
public:
  def f(): void requires old(n) > 0 { }   // E0107
}
```

修正：在 `requires` 中直接使用這個值，或者把條件移到 `ensures`。

在 lambda 裡，即使在 `ensures` 或 `history` 中，`old(...)` 也是 E0107：方法把進入時的值保存在自己的堆疊框裡，lambda 讀不到（`result` 和參數可以擷取，`old(...)` 不行）。請把這個值作為引數傳進去：

```onion
def f(): void ensures ((o: Int) -> n >= o).call(old(n)) { n = n + 1 }
```

<!-- en: 88145b496c -->
### `E0108`：`history` 不是預序

`history` 關聯同一個物件的兩個狀態。它必須是自反的（`h(a, a)` 成立）和傳遞的，這樣逐次檢查呼叫就等於檢查了物件的整個生命週期。`n == old(n) + 1` 兩者都不滿足；`n > old(n)` 不是自反的。

```onion
class A {
  var n: Int
  history n == old(n) + 1   // E0108
  history n >= old(n)       // ok
}
```

修正：使用 `x >= old(x)`、`x <= old(x)` 或 `x == old(x)`。

<!-- en: 4d6f2af2be -->
### `E0109`：可能破壞 `history` 的寫入

`history n >= old(n)` 表示 `n` 永不減小。讓 `n` 變小的方法可能破壞它。當另一個方法增大 `n` 時，把 `n` 設為常數的方法也可能破壞它。

```onion
class Counter {
protected:
  var n: Int
  history n >= old(n)
public:
  def this { n = 0 }
  def inc(): void requires n < 2147483647 { n = n + 1 }
}
class ResettableCounter extends Counter {
public:
  def reset(): void { n = 0 }   // E0109: inc raises n, so n can be above 0
}
```

修正：去掉這次寫入，或者放寬 history。

- lambda 裡的寫入也算。
- 子類別中的 history 也約束它繼承的方法。請覆寫這樣的方法，或者在父類別中宣告 history。
- 編譯器無法判斷寫入是否保持 history 時，會給出警告 `W0024`。
- 透過另一個物件的寫入（`o.n = 0`）是 `E0110`。

<!-- en: cc05e7944c -->
### `E0110`：對可變物件使用 `invariant` 或 `history`，或者透過另一個物件寫入它的欄位

子句只能寫出基本型別、`String`、列舉或記錄型別的欄位。`List` 或其他物件可能在這個類別不知情時改變。

```onion
class A {
  var items: java.util.List
  invariant items != null   // E0110
}
```

修正：使用這些型別的欄位，或者呼叫讀取該物件的純方法。

子句寫出的欄位只能透過 `this` 寫入（`n` 或 `this.n`）：

```onion
class Counter {
protected:
  var n: Int
  history n >= old(n)
public:
  def this { n = 0 }
  def copyFrom(o: Counter): void { o.n = n }                      // E0110
  static def at(k: Int): Counter { val c = new Counter(); c.n = k; return c }   // E0110
}
```

修正：呼叫另一個物件的方法，或者在建構子中設定值（`def this(k: Int) { n = k }`）。

<!-- en: a6a2b36498 -->
### `E0111`：在有 Java 父類別的類別上使用 `invariant` 或 `history`

Java 父類別可能有改變狀態的方法，編譯器既無法證明也無法守護它們。請只擴充 `Object` 或 Onion 的類別。

```onion
class A extends java.util.ArrayList[String] {
  invariant size >= 0   // E0111
}
```

<!-- en: 0df14b9433 -->
### `E0112`：程式碼執行時破壞了 history

求解器找到了一個狀態，方法在該狀態下會破壞 `history`，而從該狀態執行編譯後的程式碼也證實了這一點。對於 `history n >= old(n)`，`n = n + 1` 在 `n = 2147483647` 時會破壞它，因為 `n + 1` 會繞回成負數。

修正：加上排除該狀態的 `invariant` 或 `requires`，或者放寬 history。執行時沒有破壞的反例仍然是警告 `W0021`。

<!-- en: f355a3fad5 -->
### `E0113`：封閉述詞為假

回傳 `Boolean` 並寫有 `ensures result` 的 `static def` 或頂層 `def` 會在建置時執行。它必須回傳 `true`。如果有參數，對每個樣本值都必須如此。

```onion
def sums(): Boolean
  ensures result
  = 1 + 1 == 3   // E0113: false when the build runs it
```

修正：改正運算式，或者改正它檢查的程式碼。

如果述詞會列印、做 I/O、呼叫效果未知的東西，或者執行超過 10 秒，建置就不會執行它，而是給出警告 `W0023`，指出效果所在的位置。執行能到達的一切都算在內：覆寫、靜態初始化運算式，以及函式庫會呼叫的 `toString` 等方法。

<!-- en: 6faa6b6a0a -->
### `E0114`：`Shape` 不能往返

每個 `onion.Shape` 都有一個契約：對於 shape 能列印的每個值，`parse(print(v))` 必須等於 `v`。建置時會對 shape 的值型別取樣並檢查。不能還原的值就是 E0114，訊息會給出這個值以及用於重現的 `--contract-seed` / `--contract-samples`。

```onion
class FixedWidth conforms Shape[Person] {
public:
  // ... print pads `name` to 10 columns and does not cut it ...
  def printable(v: Person): Boolean =   // states the domain; the default admits every value
    v.name().length() <= 10 && v.name() == v.name().trim()
}
```

修正：覆寫 `printable`，說明 shape 能列印哪些值，或者修正 `print` / `parse`。`canPrint() == false` 的 shape 沒有這個義務。值型別無法取樣時是警告 `W0022`，不會悄悄通過。

<!-- en: 5d6c0701a7 -->
### `E0115`：用 `super` 呼叫抽象方法

`super.f()` 執行父類別自己的主體。如果 `f` 在那裡是抽象的，或者實作介面的抽象類別沒有實作它，就沒有主體可以執行。沒有這個錯誤時，呼叫能通過編譯，卻會拋出 `AbstractMethodError`。

```onion
abstract class Base {
public:
  abstract def f(): Int
}
class Child extends Base {
public:
  override def f(): Int = 2
  def g(): Int = super.f()   // E0115
}
```

修正：在 `this` 上呼叫覆寫後的方法（`f()`），或者給父類別方法加上主體。

<!-- en: 9c1a85e213 -->
### `E0116`：同一方法有互不相關的介面預設實作

類別遵循兩個介面，它們都給同一個方法提供了主體，而兩個介面之間沒有擴充關係。JVM 無法選擇，所以在有這個錯誤之前，呼叫能通過編譯，卻會拋出 `AbstractMethodError`。Java 也拒絕這樣的類別。

```onion
interface A { def g(): Int = 1 }
interface B { def g(): Int = 2 }
class C conforms A, B {   // E0116
public:
  def this {}
}
```

修正：在類別中覆寫這個方法（`override def g(): Int = 1`）。從父類別繼承的方法也能解決問題，擴充了其他介面的那個介面中的預設實作也可以。

<!-- en: ab9821e3d9 -->
## 宣告錯誤

<!-- en: f3e4cdb6aa -->
### `E0007`：區域變數重複

同一作用域中兩次宣告了同名的區域變數。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x = 1
    val x = 2   // E0007: x is already declared in this scope
    return 0
  }
}
```

修正：重新命名其中一個變數，或者去掉多餘的宣告。

<!-- en: ca95c1581d -->
### `E0008`：類別重複

兩個頂層類別（或介面、記錄、列舉）同名。

```onion
class A { public: def this {} }
class A { public: def this {} }   // E0008: A is already declared
```

修正：重新命名或刪除其中一個宣告。

<!-- en: 9ffbc65ab5 -->
### `E0009`：欄位重複

一個類別兩次宣告了同名的欄位。

```onion
class A {
  var x: Int
  var x: Int   // E0009: x is already declared on A
public:
  def this {}
}
```

修正：去掉重複的欄位，或者換一個名字。

<!-- en: f23ac022c7 -->
### `E0010`：方法重複

一個類別有兩個名字和參數型別都相同的方法。

```onion
class Test {
public:
  def m(): Int = 1
  def m(): Int = 2   // E0010: m() is already declared on Test
  static def main(args: String[]): Int { return 0 }
}
```

修正：重新命名其中一個，或者使用不同的參數型別。

記錄的組成部分已經有存取方法，所以記錄不能再定義同名的無參數方法：

```onion
record R(a: Int) {
public:
  def a(): Int = 42   // E0010: component a: Int already generates a(): Int
}
```

記錄還有 `equals(Object)`、`hashCode()` 和 `toString()`。公開或受保護的實例方法會替換自動產生的方法。私有或 `static` 的方法則是 E0010：

```onion
record R(name: String) {
public:
  static def toString(): String = "s"   // E0010: clashes with the generated toString()
}
```

<!-- en: 8c4552d33a -->
### `E0025`：建構子重複

一個類別的兩個建構子參數型別相同，所以誰也不是另一個的有效多載。

```onion
class A {
public:
  def this(x: Int) {}
  def this(y: Int) {}   // E0025: this(Int) is already declared on A
}
```

修正：給其中一個使用不同的參數型別，或者去掉重複的。

<!-- en: c148f3113b -->
### `E0026`：產生的方法重複

`shape doc = json` 這樣的子句會產生同名的方法，這裡是 `doc()`。這個名字已經被組成部分的存取方法或另一個子句占用。

```onion
record Point(x: Int, doc: String) {
  shape doc = json   // E0026
}
```

修正：重新命名子句或組成部分。

<!-- en: efb4c3767e -->
### `E0029`：型別參數重複

同一個類別、介面或方法的型別參數清單中，同一個名字出現了兩次。

```onion
class Box[T, T] { public: def this {} }   // E0029: T is already declared
```

修正：給型別參數起不同的名字。

<!-- en: 662b63bee2 -->
### `E0051`：需要回傳型別

頂層函式或擴充方法沒有宣告回傳型別，編譯器也無法推斷。通常是因為函式遞迴呼叫自己，沒有已確定型別的主體可供推斷。

```onion
def f(n: Int) = f(n)   // E0051: f needs an explicit return type
def main(): void { }
```

修正：明確寫出回傳型別，例如 `def f(n: Int): Int = f(n)`。

<!-- en: f566943dbf -->
### `E0052`：lambda 參數必須指定型別

lambda 參數沒有型別標註，而 lambda 所在的位置也沒有給出可以推斷參數型別的函式型別。

```onion
val f = (x) -> x + 1   // E0052: x's type can't be inferred here
def main(): void { }
```

修正：明確標註參數（`(x: Int) -> x + 1`），或者在目標型別已知的地方使用 lambda，例如直接作為引數傳給參數宣告為函式型別的方法。

<!-- en: 58e1e5abe8 -->
### `E0053`：型別別名循環

兩個或更多 `type` 別名互相參考，解析其中任何一個都會無限遞迴。

```onion
type A = B
type B = A   // E0053: A -> B -> A
```

修正：讓至少一個別名指向具體的型別，打破循環。

<!-- en: 0d11da177b -->
### `E0054`：型別別名重複

同一作用域中兩次宣告了同名的 `type` 別名。

```onion
type A = java.lang.String
type A = java.lang.Integer   // E0054: A is already declared
```

修正：重新命名或刪除其中一個宣告。

<!-- en: b1e2d4b6dd -->
### `E0055`：函式需要主體

頂層函式宣告時沒有主體（既沒有 `{ ... }`，也沒有 `= expr`）。與類別的方法不同，頂層函式不能是抽象的，所以必須有實作。

```onion
def f(): Int;   // E0055: f requires a body
def main(): void { }
```

修正：給函式加上主體。

<!-- en: 7a8cf9c07e -->
### `E0085`：靜態方法沒有主體

`static` 方法沒有主體。它也不能是抽象的，因為靜態方法永遠不會被覆寫。

```onion
class LineFilter {
public:
  static def main(args: String[]): void
  // E0085: static method main must have a body
}
```

修正：加上主體，或者去掉 `static`，宣告為抽象的實例方法。

<!-- en: 5f469477f0 -->
### `E0120`：非法的註解宣告

`annotation` 宣告要求了類別檔案無法儲存的東西：其他型別的組成部分、不是組成部分型別字面值的預設值，或者未知的 `on` 或 `retention` 名字。

```onion
annotation Route(path: Object)            // E0120: a component cannot be an Object
annotation Retry(times: Int = "three")    // E0120: the default is not an Int
```

修正：使用基本型別、`String`、`Class`、列舉、註解或它們的陣列，並用該型別的字面值作為預設值。

<!-- en: fb56dad59e -->
### `E0096`：私有的抽象方法

抽象方法（沒有主體的 `def`）是私有的。寫在任何 `public:`/`protected:` 區段之前的成員是私有的，`private:` 下面的也是。私有方法不能覆寫，所以沒有子類別能實作它。JVM 拒絕 `ACC_PRIVATE|ACC_ABSTRACT` 這個組合。

```onion
abstract class Shape {
  abstract def area(): Double
  // E0096: abstract method area cannot be private ...
}
```

修正：在 `public:` 或 `protected:` 下宣告它。

<!-- en: 6aa09c0bb3 -->
### `E0097`：同一（trait，型別）的 `instance` 重複

兩個 `instance` 宣告為同一個型別提供了同一個 trait。

```onion
trait Numeric[T] { def zero(): T }
instance Numeric[Integer] { def zero(): Integer = 0 }
instance Numeric[Integer] { def zero(): Integer = 1 }
// E0097: instance Numeric[Integer] is already defined ...
```

修正：去掉其中一個，或者合併。基本型別和它的裝箱型別（`Int` 和 `Integer`）算作同一個型別。

<!-- en: 5ac0e0255f -->
### `E0098`：ADT 列舉混用了共享參數和 `case`

帶 `case` 的列舉又有自己的參數。在這種列舉中，每個 case 宣告自己的欄位。

```onion
enum Mixed(tag: String) {
  case A(x: Int)
  case B
}
// E0098: enum Mixed mixes shared parameters with `case` cases ...
```

修正：把共享的資料移到各個 case 裡，或者去掉 `case` 關鍵字（`enum Mixed(tag: String) { A("a"), B("b") }`）。

<!-- en: 4f100b179e -->
### `E0121`：`case` 列舉的主體中有欄位或建構子

帶 `case` 的列舉的主體宣告了 `val`、`var` 或 `def this`。這種列舉會變成 sealed 介面，只能包含方法。以前這個成員會被悄悄丟掉，不報錯。

```onion
enum Shape {
  case Circle(radius: Double)
  case Origin
public:
  static val PI: Double = 3.14
}
// E0121: enum Shape has `case` cases, so its body can declare only methods ...
```

修正：把常數改為 `static def`（`static def pi(): Double = 3.14`），把每個 case 的資料放在 case 自己裡面。

<!-- en: 60272777b2 -->
### `E0122`：列舉不能有的 shape 子句

帶 `case` 的列舉可以有 `json` shape。鍵 `type` 儲存 case 的名字。以下情況無法這樣表達：

- 其他格式，例如 `shape doc = yaml` 或 `shape line = re"..."`
- 沒有 `case` 的列舉
- 帶型別參數的列舉
- case 中有名為 `type` 的欄位

```onion
enum Event {
  shape doc = yaml
  case Closed(reason: String)
}
// E0122: enum Event can only have a json shape ...
```

修正：寫 `shape doc = json`。對於只有常數的列舉，讀取 `String` 並使用 `Color::valueOf(name)`。把名為 `type` 的欄位改名。

<!-- en: 2e83a4d051 -->
### `E0123`：用法與語法不相符

用法的某些部分語法型別不對，或形式不對。

```onion
import syntax { timing.* }

val a = "3"s                 // E0123: expected Expr[Int] here, but this is Literal[String]
retry!(3 time) { poll() }    // E0123: expected "times" here, but this is `time`
```

修正：按訊息顯示的形式來寫。參見[巨集](../guide/macros.md)。

<!-- en: bdc843681e -->
### `E0124`：語法沒有匯入

`1s` 或 `retry!(...)` 這樣的用法沒有匯入對應的語法，或者寫在定義它的檔案裡。

```onion
println(1s)
// E0124: `s` is not imported. Add this line after `module`: import syntax { timing.seconds }
```

修正：加上 `import syntax` 一行。語法要定義在與使用處不同的檔案裡。

<!-- en: 87417a6960 -->
### `E0125`：錯誤的 `import syntax`

`import syntax` 指定了不存在的模組或語法，或者兩個匯入提供了同樣的形式。

```onion
import syntax { timing.*; other.* }

val t = 1s    // E0125: `s` could be timing.seconds or other.sec
```

修正：按名字匯入其中一個。按名字的匯入優先於 `.*`。

<!-- en: d072237a41 -->
### `E0126`：無法工作的語法定義

模式無法讀取，或者範本會影響使用處周圍的程式碼。

```onion
module lib

syntax(days) n:Expr[Int] "d" : Int = n                 // E0126: `3d` is already a Double
syntax(now)[T] now!() body:Block[T] : T = { return body }  // E0126: a template cannot use `return`
```

修正：按訊息的提示修改。規則列在[巨集](../guide/macros.md#rules-for-a-definition)中。

<!-- en: a89eddaeab -->
### `E0127`：用法被語法拒絕

定義用自己的訊息拒絕了這種用法，訊息由 `error("...")` 寫出。

```onion
within!(3) { poll() }    // E0127: write 3s or 500ms (from syntax timing.within)
```

修正：按訊息說的做。

<!-- en: ba259976ac -->
### `E0128`：介面方法的實作不是公開的

實作介面方法的方法是 `protected` 或 `internal` 的。透過介面的呼叫無法到達它。

```onion
interface Greeter { def greet(): String }
class Impl conforms Greeter {
public:
  def this {}
protected:
  def greet(): String = "hi"   // E0128: greet() implements a method of Greeter, so it must be public
}
```

修正：把方法移到 `public:` 區段，或者去掉 `internal`。如果每個具體子類別都用公開的方法覆寫它，抽象類別可以保留它。

<!-- en: 9ba45f8e94 -->
### `E0129`：用作值的 `match` 沒有預設分支

`match` 的結果被使用（賦值、回傳或傳遞），卻沒有 `case _ =>`。如果沒有 case 相符，就沒有值。

```onion
val r: String = v match { case 1 => "a" }   // E0129
```

修正：加上 `case _ => ...`。對 sealed 型別列出了所有 case 的 `match` 不需要它（否則是 E0042）。

檢視組成部分內容的記錄模式只涵蓋它接受的值。訊息會指出一個遺漏的情況：

```onion
record Flags(a: Boolean, b: Boolean)

val n: Int = flags match {     // E0129: not covered: Flags(false, _)
  case Flags(true, _) => 1
}
```

<!-- en: e463b90a6f -->
### `E0130`：欄位沒有值

建構子可能在沒有給欄位賦值的情況下結束。之後讀取它會得到 `null`，對於 `val` 也可能得到 `0`。

```onion
class User {
  val name: String        // E0130 when a constructor does not set it
  var nickname: String?   // fine: null is a value of String?
  var visits: Int         // fine: starts at 0
public:
  def this(name: String) {
    if name != "" { this.name = name }   // not set when name is ""
  }
}
```

檢查涵蓋每個 `val`，以及型別不允許 `null` 的每個 `var`。`static` 欄位需要在宣告處給出值。

用以下任一方法修正：

- 在宣告處給出值：`var name: String = ""`。
- 在每個建構子的每條路徑上設定欄位。拋出例外的路徑不算。
- 如果 `null` 確實是欄位的一種值，就把型別宣告為 `T?`。

<!-- en: fbd5976025 -->
### `E0099`：同質列舉帶有型別參數

同質列舉（沒有 `case`）宣告了型別參數。它會編譯成 `java.lang.Enum`，而 JVM 不允許它是泛型的。只有 ADT 列舉（帶 `case`，會變成 sealed 介面加記錄）才能是泛型的。

```onion
enum Color[T] { RED, GREEN }
// E0099: enum Color cannot take type parameters ...
```

修正：去掉型別參數；如果每個 case 確實需要自己的型別引數，就改成 ADT（`case`）列舉。

<!-- en: 1f468a4d41 -->
### `E0100`：一個 `case` 中的多個選項繫結了名字

`case` 用 `|` 分隔模式，而其中一個繫結了名字：型別模式、解構模式、正規表示式模式，或者單純的名字。如果相符的是另一個選項，這個名字就沒有值。

```onion
enum Shape { case Circle(radius: Double); case Square(side: Double); case Triangle(base: Double, height: Double) }
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square | t: Triangle => false   // E0100: only Triangle's binding survives
    case _ => false
  }
}
isRound(new Square(2.0))   // would throw: class Square cannot be cast to class Triangle
```

修正：為每個選項各寫一個 `case`：

```onion
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square => false
    case t: Triangle => false
  }
}
```

單純的值（`case 1 | 2 | 3 =>`）沒有問題。

<!-- en: ff76f126c4 -->
### `E0101`：lambda 的參數個數不對

lambda 的參數個數與所需的函式型別不同。訊息會給出兩個個數和所需的型別。

```onion
val m = ["a": 1, "b": 2]
m.filter { e -> e.getValue() > 0 }      // E0101: Map's filter takes (key, value)
[1, 2].fold(0) { acc -> acc }           // E0101: fold's function takes (acc, element)
```

修正：按函式型別接受的參數來寫 lambda，即 `m.filter { k, v -> v > 0 }`、`[1, 2].fold(0) { acc, x -> acc + x }`。

<!-- en: fe5818d017 -->
### `E0069`：區域 val 需要初始值

區域 `val` 宣告時沒有初始值（沒有 `= expr`）。與 `var` 不同，`val` 之後不能再賦值，所以沒有初始值的 `val` 只能讀到 JVM 的零值，這是 bug，不是值。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String   // E0069: x is never initialized
    IO::println(x)
    return 0
  }
}
```

修正：在宣告處給出初始值（`val x: String = ...`），如果確實需要稍後賦值，就用 `var`。在建構子中初始化的 `val` 欄位不受影響。

<!-- en: a1d1642401 -->
## 建構子錯誤

<!-- en: 99d650a73b -->
### `E0087`：次建構子必須委託給主建構子

類別有主建構子（參數清單，或 `extends` 上的引數），而其中的 `def this` 沒有委託給它。只有主建構子會呼叫父類別並保存 `val`/`var` 參數。

```onion
class Point(val x: Int, val y: Int) {
public:
  def this(x: Int) { }   // E0087: must delegate — write `: this(x, 0)`
}
```

修正：加上委託：`def this(x: Int) : this(x, 0) { }`。

允許有一個無參的 `def this { ... }`。它在欄位設定之後執行；寫第二個就是 E0087。

<!-- en: f19b908d54 -->
### `E0088`：建構子委託循環

兩個或更多建構子互相循環委託，沒有任何路徑能到達呼叫父類別的建構子。執行 `new` 時會是 `StackOverflowError`。

```onion
class C {
public:
  def this(a: Int) : this("s") { }   // E0088
  def this(s: String) : this(1) { }
}
```

修正：讓循環中的一個建構子不再委託（如果類別有主建構子，就委託給它）。

<!-- en: 37275f48d7 -->
### `E0089`：記錄或列舉的主體中有建構子

記錄或列舉只有一個建構子，由組成部分清單或參數清單產生。主體不能再宣告另一個。

```onion
record R(a: Int, b: Int) {
public:
  def this(a: Int) { }   // E0089
}
```

修正：使用靜態工廠方法（`static def of(a: Int): R = new R(a, 0)`）。要檢查記錄的組成部分，可以寫一個沒有參數也沒有 `return` 的 `def this { ... }`。

<!-- en: d18f2f6611 -->
### `E0090`：在建構子委託之前使用 `this`

`: this(...)` 或 `extends B(...)` 的引數使用了 `this` 或欄位。這時物件還不存在。

```onion
class F(val x: Int) {
public:
  var seed: Int = 3
  def this : this(seed) { }   // E0090: `seed` is a field of the not-yet-built object
}
```

修正：傳入參數或常數。那裡的 lambda 可以使用 `this`，因為它稍後才執行。

<!-- en: 1c587532f1 -->
## 控制流錯誤

<!-- en: 8b356543ec -->
### `E0048`：迴圈外的 break

`break`（無論有沒有標籤）出現在任何迴圈之外。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    break   // E0048: no enclosing loop
    return 0
  }
}
```

修正：只在 `while`、`for` 或 `foreach` 迴圈裡使用 `break`。

<!-- en: 2f5b35350f -->
### `E0049`：迴圈外的 continue

`continue`（無論有沒有標籤）出現在任何迴圈之外。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    continue   // E0049: no enclosing loop
    return 0
  }
}
```

修正：只在 `while`、`for` 或 `foreach` 迴圈裡使用 `continue`。

<!-- en: 4ea1d1bd5b -->
### `E0050`：靜態情境中沒有目前實例

在沒有接收者實例的 `static` 方法裡使用了 `this`。

```onion
class Test {
public:
  static def s(): Int { return this.hashCode() }   // E0050: s is static
  static def main(args: String[]): Int { return 0 }
}
```

修正：去掉 `static`，或者把實例作為參數明確傳入。

`extension` 方法裡的 `super` 也是 E0050，但有自己的訊息：接收者是 `this`，所以請在它上面呼叫方法。

<!-- en: 6545da5cd9 -->
### `E0117`：`self` 已停用

`self` 曾是 `this` 的另一種寫法。它已經停用（RFC #2788），所以每個 `self` 都是這個錯誤。一個檔案裡的所有 `self` 會一次全部報告。在靜態程式碼中，E0117 取代 E0050。

```onion
class Counter {
  var n: Int
public:
  def this { self.n = 0 }   // E0117: write this.n
}
```

修正：寫 `this`。`onion migrate <path>` 會改寫您指定的檔案中的每個 `self`，包括字串裡 `#{...}` 中的。

<!-- en: 346985323d -->
### `E0118`：do 區塊的步驟不是該 monad 的值

在 `do[M]` 區塊中，每個 `x <- e` 的右邊和每條單獨的陳述式都必須是 `M` 的值。無論步驟是什麼型別，代碼都相同（以前 `void` 的步驟是 E0040，其他型別是 E0005）。

```onion
val r = do[Option] { x <- 42; yield x }   // E0118: 42 is an Int, not an Option
val s = do[Option] { x <- [1, 2]; yield x } // E0118: a List is another monad, not an Option
```

另一個 monad 的步驟也是 E0118：每個 `do` 區塊只在一個 monad 中工作。

修正：把值包裝起來（`x <- Option::some(42)`），或者在區塊外用 `val` 繫結普通的值。副作用放在 `yield` 區塊裡：`yield { println(".."); x }`。

<!-- en: c83cdcd676 -->
### `E0119`：`sum` 需要元素型別的 `Numeric` 實例

`sum` 適用於元素型別有 `Numeric` 實例的清單：`Int`、`Long`、`Double`、`Float`、`BigInteger` 和 `BigDecimal`。其他元素型別（`Short`、`Number`、使用者定義的型別）是 E0119。以前的訊息說找不到名為 `instance` 的型別。

```onion
val xs: List[Short] = [1 as Short]
xs.sum()   // E0119: sum needs a Numeric instance for Short
```

修正：用 `xs.sumBy { x -> x.doubleValue() }` 得到 `Double` 總和，或者在 `import { onion.typeclass.Numeric }` 之後宣告 `instance Numeric[Short] { ... }`。

<!-- en: 4e7aefe4e0 -->
### `E0058`：找不到標籤

帶標籤的 `break`/`continue` 指定的標籤不屬於任何外圍迴圈。

```onion
class Test {
public:
  static def main(args: String[]): void {
    foreach i: Int in 0..3 {
      break nosuch   // E0058: no enclosing loop labeled nosuch
    }
  }
}
```

修正：給目標迴圈加上標籤（`outer: foreach ... { break outer }`），或者改正標籤的拼寫。

<!-- en: 166a136a77 -->
## 模式比對錯誤

<!-- en: 53afec7fee -->
### `E0042`：模式比對不完整

對 sealed 型別的 `match` 沒有涵蓋所有情況。

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Rect(w: Int, h: Int) conforms Shape

shape match {
  case Circle(r) => println("circle")
  // missing Rect case → E0042
}
```

<!-- en: 00f71d3d40 -->
### `E0043`：未知的具名引數

呼叫時用 `name = value` 寫的引數名稱，與解析到的方法、建構子或函式的任何參數都不相符。

```onion
class T {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, nope = 2) }   // E0043: f has no parameter named nope
}
```

修正：對照目標的宣告，檢查引數名的拼寫。

<!-- en: 31235725fc -->
### `E0044`：引數重複

一次呼叫中同一個參數繫結了兩次，例如具名引數重複了同一呼叫中前面已經用過的名字。

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, x = 2) }   // E0044: x is already bound
}
```

修正：去掉重複的繫結。

<!-- en: eca6d47e80 -->
### `E0045`：具名引數之後出現位置引數

呼叫在具名引數後面又寫了位置引數。一旦開始給引數加上名字，之後的每個引數都必須具名，否則無法確定位置引數對應哪一個參數。

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, 2) }   // E0045: 2 comes after a named argument
}
```

修正：給剩下的引數都加上名字，或者把位置引數移到前面。

<!-- en: 82b28f7ae2 -->
### `E0046`：解構模式的繫結個數不對

解構的 `val`/`var (a, b, ...)` 宣告（或巢狀的解構模式）寫出的變數個數與記錄的組成部分個數不同。

```onion
record Point(x: Int, y: Int)
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b, c) = new Point(1, 2)   // E0046: Point has 2 fields, 3 bindings given
    return 0
  }
}
```

修正：讓繫結的個數與記錄的組成部分個數一致。

<!-- en: cfe613d755 -->
### `E0047`：不是記錄型別

對型別不是記錄的值使用了解構的 `val`/`var (a, b, ...) = expr`，沒有可以按位置繫結的組成部分。

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b) = "not a record"   // E0047: String is not a record type
    return 0
  }
}
```

修正：解構記錄的值，或者用普通的 `val`/`var` 繫結整個值。

<!-- en: 642ae5ef31 -->
### `E0059`：無效的正規表示式字面值

`re"..."` 字面值（單獨使用、在 `match case` 中，或在 `from re"..."` 子句中）不是正確的正規表示式。編譯時就會驗證，所以錯誤的模式不會等到執行時才拋出 `PatternSyntaxException`。

```onion
val p = re"(unclosed"   // E0059: invalid regular expression literal
```

修正：改正模式。

<!-- en: ccfba498e0 -->
### `E0131`：無效的時長字面值

`duration"..."` 字面值的文字不是時長。

```onion
val limit = duration"5 minutes"   // E0131
```

修正：用單位 `w`、`d`、`h`、`m`、`s` 和 `ms` 寫出數字，從大到小：`duration"5m"`、`duration"1h30m"`。

<!-- en: eb89a48646 -->
### `E0060`：正規表示式擷取組與繫結的個數不相符

`case re"..." (b1, b2, ...)` 模式（或 `record ... from re"..."` 子句）寫出的繫結或組成部分個數與模式的擷取組個數不同。

```onion
"x" match {
  case re"(\d+)-(\d+)" (a) => a   // E0060: pattern has 2 groups, 1 binding given
  case _ => "no"
}
```

修正：讓繫結（或記錄的組成部分）的個數與模式的擷取組個數一致。

<!-- en: c5e26879b8 -->
## 解析器錯誤

解析器錯誤沒有 `E` 代碼，它們報告遇到的記號和期望的記號。

```
Test.on:2:10: Syntax error. Encountered "{", but expecting ";"
```

<!-- en: 4bd6ecef53 -->
## 警告

與 `E` 代碼不同，`W` 代碼預設不會讓編譯失敗（`--warn error` 會把它們變成錯誤），並且可以用 `--Wno` 單獨關閉（每個代碼的 `--Wno` 名字見[編譯器工具](../tools/compiler.md#-wno-codes)）。

標有 **(reserved)**（保留）的代碼已經宣告，也可以用 `--Wno` 指定，但還沒有任何編譯階段會報告它，所以它不會出現在建置記錄檔裡。

| 代碼 | 含義 |
|------|---------|
| `W0001` | 未使用的變數 |
| `W0002` | 未使用的匯入（保留） |
| `W0003` | 無法到達的程式碼 |
| `W0004` | 已棄用的功能（保留） |
| `W0005` | 變數遮蔽 |
| `W0006` | 未使用的參數 |
| `W0007` | 空區塊（保留） |
| `W0008` | 多餘的型別轉換（保留） |
| `W0009` | 可能的空參考（保留） |
| `W0010` | 不必要的型別轉換（保留） |
| `W0011` | 未檢查的轉換：`e as D` 的執行時檢查無法驗證 D 的型別引數（`o as List[String]`）或型別變數 D（`o as T`）。向上轉換、引數全為 `Object`，以及引數可由來源得出的向下轉換（`ls as ArrayList[String]`）不會警告 |
| `W0012` | 把 null 賦給不可為 null 的型別 |
| `W0013` | 可疑的字串內插語法 |
| `W0014` | 因為定義了 main，頂層陳述式被忽略 |
| `W0015` | 裝箱的平台值被隱含拆箱成非 null 基本型別 |
| `W0016` | 有 `@TailRecursive` 註解，但該方法或它的相互遞迴組無法最佳化 |
| `W0017` | 函式庫 jar 的 `META-INF/onion/effect-table.txt` 格式錯誤，被整體忽略（報告 jar 和行號） |
| `W0018` | 函式庫 jar 的效果表寫了 jar 之外的類別，這些項目被忽略 |
| `W0019` | 不可變建造器方法（`Http.Request.header` 等）的結果作為陳述式被丟棄，所以這次呼叫什麼也不做。對 `String`、`List`、`java.time` 的值或 `BigDecimal` 的修改副本也是如此：`xs.sort()` 和 `s.trim()` 不會改變 `xs` 和 `s` |
| `W0020` | `extension` 方法的名字和參數個數與已有成員（自己的或繼承的）完全相同；已有成員總是優先，所以擴充方法永遠不會被呼叫 |
| `W0021` | 方法可能破壞 `history`：求解器找到了反例（只是警告，因為它可能依賴程式永遠不會遇到的整數繞回） |
| `W0022` | 沒有檢查 Shape 的契約：它的值型別無法取樣 |
| `W0023` | 建置沒有執行某個契約述詞：它的效果超出了 `mutate`（會列印、做 I/O 或呼叫 `unknown` 的東西），或者沒有在 10 秒內結束；也用於往返檢查（`E0114`）會執行帶有這種效果的程式碼、或沒有及時結束的 `Shape` |
| `W0024` | 方法寫入了 `history` 寫出的欄位，而沒有檢查能確定 history 是否仍然成立：欄位不是 `Int`；求解器無法對方法主體建模；寫入發生在 lambda 裡；證明需要類別的 `invariant`（編譯時還沒有任何東西能證明 invariant，所以建構子可能破壞它）；或者 history 不是 `x >= old(x)`、`x <= old(x)`、`x == old(x)` 的形式。這裡的 history 沒有任何保證 |
| `W0025` | 覆寫可能破壞它繼承的契約：求解器找到了反例（只是警告，因為它可能依賴程式永遠不會遇到的整數繞回） |
| `W0026` | `--contracts runtime` 在執行時不強制執行某個契約子句，並給出原因（用警告說明，沒有守護的子句絕不會悄無聲息） |
| `W0027` | 方法的契約是被信任的，沒有經過驗證（`@Trusted`）：不檢查它的主體，呼叫者依賴它；每次使用都會列出 |
| `W0028` | 方法可能破壞它的 `ensures`：求解器找到了讓主體結束時子句為假的值 |
| `W0030` | 沒有 `override` 的方法與繼承來的具體方法只差 `?` 或裝箱（`dec(k: Int?)` 與 `Base.dec(k: Int)`，或反過來），所以它是單獨的多載，透過父型別呼叫會執行父類別的方法。覆寫必須與父類別的參數型別完全一致：加上 `override` 並使用那些型別（`override def dec(k: Int)`），或者重新命名方法，保留為單獨的方法 |
| `W0031` | 萬用字元匯入（`import { totally.nonexistent.pkg.* }`）的套件在 JDK、classpath 和原始碼中都沒有任何類別。請檢查拼寫，或者把 jar 加入 classpath。 |
| `W0032` | 不再報告。現在，無論程式從哪個檔案啟動，讀取頂層 `val` 的類別都會看到它已經設定好。 |
| `W0033` | 在型別的位置把函式型別寫成了 `Function1[A, B]`（或 `Function0[R]`、`Function2[A, B, R]` 等）。它與 `A -> B`、`() -> R`、`(A, B) -> R` 是同一個型別，請寫箭頭形式。`onion migrate` 會改寫所有位置。帶限定名的 `onion.Function1[...]` 和 `import` 中的不會報告。 |
| `W0034` | `String` 的 `split` 接受正規表示式，而這裡給它的是一個特殊字元：`path.split(".")` 得不到任何部分，`split("\|")` 會在任意兩個字母之間切開。要在該字元本身處切分，請寫 `path.split(re"\.")`，它給出的也是 `List`。 |

<!-- en: bf2566f419 -->
## 所有診斷代碼

上面各節用範例說明了最容易遇到的代碼。下表列出所有 `E` 和 `I` 代碼，所以建置記錄檔中出現的代碼總能在這裡查到。`W` 代碼見上面的[警告](#warnings)。

| 代碼 | 含義 |
|------|---------|
| `I0000` | 編譯器內部錯誤：編譯器的 bug，不是您的程式的問題 |
| `E0000` | 需要型別 …，卻使用了型別 … |
| `E0001` | 運算子 … 不適用於型別 … |
| `E0002` | 找不到變數 |
| `E0003` | 找不到類別 |
| `E0004` | 找不到欄位 ….… |
| `E0005` | 找不到適用於 ….…(…) 的方法 |
| `E0006` | 方法有歧義 |
| `E0007` | 區域變數 … 重複定義 |
| `E0008` | 類別 … 重複定義 |
| `E0009` | 欄位 ….… 重複定義 |
| `E0010` | 方法 ….…(…) 重複定義 |
| `E0011` | 全域變數 … 重複定義 |
| `E0012` | 函式 …(…) 重複定義 |
| `E0013` | 不能從類別 … 存取方法 ….…(…) |
| `E0014` | 不能從類別 … 存取欄位 ….… |
| `E0015` | 類別 … 不能從類別 … 存取 |
| `E0016` | 包含 … 的繼承關係存在循環 |
| `E0018` | 類別 … 的繼承非法：… |
| `E0019` | 不能呼叫方法 ….… |
| `E0020` | 這個方法不能回傳值 |
| `E0021` | 找不到適用於 …(…) 的建構子 |
| `E0022` | 建構子有歧義 |
| `E0023` | 需要介面，卻使用了型別 … |
| `E0025` | 建構子 …(…) 重複定義 |
| `E0026` | 產生的方法 ….…(…) 重複定義 |
| `E0027` | 型別 … 無法裝箱 |
| `E0028` | 需要左值 |
| `E0029` | 型別參數 … 重複定義 |
| `E0030` | 型別 … 不接受型別引數 |
| `E0031` | 型別 … 需要 … 個型別引數，卻給出了 … 個 |
| `E0032` | 型別引數 … 必須是參考型別 |
| `E0033` | 方法 ….… 不接受型別引數 |
| `E0034` | 方法 ….… 需要 … 個型別引數，卻給出了 … 個 |
| `E0035` | 擦除後的 JVM 簽章衝突：….…… |
| `E0036` | 不能給 val … 賦值 |
| `E0037` | 類別 … 必須實作抽象方法 …(…)，或者宣告為 abstract |
| `E0038` | 不能實例化抽象類別 … |
| `E0039` | 方法 …(…) 不能覆寫 … 中的 final 方法 |
| `E0040` | 不能在基本型別 … 上呼叫方法 … |
| `E0041` | 型別 … 不是有效的方法呼叫目標 |
| `E0042` | 模式比對不完整 |
| `E0043` | 未知的參數名：… |
| `E0044` | 引數重複：… |
| `E0045` | 具名引數之後不允許出現位置引數 |
| `E0046` | 解構模式的繫結個數不對 |
| `E0047` | … 不是記錄型別，或者不存在 |
| `E0048` | break 只能用在迴圈裡 |
| `E0049` | continue 只能用在迴圈裡 |
| `E0050` | 靜態情境中沒有目前實例 |
| `E0051` | 方法 … 需要回傳型別 |
| `E0052` | lambda 參數 … 必須指定型別 |
| `E0053` | 發現型別別名循環：… |
| `E0054` | 型別別名重複：… |
| `E0055` | 函式 … 需要主體 |
| `E0057` | 型別參數 … 的值可能為 null，不能直接存取 |
| `E0058` | 沒有任何外圍迴圈定義了標籤 … |
| `E0059` | 無效的正規表示式字面值：… |
| `E0060` | 正規表示式模式有 … 個擷取組，卻給出了 … 個繫結 |
| `E0061` | 記錄的組成部分 … 的型別是 …，無法由 `…` 子句派生 |
| `E0062` | 記錄的組成部分 … 的型別是 …，derive! 無法序列化 |
| `E0063` | 未知的 derive! 標記 `…` |
| `E0066` | 不允許使用原始型別 …；請寫出型別引數（例如 |
| `E0067` | 方法 … 可能到達主體末尾而沒有回傳 … |
| `E0068` | 方法 …(…) 標有 override，卻沒有覆寫 … 的父類別或介面中的任何方法 |
| `E0069` | 區域 val … 必須在宣告處初始化 |
| `E0070` | 型別 … 的值可能為 null，不能直接存取 |
| `E0071` | … 是變數，不是型別 |
| `E0072` | 抽象方法 … 不能有主體（主體會被悄悄忽略） |
| `E0073` | foreach 不能直接走訪 Map（…） |
| `E0076` | 未知的 shape 格式 `…` |
| `E0077` | tool `…` 在這裡執行 `…`（呼叫 …），卻沒有宣告它 |
| `E0078` | tool `…` 宣告了能力 `…`，但主體中沒有任何東西能執行它 |
| `E0079` | tool `…` 有無效的能力 `…`：… |
| `E0081` | tool 的參數無法從命令列轉換 |
| `E0082` | tool 名 `…` 重複 |
| `E0083` | 針對 … 的 catch 子句永遠無法到達：前面針對 … 的 catch 子句已經處理了它 |
| `E0084` | … 上的擴充方法 …(…) 重複 |
| `E0085` | 靜態方法 … 必須有主體 |
| `E0086` | … 中的記錄的組成部分 … 重複 |
| `E0087` | 類別 … 有主建構子，所以每個 `def this` 都必須委託給它 |
| `E0088` | … 的建構子委託永遠到達不了呼叫父類別的建構子 |
| `E0089` | 記錄或列舉不能宣告 `def this`：… 已經有規範建構子 |
| `E0090` | 在 … 的物件存在之前，建構子的委託引數中使用了 `this` |
| `E0091` | … 是類別，不是變數 |
| `E0092` | 不能用 `new` 實例化基本型別 … |
| `E0093` | `…` 的參數 `…` 和 `…` 會對應同一個命令列旗標 `--…` |
| `E0094` | `main` 的參數 `…` 的型別是 …，無法從命令列引數讀取 |
| `E0095` | `main` 的 String[] 或 List 參數 `…` 不在支援的位置 |
| `E0096` | 抽象方法 … 不能是私有的 |
| `E0097` | 實例 … 已經定義（每個（trait，型別）最多一個實例） |
| `E0098` | 列舉 … 混用了共享參數和 `case` |
| `E0099` | 列舉 … 不能有型別參數 |
| `E0100` | 這個 `case` 用 `,` 組合了多個型別、解構、正規表示式或繫結模式 |
| `E0101` | 這個 lambda 接受 … 個參數，但所需的函式型別 … 接受 … 個 |
| `E0102` | 針對 … 的 extension 區塊已經定義（請把同一型別的方法合併到一個區塊裡） |
| `E0103` | `foreach (a, b) in ...` 走訪 Map 的項目，或者拆開記錄、項目、清單或陣列型別的元素，但這裡是 … |
| `E0104` | …(): … 不能覆寫 ….…(): …（只要有一個回傳型別是基本型別，兩者就必須相同） |
| `E0105` | `…` 子句是契約，而契約已關閉（請用 `--contracts check` 編譯） |
| `E0106` | 這個契約呼叫了 …，它 …（契約不能做 I/O 或寫記憶體） |
| `E0107` | `old(...)` 只能用在 `ensures` 或 `history` 中 |
| `E0108` | 這個 `history` 不是預序：… 不同時滿足自反性和傳遞性 |
| `E0109` | 這次寫入可能破壞 … 上的 history … |
| `E0110` | `invariant` 或 `history` 寫出了儲存可變物件的欄位，或者這樣的欄位透過另一個物件寫入 |
| `E0111` | 帶有 `invariant` 或 `history` 的類別擴充了 Java 類別 |
| `E0112` | 從 … 執行時，這個方法破壞了 history … |
| `E0113` | 建置執行封閉述詞 … 時，它是 … |
| `E0114` | Shape … 違反了它的往返契約 |
| `E0115` | `super.…(...)` 呼叫了 … 的抽象方法 |
| `E0116` | 類別 … 從 … 中的每一個都繼承了預設的 …(…)，而它們之中沒有一個覆寫其他的 |
| `E0117` | `self` 已停用；請寫 `this` |
| `E0118` | do 區塊中 `<-` 的右邊（或陳述式）必須是該 monad 的值，但這裡是 … |
| `E0119` | `sum` 需要元素型別的 `Numeric` 實例：Int、Long、Double、Float、BigInteger 和 BigDecimal 可以；其他型別請寫 `xs.sumBy { x -> x.doubleValue() }` |
| `E0120` | 註解 …：未知的目標、未知的 retention、不允許的組成部分型別或預設值 |
| `E0121` | 列舉 … 帶有 `case`，所以主體只能宣告方法 |
| `E0122` | 列舉 … 只能有 json shape |
| `E0123` | 這裡需要 …，但寫的是 …。形式是：… |
| `E0124` | 沒有匯入 …；請加上 `import syntax { … }` |
| `E0125` | 沒有這樣的語法可以匯入，或者 … 可能是 … 或 … |
| `E0126` | 語法定義：模式或範本無法工作 |
| `E0127` | 語法定義用 `error("...")` 給出的訊息 |
| `E0128` | … 中的方法 …(…) 實作了介面 … 的方法，所以必須是公開的 |
| `E0129` | 這個 `match` 用作值，所以需要 `case _ =>` |
| `E0130` | 欄位 … 沒有值 |
| `E0131` | 「…」不是時長 |

<!-- en: 73c9499ed9 -->
## 另請參閱

- [語言規格](specification.md)
- [標準函式庫](stdlib.md)
