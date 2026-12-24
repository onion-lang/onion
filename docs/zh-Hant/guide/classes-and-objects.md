<!-- en: 338998e867 -->
# 類別與物件

Onion 是物件導向語言，完整支援類別、繼承與介面。

<!-- en: fa0ccdd31c -->
## 類別定義

<!-- en: 1e0ee94abc -->
### 基本類別

用 `class` 關鍵字定義類別：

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
```

<!-- en: f0d329579c -->
### 建立物件

用 `new` 關鍵字建立物件：

```onion
val person: Person = new Person("Alice", 30)
println(person.greet())  // "Hello, I'm Alice"
```

<!-- en: 4d281c26a9 -->
## 主要建構子

宣告類別的精簡寫法：類別名稱後面的參數就是主要建構子。`val`/`var` 參數會成為自動指派的公開欄位（final／可變）；一般參數只存在於建構子中：父類別的引數與欄位初始值可以讀取它，方法不行。預設值與具名引數的用法和其他地方相同。

```onion
class Point(val x: Int, val y: Int) {
public:
  def dist(): Int { return this.x * this.x + this.y * this.y }
}

class Conf(val host: String = "localhost", var port: Int = 8080)

class Animal(val name: String)
class Dog(name: String, val breed: String) extends Animal(name)   // body-less is fine

val p = new Point(3, 4)        // p.x, p.y readable; p.x = 9 is an error (val)
val c = new Conf(port = 9090)  // host defaults to "localhost"
```

在 `val`/`var` 前面加上 `private`、`protected` 或 `internal`，欄位就不會對外公開：

```onion
class Session(val user: String, private val key: String, private var hits: Int = 0) {
public:
  def touch(): Int { hits++; return hits }
}

val s = new Session("ann", "k1")
println(s.user)      // s.key is an error (E0014)
```

有主要建構子的類別仍可用 `def this` 宣告更多建構子，而每一個都要以 `: this(...)` **委派給主要建構子**。請見下方的[建構子](#constructors)。

<!-- en: 6d56162552 -->
## 欄位

<!-- en: 17cac7b0ec -->
### 實例欄位

用 `val`（不可變）或 `var`（可變）宣告實例欄位，並以 `this.field` 存取：

```onion
class Counter {
  var count: Int

  public:
    def this {
      this.count = 0
    }

    def increment: void {
      this.count = this.count + 1
    }

    def getCount: Int = this.count
}
```

<!-- en: b63710411c -->
### 存取修飾

成員**預設是私有的**。用 `public:` 標示公開成員：

```onion
class BankAccount {
  var balance: Double  // Private (default)
  val accountNumber: String  // Private

  public:
    val owner: String  // Public

    def this(owner: String, initial: Double) {
      this.owner = owner
      this.balance = initial
      this.accountNumber = "UNKNOWN"
    }

    def deposit(amount: Double): void {  // Public method
      this.balance = this.balance + amount
    }

    def getBalance: Double = this.balance  // Public method
}
```

`internal` 成員不論寫在哪個區段，都只在所屬模組內看得到：

```onion
module app.core
class Cache {
  internal var hits: Int                  // any class of app.core reads and writes it
public:
  def this { hits = 0 }
  internal def reset(): void { hits = 0 } // not callable from another module: E0013
}
```

- 它會編譯成 package-private 成員，因此同一個套件中的 Java 程式碼也能使用。
- `internal class` 只能在所屬模組中指名（在其他地方是 E0015）。
- 沒有存取修飾的 Java 成員或類別也遵循同樣的規則：與套件同名的模組可以使用它。

<!-- en: 2e56c3dcde -->
### 靜態成員

靜態成員屬於類別，不屬於實例：

```onion
class MathUtils {
  public:
    static val PI: Double = 3.14159

    static def square(x: Double): Double = x * x

    static def circleArea(radius: Double): Double = MathUtils::PI * radius * radius
}

// Access static members with ::
val pi: Double = MathUtils::PI
val area: Double = MathUtils::circleArea(5.0)
```

<!-- en: b6db85d169 -->
## 建構子

Onion 採用 Scala 與 Kotlin 的主要／次要建構子模型。

- **主要建構子**是類別名稱後面的參數列，加上 `extends` 子句的引數。父類別的建構子在這裡呼叫，每個 `val`/`var` 參數也在這裡存入欄位。
- **次要建構子**是類別主體中的 `def this(...)`。在有主要建構子的類別中，每個次要建構子都以 `: this(...)` 直接或透過另一個次要建構子委派給它。這條規則保證主要建構子的 `val` 欄位絕不會在初始化前被看到，也保證父類別一定依 `extends` 子句所寫的方式建構。

```onion
class Point(val x: Int, val y: Int) {
public:
  def this(x: Int) : this(x, 0) { }      // secondary: delegates to the primary
  def this : this(0) { }                 // secondaries may chain
  def dist(): Int { return x * x + y * y }
}

val a = new Point(3, 4)
val b = new Point(3)                     // y == 0
val c = new Point()                      // x == 0, y == 0
```

在有主要建構子的類別中，其他任何帶參數的 `def this` 都是錯誤（`E0087`）。

<!-- en: 8b3a6bfaf1 -->
### 建構時執行的程式碼

與主要建構子並列、沒有參數的 `def this { ... }`，會在每次 `new` 時執行：

```onion
class Grid(val rows: Int, val cols: Int, fill: (Int, Int) -> Int) {
  val cells: Int[][] = new Int[rows][cols]
public:
  def this {
    if rows < 1 { throw new IllegalArgumentException("rows: #{rows}") }
    foreach r in 0..<rows { foreach c in 0..<cols { cells[r][c] = fill(r, c) } }
  }
  def at(r: Int, c: Int): Int = cells[r][c]
}

println(new Grid(2, 3, (r, c) -> r * 10 + c).at(1, 2))   // 12
```

- 它在參數存入、欄位初始值執行完之後執行。
- 它可以讀取主要建構子的每個參數。對 `val`/`var` 參數的名稱指派，就會設定該欄位。
- 一個類別最多只能有一個。`throws` 寫在主體之前，和方法一樣。
- 會委派的 `def this : this(0) { }` 仍是一般的建構子。

<!-- en: 71a1f4e000 -->
### 父類別的引數

父類別建構子的引數寫在 `extends` 子句，也只能寫在那裡。次要建構子則透過委派給主要建構子來使用它們：

```onion
class Animal(val name: String)

class Dog(name: String, val breed: String) extends Animal(name) {
public:
  def this(name: String) : this(name, "mixed") { }
}
```

沒有參數列、但 `extends` 帶有引數的類別，會有一個沒有參數的主要建構子來傳遞這些引數，和 Kotlin、Scala 的解讀相同：

```onion
class Rex extends Animal("Rex") { }      // new Rex().name == "Rex"
```

<!-- en: a237939e50 -->
### 沒有主要建構子的類別

既沒有參數列、`extends` 也沒有引數的類別，就沒有主要建構子。它的 `def this` 建構子會隱含呼叫父類別的無參數建構子，也可以互相委派：

```onion
class Rectangle {
  val width: Int
  val height: Int
public:
  def this(w: Int, h: Int) {
    this.width = w
    this.height = h
  }
  def this(size: Int) : this(size, size) { }
  def this : this(0) { }
}
```

這樣的類別無法把引數傳給父類別；有需要時請寫主要建構子。（以前的寫法 `def this(x) : (x) { }` 可以做到，但已不存在；編譯器遇到它時會提示改用 `extends` 子句。）

<!-- en: 6c16e968b3 -->
### 欄位初始值

欄位初始值在主要建構子存好參數之後執行。它們可以讀取主要建構子的每個參數，不論有沒有 `val`/`var`：

```onion
class Account(val opening: Int) {
public:
  var balance: Int = opening        // reads the field the primary just stored
  var history: List[Int] = [opening]
}

class Timer(seconds: Int) {
public:
  val millis: Long = seconds * 1000L   // reads the constructor's parameter
}
```

不論 `new` 經過哪個建構子，它們都只在主要建構子中執行一次。一般參數（沒有 `val`/`var`）仍然不是欄位：

- 方法或 `static` 初始值若讀取它，就是錯誤（`E0002`）。要在那裡使用，請宣告為 `val` 或 `var`。
- 在初始值中，它優先於同名的欄位。
- 初始值中的 lambda 在建構子返回後仍保有它的值。

當值本身指出型別時，可以省略欄位的型別：`new T(...)`、字面值，或 `(e as T)`：

```onion
class Cache {
  val lock = new java.util.concurrent.locks.ReentrantLock()
  val seen = new java.util.HashSet[String]()
  var hits = 0
}
```

- 其他任何值，例如呼叫或 list 字面值，都需要型別：`val history: List[Int] = []`。
- `new T(...)` 的型別就是 `T`。要保留較寬的型別請寫出來：`val seen: Set[String] = ...`。

<!-- en: bde9a8f719 -->
### 受檢例外

建構子和方法一樣，用主體前的 `throws` 宣告會擲出的受檢例外。Onion 不檢查它們；Java 的呼叫端則必須捕捉或宣告。

```onion
import { java.io.IOException }

class Source(val path: String) {
public:
  def this(dir: String, name: String) : this(dir + "/" + name) throws IOException {
    if name == "" { throw new IOException("no name") }
  }
}
```

<!-- en: ceb863bd54 -->
### 建構子引數不能做的事

求取委派引數的值時，物件還不存在，因此在 `: this(...)` 或 `extends B(...)` 中既不能讀取 `this`，也不能讀取欄位（`E0090`）；請改傳參數或常數。該位置的閉包沒有問題，它會捕捉 `this`，之後才執行。兩個建構子互相循環委派會被拒絕（`E0088`），而不是等到 `new` 時堆疊溢位。記錄與 enum 有自己的標準建構子，不能再宣告別的（`E0089`）。

記錄可以在沒有參數的 `def this` 中檢查元件：

```onion
record Interval(lo: Int, hi: Int) {
public:
  def this {
    if lo > hi { throw new IllegalArgumentException("lo > hi") }
  }
}
```

- 它在每次建構時執行，包括 `copy`，而且在元件存入之前。
- 它把元件當成變數。對元件指派會改變存入的值。
- 它不能包含 `return`，而且一個記錄最多只能有一個（`E0089`）。

主要建構子一定是公開的。若類別想要私有建構子（工廠方法模式），就不宣告主要建構子，而在預設（私有）區段使用 `def this`。

<!-- en: f10f482f08 -->
## 方法

<!-- en: 8464c07e21 -->
### 實例方法

操作實例資料的方法：

```onion
class Circle {
  val radius: Double

  public:
    def this(r: Double) {
      this.radius = r
    }

    def area: Double = 3.14159 * this.radius * this.radius

    def circumference: Double = 2.0 * 3.14159 * this.radius
}

val circle: Circle = new Circle(5.0)
println("Area: " + circle.area())
```

<!-- en: 14768d1997 -->
### 方法多載

名稱相同但參數不同的多個方法：

```onion
class Printer {
  public:
    def print(value: Int): void {
      println("Int: " + value)
    }

    def print(value: String): void {
      println("String: " + value)
    }

    def print(value: Double): void {
      println("Double: " + value)
    }
}

val printer: Printer = new Printer
printer.print(42)
printer.print("Hello")
printer.print(3.14)
```

<!-- en: ab85b944a7 -->
### Getter 與 Setter 方法

```onion
class Person {
  var name: String = ""
  var age: Int

  public:
    def getName: String = this.name

    def setName(name: String): void {
      this.name = name
    }

    def getAge: Int = this.age

    def setAge(age: Int): void {
      if age >= 0 {
        this.age = age
      }
    }
}
```

<!-- en: 3f4a46f79a -->
## `this` 參考

用 `this` 指向目前的實例：

```onion
import {
  javax.swing.JButton;
  java.awt.event.ActionEvent;
  java.awt.event.ActionListener;
}

class ButtonHandler conforms ActionListener {
  public:
    def actionPerformed(event: ActionEvent): void {
      val button: JButton = event.getSource() as JButton
      button.addActionListener(this)  // Reference to this instance
    }
}
```

`this` 只能在實例的情境中使用；靜態方法與靜態欄位不能引用它。

Onion 以前接受 `self` 作為 `this` 的另一種寫法。它已停用：現在 `self` 是錯誤 E0117，`onion migrate` 會改寫它（請見[移轉指南](../migration/pre-1.0.md)）。

<!-- en: 4610565bc0 -->
## 記錄

記錄是精簡的不可變資料類別，會自動產生 `equals`、`hashCode`、`toString` 和 `copy`：

```onion
record Point(x: Int, y: Int)

val p = new Point(1, 2)
p.x()                       // component access (methods)
p.copy(y = 9)               // partial copy with named arguments
p.copy()                    // full clone
p.copy(5, 6)                // positional copy
```

記錄搭配密封介面時可用於 `match` 模式比對，也可以有型別參數：

```onion
record Pair[A, B](first: A, second: B)

val p = new Pair[String, Integer]("gen", 9)
val (s, n) = p                 // destructuring declaration
p.copy(second = 42)            // named-argument copy
```

記錄也可以帶有 `{ ... }` 主體來放方法（實例方法、靜態工廠、私有輔助方法與運算子方法），和類別或 enum 一樣。這些方法看得到自動產生的元件存取方法：

```onion
record Fraction(num: Int, den: Int) {
public:
  static def of(n: Int, d: Int): Fraction {
    val g = gcd(Math::abs(n), d)
    return new Fraction(n / g, d / g)
  }
  def plus(o: Fraction): Fraction =         // backs the `+` operator
    Fraction::of(num() * o.den() + o.num() * den(), den() * o.den())
  def toDouble(): Double = (num() as Double) / (den() as Double)
private:
  static def gcd(a: Int, b: Int): Int { ... }
}

val third = Fraction::of(1, 3)
val one = third + third + third            // exactly 1/1
```

主體也可以宣告欄位。`static val` 是該記錄型別的常數；實例欄位在建立記錄時由元件計算而來：

```onion
record Circle(radius: Double) {
  val squared: Double = radius * radius      // private: before the first section
public:
  static val UNIT: Circle = new Circle(1.0)
  def area(): Double = squared * 3.14
}

println(Circle::UNIT.area())   // 3.14
```

只有元件會參與 `==`、`toString`、`copy` 和模式。

主體不能重新定義元件的存取方法：在 `Fraction` 中寫 `def num(): Int` 是 E0010。請改用別的方法名稱；帶參數的多載，例如 `num(scale: Int)`，則沒有問題。

<!-- en: 244abc2729 -->
## 泛型類別

類別可以在 `[]` 中宣告型別參數。參數在整個主體中都可當作一般型別使用：

```onion
class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}
```

建構子會推論型別引數，所以 `new Box(...)` 不需要 `[T]`（即「鑽石」寫法）。有預期型別時由它推論，否則由建構子引數推論，和泛型方法呼叫由引數推論的方式相同。明確寫出型別引數仍然可行，各種寫法都等價：

```onion
val b: Box[String] = new Box("x")           // T inferred from the expected type
val n: Box[Integer] = new Box(9)            // T inferred as Integer
val b2: Box[String] = new Box[String]("y")  // explicit — same result
val b3 = new Box("z")                       // T inferred from the argument
```

引數型別不同時，會取它們共有的型別，函式與建構子都一樣：

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

def pick[T](a: T, b: T): T = a

val shape: Shape = pick(new Circle(1), new Square(2))   // T is Shape
val n: Double = pick(1, 2.5)                            // T is Double
// pick("a", 1)                                         // ERROR E0000: nothing in common
```

- list 或 map 字面值會配合其他引數：`Shape` 旁邊的 `[new Square(2)]` 會成為 `List[Shape]`。
- 變數中的 list 保留自己的型別，因此另一個引數必須符合它。

lambda 若宣告了參數型別，也會納入考量：

```onion
class Loader[K, V](val load: K -> V) {}
val lengths = new Loader((k: String) -> k.length())     // Loader[String, Int]
```

由引數推論時，每個型別參數都必須由某個引數決定。若沒有任何東西能決定它們，單獨的泛型仍會被拒絕，請提供預期型別或明確的型別引數：

```onion
class Empty[T] { public: def this {} }

// val bad = new Empty()    // ERROR E0066: raw generic type Empty — nothing to
                            // infer T from; write `new Empty[String]()` or
                            // annotate the target
```

型別引數是不變的（`Box[Dog]` 不是 `Box[Animal]`）；請見[變數與型別](variables-and-types.md#generic-types-java-generics)。

<!-- en: 1976b78634 -->
## 運算子多載

二元運算子會對應到左運算元的慣例方法（與 Kotlin 相同）：`a + b` 呼叫 `a.plus(b)`，同樣地 `-` → `minus`、`*` → `times`、`/` → `div`、`%` → `rem`。複合指派（`a += b`）使用同一個方法。只要有 `String` 參與，`+` 仍是字串串接，而數值運算元仍使用基本型別的算術。

```onion
class Vec {
  val x: Int
  val y: Int
public:
  def this(x: Int, y: Int) { this.x = x; this.y = y }
  def plus(o: Vec): Vec { return new Vec(this.x + o.x, this.y + o.y) }
  def times(k: Int): Vec { return new Vec(this.x * k, this.y * k) }
}

val v = new Vec(1, 2) + new Vec(3, 4)   // Vec(4, 6)
val w = new Vec(1, 2) * 3               // Vec(3, 6)
```

一元的 `-a` 呼叫 `a.negate()`。

<!-- en: 9c2499c1cf -->
### 金額與大數

`BigDecimal` 和 `BigInteger` 不需另外匯入就有這些運算子：

```onion
import { java.math.BigDecimal }

val price = new BigDecimal("19.99")
var total = price * 3 + new BigDecimal("4.50")   // 64.47, exactly
total -= new BigDecimal("0.47")
println(-total / 7)                              // -9.142857142857142857142857142857143
```

- 另一個運算元可以是相同型別、`Int` 或 `Long`。`Double` 是 E0001，因為它並不精確。
- `BigDecimal` 的 `/` 保留 34 位有效數字，以四捨六入五成雙的方式進位。要自行選擇時請呼叫 `a.divide(b, 2, RoundingMode::HALF_UP)`。
- `==` 和 `equals` 一樣也比較小數位數：`1.0` 不等於 `1.00`。請用 `a.compareTo(b) == 0`。

<!-- en: 60d92cf7d1 -->
## Enum

Enum 會編譯成標準的 JVM enum。常數具有 `name()` / `ordinal()`；`values()` 和 `valueOf(String)` 的行為和 Java 相同。記錄式的參數讓 enum 可以帶資料：每個參數成為具有存取方法的 final 欄位，常數則傳入建構子引數。

```onion
enum Color { RED, GREEN, BLUE }

enum Planet(mass: Double) {
  MERCURY(3.3e23),
  EARTH(5.97e24)
}

println("" + Planet::EARTH.mass())
foreach p: Planet in Planet::values() {
  println(p.name() + " = " + p.mass())
}
Planet::valueOf("EARTH")     // works with java.lang.Enum.valueOf
```

Enum 可以在常數清單之後的存取區段中宣告方法：實例方法看得到該常數的資料，靜態方法看得到 `values()`。`static val` 也可以用，會在常數之後設定：

```onion
enum Planet(mass: Double) {
  MERCURY(3.3e23),
  EARTH(5.97e24)
public:
  def heavierThan(other: Planet): Boolean {
    return this.mass() > other.mass()
  }
}
```

<!-- en: deb8787400 -->
### 代數資料型別（`case` 項目）

當各項使用 `case` 關鍵字時，每一項都可以有**自己的**欄位。enum 就成為完整的積之和，代數資料型別不再需要手寫 `sealed interface` 加上多個 `record`：

```onion
enum Shape {
  case Circle(radius: Double)
  case Square(side: Double)
  case Origin
public:
  def area(): Double = this match {
    case c: Circle => c.radius() * c.radius() * 3.14
    case s: Square => s.side() * s.side()
    case o: Origin => 0.0
  }
}

val c: Shape = new Circle(2.0)
c.area()                      // 12.56
```

每個帶欄位的項目（`case Circle(radius: Double)`）都有具型別的欄位與存取方法；單例項目（`case Origin`）是沒有欄位的項目，寫成 `new Origin()`。enum 會展開成 `sealed interface`，每個項目一個 `record`，因此窮舉檢查（`E0042`）與 `match` 模式比對都自動具備。

項目也可以連同 enum 名稱一起寫：`new Shape.Circle(2.0)`、`case Shape.Circle(r) =>`。兩個名稱指的是同一個類別。

`case` 形式的 enum 是密封階層，而不是 `java.lang.Enum`，因此沒有 `values()`/`valueOf()`/`ordinal()`；需要它們時請用上述的一般常數形式。

由於它是密封階層，`case` 形式的 enum 可以有型別參數，這讓 `Option` 這類型別得以表達：

```onion
enum Opt[T] {
  case Some(value: T)
  case Nothing
}

def describe(o: Opt[String]): String = o match {
  case s: Some => "some: " + s.value()   // s is a Some[String] here
  case n: Nothing => "none"
}
```

這些參數會傳到產生的介面與每個項目的記錄，而型別模式會還原被比對值的型別引數：從 `Opt[String]` 比對出 `Some` 時，繫結的是 `Some[String]`，所以 `s.value()` 是 `String`，而不是單純的 `T`。一般常數形式不能有型別參數：它編譯成 `java.lang.Enum`，而 JVM 不允許它是泛型。

<!-- en: 19cedbd737 -->
### 需要自己子句的項目

`case` 那一行不能有主體、`derive!` 或 `from` 子句。若某個項目需要方法、建置時檢查的述詞、自己的 JSON 編碼或正規表示式剖析器，請在 enum 旁邊把它宣告成 `conforms` 該 enum 的 `record`，並拿掉 `case`：

```onion
enum Msg {
  case Ping(id: Int)
  case Pong(id: Int)
}

record Pang(id: Int) derive!(Json) conforms Msg {   // derive!/from go before conforms
public:
  static def idIsKept(): Boolean
    ensures result
    = new Pang(3).id() == 3
  def label(): String = "pang " + id()   // methods go under public:
}

def kind(m: Msg): String = m match {
  case p: Ping => "ping"
  case p: Pong => "pong"
  case p: Pang => Pang::toJson(p)   // leave this out and match reports E0042
}
```

這個記錄會加入 enum 的密封集合，因此 `match` 仍必須列出它。對泛型 enum，兩邊都要重寫型別參數：`record Some[T](value: T) conforms Opt[T]`。

<!-- en: 3bf4439c99 -->
## 巢狀型別

類別、記錄或 enum 的主體可以宣告型別：`class`、`record`、`interface` 或 `enum`。

```onion
class Parser {
  record Pending(name: String, at: Int)      // before the first section: private

public:
  final class Result {
    val count: Int
  public:
    def this(count: Int) { this.count = count }
  }
  enum Mode { STRICT, LOOSE }

  static def run(mode: Mode): Result = new Result(new Pending("x", 1).at())
}

val r: Parser.Result = Parser::run(Parser.Mode::STRICT)
```

- **名稱。** 在宿主內使用簡單名稱（`Result`）。在外面則要加上宿主（`Parser.Result`）。
- **沒有外層實例。** 巢狀型別就像 Java 的 `static` 巢狀類別。它看不到宿主的欄位與型別參數。
- **存取。** 由區段決定。位於 `private:` 區段或第一個區段之前的巢狀型別，只能在包含它的最外層型別中指名（否則是 E0015）。
- **宿主的成員。** 使用宿主的靜態成員時請加上宿主名稱（`Parser::run(...)`）。`private` 成員只屬於自己的型別：宿主與巢狀型別看不到彼此的私有成員。
- **深度。** 巢狀型別可以再宣告巢狀型別（`A.B.C`）。
- **Case enum。** 巢狀 `case` enum 的項目與它並列：`Draw.Shape` 有 `Draw.Circle`。
- **Java。** JVM 名稱是 `Parser$Result`；Java 程式碼寫成 `Parser.Result`。

介面主體或 trait 主體也可以宣告型別。它們是公開的，與方法並列：

```onion
sealed interface Res[T, E] {
  record Ok[T, E](value: T) conforms Res[T, E]
  record Err[T, E](error: E) conforms Res[T, E]
  def isOk(): Boolean = this is Ok
}

val r: Res[Int, String] = new Res.Ok[Int, String](3)
```

<!-- en: de84845990 -->
## 下一步

- [繼承](inheritance.md) - 擴展類別與實作介面
- [Java 互通](java-interop.md) - 使用 Java 類別
- [範例](../examples/oop.md) - 物件導向範例
