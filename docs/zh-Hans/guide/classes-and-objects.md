<!-- en: 338998e867 -->
# 类与对象

Onion 是面向对象的语言，完整支持类、继承和接口。

<!-- en: fa0ccdd31c -->
## 类定义

<!-- en: 1e0ee94abc -->
### 基本的类

用 `class` 关键字定义类：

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
### 创建对象

用 `new` 关键字创建对象：

```onion
val person: Person = new Person("Alice", 30)
println(person.greet())  // "Hello, I'm Alice"
```

<!-- en: 4d281c26a9 -->
## 主构造函数

声明类的简洁方式：类名后面的参数构成主构造函数。`val`/`var` 参数会成为公有字段（不可变/可变），并自动赋值；普通参数只存在于构造函数中：父类的实参和字段初始化器可以读取它们，方法则不能。默认值和命名参数的用法与其他地方相同。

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

在 `val`/`var` 前写 `private`、`protected` 或 `internal`，字段就不对外公开：

```onion
class Session(val user: String, private val key: String, private var hits: Int = 0) {
public:
  def touch(): Int { hits++; return hits }
}

val s = new Session("ann", "k1")
println(s.user)      // s.key is an error (E0014)
```

带有主构造函数的类仍然可以用 `def this` 声明更多构造函数，每一个都通过 `: this(...)` **委托给主构造函数**。见下面的[构造函数](#constructors)。

<!-- en: 6d56162552 -->
## 字段

<!-- en: 17cac7b0ec -->
### 实例字段

用 `val`（不可变）或 `var`（可变）声明实例字段，并通过 `this.field` 访问：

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
### 访问修饰符

成员**默认是私有的**。用 `public:` 标记公有成员：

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

`internal` 成员无论写在哪个区段，都只在自己的模块内可见：

```onion
module app.core
class Cache {
  internal var hits: Int                  // any class of app.core reads and writes it
public:
  def this { hits = 0 }
  internal def reset(): void { hits = 0 } // not callable from another module: E0013
}
```

- 它会编译成包私有成员，所以同一个包中的 Java 代码也能使用它。
- `internal class` 只能在自己的模块内引用（在别处是 E0015）。
- 没有访问修饰符的 Java 成员或类遵循同样的规则：可以在与该包同名的模块中使用。

<!-- en: 2e56c3dcde -->
### 静态成员

静态成员属于类，而不属于实例：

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
## 构造函数

Onion 采用与 Scala 和 Kotlin 相同的主/次构造函数模型。

- **主构造函数**是类名后面的参数列表，加上 `extends` 子句中的实参。父类的构造函数在这里调用，每个 `val`/`var` 参数也在这里存入对应的字段。
- **次构造函数**是类体中的 `def this(...)`。在有主构造函数的类中，每个次构造函数都用 `: this(...)` 直接或通过另一个次构造函数委托给主构造函数。正是这条规则保证了：主构造函数中的 `val` 字段绝不会在未初始化时被读到，父类也总是按 `extends` 子句所写的方式构造。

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

在有主构造函数的类中，其他任何带参数的 `def this` 都是错误（`E0087`）。

<!-- en: 8b3a6bfaf1 -->
### 构造时运行的代码

与主构造函数并列的无参 `def this { ... }`，每次 `new` 时都会运行：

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

- 它在保存参数并运行字段初始化之后运行。
- 它可以读取主构造函数的所有参数。给 `val`/`var` 参数的名字赋值，就是设置该字段。
- 一个类最多有一个。`throws` 写在它的主体之前，与方法相同。
- 进行委托的 `def this : this(0) { }` 仍是普通的构造函数。

<!-- en: 71a1f4e000 -->
### 父类的实参

父类构造函数的实参写在 `extends` 子句上，也只能写在那里。次构造函数通过委托给主构造函数来传递它们：

```onion
class Animal(val name: String)

class Dog(name: String, val breed: String) extends Animal(name) {
public:
  def this(name: String) : this(name, "mixed") { }
}
```

没有参数列表、但 `extends` 上带有实参的类，会有一个无参的主构造函数来传递这些实参，与 Kotlin 和 Scala 的解释相同：

```onion
class Rex extends Animal("Rex") { }      // new Rex().name == "Rex"
```

<!-- en: a237939e50 -->
### 没有主构造函数的类

既没有参数列表、`extends` 上也没有实参的类，没有主构造函数。它的 `def this` 构造函数会隐式调用父类的无参构造函数，也可以互相委托：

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

这样的类不能向父类传递实参；需要时请写一个主构造函数。（旧写法 `def this(x) : (x) { }` 曾用于此，现已不存在；编译器遇到它时会指引你使用 `extends` 子句。）

<!-- en: 6c16e968b3 -->
### 字段初始化器

字段初始化器在主构造函数存好参数之后运行。它们可以读取主构造函数的所有参数，不论有没有 `val`/`var`：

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

无论 `new` 走的是哪个构造函数，它们都在主构造函数中运行一次。普通参数（没有 `val`/`var`）仍然不是字段：

- 方法或 `static` 初始化器读取它是错误（`E0002`）。要在那里使用，就把它声明为 `val` 或 `var`。
- 在初始化器中，它优先于同名的字段。
- 初始化器中的 lambda 在构造函数返回之后仍然保留它的值。

当值本身写明了类型时，可以省略字段的类型：`new T(...)`、字面量或 `(e as T)`：

```onion
class Cache {
  val lock = new java.util.concurrent.locks.ReentrantLock()
  val seen = new java.util.HashSet[String]()
  var hits = 0
}
```

- 其他的值，例如调用或列表字面量，都需要写类型：`val history: List[Int] = []`。
- `new T(...)` 给出的正是 `T`。要保留更宽的类型，就把它写出来：`val seen: Set[String] = ...`。

<!-- en: bde9a8f719 -->
### 受检异常

构造函数与方法一样，在函数体之前用 `throws` 声明它抛出的受检异常。Onion 不检查它们；Java 调用方必须捕获或声明。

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
### 构造函数的实参中不能做什么

求值委托实参时，对象还不存在，所以在 `: this(...)` 或 `extends B(...)` 内不能读取 `this` 或字段（`E0090`）；请改为传入参数或常量。写在那里的闭包没有问题：它捕获 `this`，之后才运行。两个构造函数互相循环委托会被拒绝（`E0088`），而不是等到 `new` 时栈溢出。记录和枚举有自己的规范构造函数，不能再声明别的（`E0089`）。

记录可以在不带参数的 `def this` 中检查自己的组成部分：

```onion
record Interval(lo: Int, hi: Int) {
public:
  def this {
    if lo > hi { throw new IllegalArgumentException("lo > hi") }
  }
}
```

- 每次构造时都会运行，包括 `copy`，而且在存储各组成部分之前运行。
- 它把各组成部分看作变量。给其中一个赋值，就会改变存储的内容。
- 它不能包含 `return`，每个记录最多只能有一个（`E0089`）。

主构造函数总是公有的。需要私有构造函数的类（工厂方法模式）不声明主构造函数，而是在默认的（私有）区段中使用 `def this`。

<!-- en: f10f482f08 -->
## 方法

<!-- en: 8464c07e21 -->
### 实例方法

操作实例数据的方法：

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
### 方法重载

多个方法同名，但参数不同：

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
### getter 与 setter 方法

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
## `this` 引用

用 `this` 引用当前实例：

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

`this` 只在实例的上下文中可用；静态方法和静态字段不能引用它。

Onion 曾经接受 `self` 作为 `this` 的另一种写法。它已停用：现在 `self` 是错误 E0117，`onion migrate` 会改写它（见[迁移指南](../migration/pre-1.0.md)）。

<!-- en: 4610565bc0 -->
## 记录

记录是简洁的不可变数据类，自动生成 `equals`、`hashCode`、`toString` 和 `copy`：

```onion
record Point(x: Int, y: Int)

val p = new Point(1, 2)
p.x()                       // component access (methods)
p.copy(y = 9)               // partial copy with named arguments
p.copy()                    // full clone
p.copy(5, 6)                // positional copy
```

与 sealed 接口结合时，记录可以用于 `match` 模式匹配；记录也可以带类型参数：

```onion
record Pair[A, B](first: A, second: B)

val p = new Pair[String, Integer]("gen", 9)
val (s, n) = p                 // destructuring declaration
p.copy(second = 42)            // named-argument copy
```

与类和枚举一样，记录也可以带有包含方法的 `{ ... }` 主体：实例方法、静态工厂、私有辅助方法和运算符方法。这些方法可以使用自动生成的组成部分访问器：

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

主体中也可以声明字段。`static val` 是该记录类型的常量；实例字段在创建记录时由各组成部分计算得出：

```onion
record Circle(radius: Double) {
  val squared: Double = radius * radius      // private: before the first section
public:
  static val UNIT: Circle = new Circle(1.0)
  def area(): Double = squared * 3.14
}

println(Circle::UNIT.area())   // 3.14
```

只有组成部分会参与 `==`、`toString`、`copy` 和模式。

主体不能重新定义组成部分的访问器：在 `Fraction` 中写 `def num(): Int` 是 E0010。请给方法换个名字；带参数的重载则没有问题，例如 `num(scale: Int)`。

<!-- en: 244abc2729 -->
## 泛型类

类可以在 `[]` 中带类型参数。在整个类体中，参数可以当作普通类型使用：

```onion
class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}
```

构造函数会推断类型实参，所以 `new Box(...)` 不需要写 `[T]`（“菱形”写法）。有预期类型时从预期类型推断，否则从构造函数的实参推断，与泛型方法调用从实参推断的方式相同。显式写出类型实参仍然可以，各种写法都是等价的：

```onion
val b: Box[String] = new Box("x")           // T inferred from the expected type
val n: Box[Integer] = new Box(9)            // T inferred as Integer
val b2: Box[String] = new Box[String]("y")  // explicit — same result
val b3 = new Box("z")                       // T inferred from the argument
```

类型不同的实参会取它们共有的类型，函数和构造函数都是如此：

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

def pick[T](a: T, b: T): T = a

val shape: Shape = pick(new Circle(1), new Square(2))   // T is Shape
val n: Double = pick(1, 2.5)                            // T is Double
// pick("a", 1)                                         // ERROR E0000: nothing in common
```

- 列表或映射字面量会顺应其他实参：`[new Square(2)]` 旁边有一个 `Shape` 时，它就成为 `List[Shape]`。
- 变量中的列表保持自己的类型，所以另一个实参必须与它相符。

声明了参数类型的 lambda 也会参与推断：

```onion
class Loader[K, V](val load: K -> V) {}
val lengths = new Loader((k: String) -> k.length())     // Loader[String, Int]
```

按实参推断要求每个类型参数都能由某个实参确定。如果没有东西能确定它们，裸的泛型仍会被拒绝，这时请给出预期类型或显式的类型实参：

```onion
class Empty[T] { public: def this {} }

// val bad = new Empty()    // ERROR E0066: raw generic type Empty — nothing to
                            // infer T from; write `new Empty[String]()` or
                            // annotate the target
```

类型实参是不变的（`Box[Dog]` 不是 `Box[Animal]`）；见[变量与类型](variables-and-types.md#generic-types-java-generics)。

<!-- en: 1976b78634 -->
## 运算符重载

二元运算符会调用左操作数上约定名称的方法（与 Kotlin 类似）：`a + b` 调用 `a.plus(b)`，同样，`-` → `minus`，`*` → `times`，`/` → `div`，`%` → `rem`。复合赋值（`a += b`）使用同一个方法。只要涉及 `String`，`+` 仍然是字符串拼接；数值操作数仍然使用基本类型的算术运算。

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

一元的 `-a` 调用 `a.negate()`。

<!-- en: 9c2499c1cf -->
### 金额与大数

`BigDecimal` 和 `BigInteger` 自带这些运算符，无需另外导入：

```onion
import { java.math.BigDecimal }

val price = new BigDecimal("19.99")
var total = price * 3 + new BigDecimal("4.50")   // 64.47, exactly
total -= new BigDecimal("0.47")
println(-total / 7)                              // -9.142857142857142857142857142857143
```

- 另一个操作数可以是同一类型、`Int` 或 `Long`。`Double` 是 E0001，因为它不精确。
- `BigDecimal` 上的 `/` 保留 34 位有效数字，按“四舍六入五成双”取舍。要自行选择，请调用 `a.divide(b, 2, RoundingMode::HALF_UP)`。
- `==` 与 `equals` 一样，也比较小数位数：`1.0` 不等于 `1.00`。请使用 `a.compareTo(b) == 0`。

<!-- en: 60d92cf7d1 -->
## 枚举

枚举编译为标准的 JVM 枚举。常量具有 `name()` / `ordinal()`；`values()` 和 `valueOf(String)` 与 Java 中相同。记录风格的参数可以让枚举携带数据：每个参数成为带有访问器的 final 字段，常量则传入构造函数的实参。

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

枚举可以在常量列表之后的访问区段中声明方法：实例方法可以使用常量的数据，静态方法可以使用 `values()`。那里也可以写 `static val`，它在常量之后赋值：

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
### 代数数据类型（`case` 情形）

使用 `case` 关键字时，每个情形都可以携带**自己的**字段。枚举由此成为完整的“积之和”，代数数据类型不再需要手写 `sealed interface` 加 `record`：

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

每个积情形（`case Circle(radius: Double)`）都有带访问器的有类型字段；单例情形（`case Origin`）没有字段，写作 `new Origin()`。这种枚举会转换为一个 `sealed interface`，每个情形各有一个 `record`，因此自然就有穷尽性检查（`E0042`）和 `match` 模式匹配。

一种情况也可以连同枚举的名称一起写：`new Shape.Circle(2.0)`、`case Shape.Circle(r) =>`。两种名称指的是同一个类。

`case` 风格的枚举是 sealed 层次结构，而不是 `java.lang.Enum`，所以没有 `values()`/`valueOf()`/`ordinal()`。需要它们时，请使用上面的普通常量形式。

正因为是 sealed 层次结构，`case` 风格的枚举可以带类型参数，从而能够表达 `Option` 这样的类型：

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

类型参数会传到生成的接口和每个情形记录上，类型模式则会恢复被匹配值的类型实参：从 `Opt[String]` 中匹配 `Some` 时绑定的是 `Some[String]`，所以 `s.value()` 是 `String`，而不是单纯的 `T`。普通常量形式不能带类型参数：它编译为 `java.lang.Enum`，而 JVM 不允许它是泛型的。

<!-- en: 19cedbd737 -->
### 需要自己的子句的情形

`case` 行不能带主体、`derive!` 或 `from` 子句。如果某个情形需要方法、构建时检查的谓词、自己的 JSON 编码或正则解析器，就在枚举旁边把它声明为 `conforms` 该枚举的 `record`，并去掉那个 `case`：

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

该记录会加入枚举的 sealed 集合，所以 `match` 仍然必须列出它。对于泛型枚举，要在两边重复它的类型参数：`record Some[T](value: T) conforms Opt[T]`。

<!-- en: 3bf4439c99 -->
## 嵌套类型

类、记录或枚举的主体中可以声明类型：`class`、`record`、`interface` 或 `enum`。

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

- **名字。**在宿主类型内部使用简单名字（`Result`）。在外部要加限定（`Parser.Result`）。
- **没有外层实例。**嵌套类型就像 Java 的 `static` 嵌套类。它看不到宿主的字段和类型参数。
- **访问权限。**由所在区段决定。写在 `private:` 区段中，或写在第一个区段之前的嵌套类型，只能在包含它的最外层类型内引用（否则是 E0015）。
- **宿主的成员。**宿主的静态成员要加限定（`Parser::run(...)`）。`private` 成员只对自己的类型私有：宿主和嵌套类型互相看不到对方的私有成员。
- **深度。**嵌套类型中还可以声明嵌套类型（`A.B.C`）。
- **case 枚举。**嵌套的 `case` 枚举的各个情形与它并列：有 `Draw.Shape`，就有 `Draw.Circle`。
- **Java。**JVM 中的名字是 `Parser$Result`；Java 代码中写作 `Parser.Result`。

接口或 trait 的主体中也可以声明类型。它们是公有的，写在方法之间：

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

- [继承](inheritance.md) - 扩展类与实现接口
- [与 Java 互操作](java-interop.md) - 使用 Java 类
- [示例](../examples/oop.md) - 面向对象的示例
