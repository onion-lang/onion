<!-- en: 338998e867 -->
# Lớp và đối tượng

Onion là ngôn ngữ hướng đối tượng, hỗ trợ đầy đủ lớp, kế thừa và interface.

<!-- en: fa0ccdd31c -->
## Định nghĩa lớp

<!-- en: 1e0ee94abc -->
### Lớp cơ bản

Định nghĩa lớp bằng từ khóa `class`:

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
### Tạo đối tượng

Tạo đối tượng bằng từ khóa `new`:

```onion
val person: Person = new Person("Alice", 30)
println(person.greet())  // "Hello, I'm Alice"
```

<!-- en: 4d281c26a9 -->
## Hàm khởi tạo chính

Cách ngắn gọn để khai báo lớp: các tham số sau tên lớp tạo thành hàm khởi tạo chính. Tham số `val`/`var` trở thành trường công khai (final/thay đổi được) và được gán tự động; tham số thường chỉ tồn tại trong hàm khởi tạo: đối số của lớp cha và giá trị khởi tạo của trường đọc được chúng, còn phương thức thì không. Giá trị mặc định và đối số có tên hoạt động như ở mọi nơi khác.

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

Đặt `private`, `protected` hoặc `internal` trước `val`/`var` để che trường khỏi bên ngoài:

```onion
class Session(val user: String, private val key: String, private var hits: Int = 0) {
public:
  def touch(): Int { hits++; return hits }
}

val s = new Session("ann", "k1")
println(s.user)      // s.key is an error (E0014)
```

Lớp có hàm khởi tạo chính vẫn có thể khai báo thêm hàm khởi tạo bằng `def this`, và mỗi hàm đó đều **ủy quyền cho hàm chính** bằng `: this(...)`. Xem [Hàm khởi tạo](#constructors) bên dưới.

<!-- en: 6d56162552 -->
## Trường

<!-- en: 17cac7b0ec -->
### Trường của đối tượng

Khai báo trường của đối tượng bằng `val` (bất biến) hoặc `var` (thay đổi được), và truy cập qua `this.field`:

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
### Bổ từ truy cập

Thành viên **mặc định là riêng tư**. Dùng `public:` để đánh dấu thành viên công khai:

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

Thành viên `internal` chỉ nhìn thấy được trong mô-đun của nó, dù được viết ở phần nào:

```onion
module app.core
class Cache {
  internal var hits: Int                  // any class of app.core reads and writes it
public:
  def this { hits = 0 }
  internal def reset(): void { hits = 0 } // not callable from another module: E0013
}
```

- Nó được biên dịch thành thành viên package-private, nên mã Java trong cùng package cũng dùng được.
- `internal class` chỉ gọi tên được trong mô-đun của nó (ở nơi khác là E0015).
- Thành viên hoặc lớp Java không có bổ từ truy cập cũng theo quy tắc đó: dùng được từ mô-đun có tên trùng với package.

<!-- en: 2e56c3dcde -->
### Thành viên tĩnh

Thành viên tĩnh thuộc về lớp, không thuộc về từng đối tượng:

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
## Hàm khởi tạo

Onion dùng mô hình hàm khởi tạo chính/phụ của Scala và Kotlin.

- **Hàm khởi tạo chính** là danh sách tham số sau tên lớp, cùng với các đối số ở mệnh đề `extends`. Đây là nơi gọi hàm khởi tạo của lớp cha và lưu mỗi tham số `val`/`var` vào trường của nó.
- **Hàm khởi tạo phụ** là một `def this(...)` trong thân lớp. Trong lớp có hàm khởi tạo chính, mọi hàm phụ đều ủy quyền cho nó bằng `: this(...)`, trực tiếp hoặc qua một hàm phụ khác. Quy tắc này bảo đảm trường `val` từ hàm chính không bao giờ bị nhìn thấy khi chưa khởi tạo, và lớp cha luôn được tạo đúng như mệnh đề `extends` đã ghi.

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

Mọi `def this` có tham số khác trong lớp có hàm khởi tạo chính đều là lỗi (`E0087`).

<!-- en: 8b3a6bfaf1 -->
### Mã chạy khi khởi tạo

`def this { ... }` không có tham số, đứng cạnh hàm khởi tạo chính, sẽ chạy mỗi lần `new`:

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

- Nó chạy sau khi các tham số được lưu và các giá trị khởi tạo của trường đã được tính.
- Nó đọc được mọi tham số của hàm khởi tạo chính. Gán cho tên của tham số `val`/`var` sẽ đặt giá trị cho trường.
- Mỗi lớp có nhiều nhất một. `throws` đứng trước thân, như ở phương thức.
- `def this : this(0) { }`, vốn có ủy quyền, vẫn là một hàm khởi tạo thông thường.

<!-- en: 71a1f4e000 -->
### Đối số của lớp cha

Đối số cho hàm khởi tạo của lớp cha được viết ở mệnh đề `extends`, và chỉ ở đó. Hàm khởi tạo phụ dùng tới chúng bằng cách ủy quyền cho hàm chính:

```onion
class Animal(val name: String)

class Dog(name: String, val breed: String) extends Animal(name) {
public:
  def this(name: String) : this(name, "mixed") { }
}
```

Lớp không có danh sách tham số nhưng có đối số ở `extends` sẽ có một hàm khởi tạo chính không tham số để truyền chúng đi, giống cách hiểu của Kotlin và Scala:

```onion
class Rex extends Animal("Rex") { }      // new Rex().name == "Rex"
```

<!-- en: a237939e50 -->
### Lớp không có hàm khởi tạo chính

Lớp không khai báo danh sách tham số lẫn đối số ở `extends` thì không có hàm khởi tạo chính. Các hàm khởi tạo `def this` của nó ngầm gọi hàm khởi tạo không đối số của lớp cha, và có thể ủy quyền cho nhau:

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

Lớp như vậy không truyền được đối số cho lớp cha; khi cần, hãy viết hàm khởi tạo chính. (Dạng cũ `def this(x) : (x) { }` từng làm được việc đó và nay không còn; nếu gặp nó, trình biên dịch sẽ chỉ sang mệnh đề `extends`.)

<!-- en: 6c16e968b3 -->
### Giá trị khởi tạo của trường

Giá trị khởi tạo của trường được tính sau khi hàm khởi tạo chính đã lưu các tham số. Chúng đọc được mọi tham số của hàm chính, dù có `val`/`var` hay không:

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

Chúng chỉ được tính một lần, trong hàm chính, bất kể `new` đi qua hàm khởi tạo nào. Tham số thường (không có `val`/`var`) vẫn không phải là trường:

- Phương thức hoặc giá trị khởi tạo `static` đọc nó là lỗi (`E0002`). Hãy khai báo nó là `val` hoặc `var` để dùng ở đó.
- Trong giá trị khởi tạo, nó được ưu tiên hơn trường cùng tên.
- Lambda trong giá trị khởi tạo vẫn giữ giá trị của nó sau khi hàm khởi tạo kết thúc.

Có thể bỏ kiểu của trường khi giá trị nêu rõ kiểu: `new T(...)`, một literal, hoặc `(e as T)`:

```onion
class Cache {
  val lock = new java.util.concurrent.locks.ReentrantLock()
  val seen = new java.util.HashSet[String]()
  var hits = 0
}
```

- Mọi giá trị khác, như lời gọi hoặc literal list, đều cần kiểu: `val history: List[Int] = []`.
- `new T(...)` cho đúng kiểu `T`. Hãy viết kiểu nếu muốn giữ kiểu rộng hơn: `val seen: Set[String] = ...`.

<!-- en: bde9a8f719 -->
### Ngoại lệ được kiểm tra

Hàm khởi tạo khai báo các ngoại lệ được kiểm tra mà nó ném ra giống như phương thức, bằng `throws` trước thân. Onion không kiểm tra chúng; nơi gọi bằng Java phải bắt hoặc khai báo.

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
### Những gì đối số của hàm khởi tạo không được làm

Đối tượng chưa tồn tại trong lúc tính các đối số ủy quyền, nên bên trong `: this(...)` hoặc `extends B(...)` không đọc được `this` lẫn trường (`E0090`); hãy truyền tham số hoặc hằng. Closure ở vị trí đó thì được: nó bắt giữ `this` và chạy sau. Hai hàm khởi tạo ủy quyền vòng tròn cho nhau sẽ bị từ chối (`E0088`) thay vì để tràn ngăn xếp khi `new`. Record và enum có hàm khởi tạo chuẩn của chúng và không khai báo thêm được (`E0089`).

Record có thể kiểm tra các thành phần trong một `def this` không có tham số:

```onion
record Interval(lo: Int, hi: Int) {
public:
  def this {
    if lo > hi { throw new IllegalArgumentException("lo > hi") }
  }
}
```

- Nó chạy ở mọi lần khởi tạo, kể cả `copy`, trước khi các thành phần được lưu.
- Nó thấy các thành phần như biến. Gán cho một thành phần sẽ thay đổi giá trị được lưu.
- Nó không được chứa `return`, và mỗi record có nhiều nhất một (`E0089`).

Hàm khởi tạo chính luôn công khai. Lớp muốn có hàm khởi tạo riêng tư (mẫu phương thức factory) thì không khai báo hàm chính mà dùng `def this` ở phần mặc định (riêng tư).

<!-- en: f10f482f08 -->
## Phương thức

<!-- en: 8464c07e21 -->
### Phương thức của đối tượng

Phương thức thao tác trên dữ liệu của đối tượng:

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
### Nạp chồng phương thức

Nhiều phương thức cùng tên nhưng khác tham số:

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
### Phương thức getter và setter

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
## Tham chiếu `this`

Chỉ tới đối tượng hiện tại bằng `this`:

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

`this` chỉ dùng được trong ngữ cảnh đối tượng; phương thức tĩnh và trường tĩnh không tham chiếu được nó.

Trước đây Onion chấp nhận `self` như cách viết thứ hai của `this`. Nay cách đó đã bị bỏ: `self` là lỗi E0117, và `onion migrate` sẽ viết lại nó (xem [hướng dẫn chuyển đổi](../migration/pre-1.0.md)).

<!-- en: 4610565bc0 -->
## Record

Record là lớp dữ liệu bất biến, ngắn gọn, với `equals`, `hashCode`, `toString` và `copy` được sinh sẵn:

```onion
record Point(x: Int, y: Int)

val p = new Point(1, 2)
p.x()                       // component access (methods)
p.copy(y = 9)               // partial copy with named arguments
p.copy()                    // full clone
p.copy(5, 6)                // positional copy
```

Kết hợp với interface kín, record dùng được trong so khớp mẫu `match`, và nhận được tham số kiểu:

```onion
record Pair[A, B](first: A, second: B)

val p = new Pair[String, Integer]("gen", 9)
val (s, n) = p                 // destructuring declaration
p.copy(second = 42)            // named-argument copy
```

Record cũng có thể có thân `{ ... }` chứa phương thức (phương thức của đối tượng, factory tĩnh, hàm trợ giúp riêng tư và phương thức toán tử), giống như lớp hoặc enum. Các phương thức thấy được hàm truy cập thành phần đã sinh:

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

Thân cũng có thể khai báo trường. `static val` là hằng của kiểu record; trường của đối tượng được tính từ các thành phần khi tạo record:

```onion
record Circle(radius: Double) {
  val squared: Double = radius * radius      // private: before the first section
public:
  static val UNIT: Circle = new Circle(1.0)
  def area(): Double = squared * 3.14
}

println(Circle::UNIT.area())   // 3.14
```

Chỉ các thành phần tham gia vào `==`, `toString`, `copy` và các mẫu.

Thân không được định nghĩa lại hàm truy cập của một thành phần: `def num(): Int` trong `Fraction` là E0010. Hãy đổi tên phương thức; bản nạp chồng có tham số như `num(scale: Int)` thì được.

<!-- en: 244abc2729 -->
## Lớp generic

Lớp có thể nhận tham số kiểu trong `[]`. Tham số đó dùng được trong toàn bộ thân như một kiểu bình thường:

```onion
class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}
```

Hàm khởi tạo tự suy ra đối số kiểu, nên `new Box(...)` không cần `[T]` (dạng "kim cương"). Chúng được suy ra từ kiểu mong đợi nếu có, nếu không thì từ các đối số của hàm khởi tạo, giống như lời gọi phương thức generic. Đối số kiểu tường minh vẫn dùng được, và mọi dạng đều tương đương:

```onion
val b: Box[String] = new Box("x")           // T inferred from the expected type
val n: Box[Integer] = new Box(9)            // T inferred as Integer
val b2: Box[String] = new Box[String]("y")  // explicit — same result
val b3 = new Box("z")                       // T inferred from the argument
```

Các đối số khác kiểu sẽ thống nhất ở kiểu chung, ở hàm cũng như ở hàm khởi tạo:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

def pick[T](a: T, b: T): T = a

val shape: Shape = pick(new Circle(1), new Square(2))   // T is Shape
val n: Double = pick(1, 2.5)                            // T is Double
// pick("a", 1)                                         // ERROR E0000: nothing in common
```

- Literal list hoặc map nhường theo các đối số khác: một `Shape` cạnh `[new Square(2)]` biến nó thành `List[Shape]`.
- List trong một biến giữ nguyên kiểu, nên đối số còn lại phải khớp với nó.

Lambda cũng được tính đến khi nó khai báo kiểu tham số:

```onion
class Loader[K, V](val load: K -> V) {}
val lengths = new Loader((k: String) -> k.length())     // Loader[String, Int]
```

Suy luận từ đối số đòi hỏi mọi tham số kiểu đều được một đối số xác định. Khi không có gì xác định chúng, generic trần vẫn bị từ chối; hãy đưa ra kiểu mong đợi hoặc đối số kiểu tường minh:

```onion
class Empty[T] { public: def this {} }

// val bad = new Empty()    // ERROR E0066: raw generic type Empty — nothing to
                            // infer T from; write `new Empty[String]()` or
                            // annotate the target
```

Đối số kiểu là bất biến (`Box[Dog]` không phải là `Box[Animal]`); xem [Biến và kiểu](variables-and-types.md#generic-types-java-generics).

<!-- en: 1976b78634 -->
## Nạp chồng toán tử

Toán tử hai ngôi gọi các phương thức quy ước trên toán hạng trái (kiểu Kotlin): `a + b` gọi `a.plus(b)`, và tương tự `-` → `minus`, `*` → `times`, `/` → `div`, `%` → `rem`. Phép gán kết hợp (`a += b`) dùng cùng phương thức đó. `+` vẫn là nối chuỗi khi có `String`, và toán hạng số vẫn dùng số học nguyên thủy.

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

`-a` một ngôi gọi `a.negate()`.

<!-- en: 9c2499c1cf -->
### Tiền và số lớn

`BigDecimal` và `BigInteger` có sẵn các toán tử này mà không cần import riêng:

```onion
import { java.math.BigDecimal }

val price = new BigDecimal("19.99")
var total = price * 3 + new BigDecimal("4.50")   // 64.47, exactly
total -= new BigDecimal("0.47")
println(-total / 7)                              // -9.142857142857142857142857142857143
```

- Toán hạng kia cùng kiểu, hoặc là `Int` hay `Long`. `Double` là E0001: nó không chính xác tuyệt đối.
- `/` trên `BigDecimal` giữ 34 chữ số có nghĩa, làm tròn nửa về số chẵn. Muốn tự chọn, hãy gọi `a.divide(b, 2, RoundingMode::HALF_UP)`.
- `==` so sánh cả số chữ số thập phân, như `equals`: `1.0` không bằng `1.00`. Hãy dùng `a.compareTo(b) == 0`.

<!-- en: 60d92cf7d1 -->
## Enum

Enum được biên dịch thành enum JVM tiêu chuẩn. Hằng có `name()` / `ordinal()`; `values()` và `valueOf(String)` hoạt động như trong Java. Tham số kiểu record tạo ra enum mang dữ liệu: mỗi tham số trở thành trường final có hàm truy cập, và các hằng truyền đối số cho hàm khởi tạo.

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

Enum có thể khai báo phương thức trong các phần truy cập sau danh sách hằng: phương thức của đối tượng thấy dữ liệu của hằng, phương thức tĩnh thấy `values()`. `static val` cũng dùng được ở đó và được đặt sau các hằng:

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
### Kiểu dữ liệu đại số (trường hợp `case`)

Khi các trường hợp dùng từ khóa `case`, mỗi trường hợp có thể mang các trường **riêng** của nó: enum trở thành tổng của các tích đầy đủ, nên kiểu dữ liệu đại số không còn cần viết tay `sealed interface` cùng các `record`:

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

Mỗi trường hợp có trường (`case Circle(radius: Double)`) có các trường có kiểu cùng hàm truy cập; trường hợp đơn (`case Origin`) không có trường và được dùng là `new Origin()`. Enum được chuyển thành một `sealed interface` với mỗi trường hợp một `record`, nên việc kiểm tra đủ trường hợp (`E0042`) và so khớp mẫu `match` có sẵn.

Trường hợp cũng có thể viết kèm tên enum: `new Shape.Circle(2.0)`, `case Shape.Circle(r) =>`. Cả hai tên chỉ cùng một lớp.

Enum kiểu `case` là một phân cấp kín chứ không phải `java.lang.Enum`, nên không có `values()`/`valueOf()`/`ordinal()`; khi cần chúng, hãy dùng dạng hằng đơn giản ở trên.

Vì là phân cấp kín, enum kiểu `case` nhận được tham số kiểu, nhờ đó biểu diễn được các kiểu dạng `Option`:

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

Các tham số được đưa vào interface sinh ra và record của từng trường hợp, và mẫu kiểu khôi phục đối số kiểu của giá trị được so khớp: so khớp `Some` từ một `Opt[String]` sẽ gắn `Some[String]`, nên `s.value()` là `String` chứ không phải `T` trần. Dạng hằng đơn giản không nhận được tham số kiểu: nó biên dịch thành `java.lang.Enum`, thứ mà JVM không cho phép là generic.

<!-- en: 19cedbd737 -->
### Trường hợp cần mệnh đề riêng

Dòng `case` không nhận thân, `derive!` hay mệnh đề `from`. Khi một trường hợp cần phương thức, vị từ được kiểm tra khi build, cách mã hóa JSON riêng hoặc bộ phân tích bằng biểu thức chính quy, hãy khai báo nó thành `record` bên cạnh enum và `conforms` enum đó, rồi bỏ `case`:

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

Record đó gia nhập tập kín của enum, nên `match` vẫn phải liệt kê nó. Với enum generic, hãy lặp lại tham số kiểu ở cả hai bên: `record Some[T](value: T) conforms Opt[T]`.

<!-- en: 3bf4439c99 -->
## Kiểu lồng nhau

Thân của lớp, record hoặc enum có thể khai báo kiểu: `class`, `record`, `interface` hoặc `enum`.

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

- **Tên.** Bên trong kiểu chứa, dùng tên đơn giản (`Result`). Bên ngoài, viết kèm kiểu chứa (`Parser.Result`).
- **Không có đối tượng bao ngoài.** Kiểu lồng nhau giống lớp lồng nhau `static` của Java. Nó không thấy trường hay tham số kiểu của kiểu chứa.
- **Truy cập.** Do phần chứa nó quyết định. Kiểu lồng nhau trong phần `private:`, hoặc trước phần đầu tiên, chỉ gọi tên được bên trong kiểu ngoài cùng bao nó (nếu không là E0015).
- **Thành viên của kiểu chứa.** Viết kèm tên kiểu chứa cho các thành viên tĩnh của nó (`Parser::run(...)`). Thành viên `private` vẫn riêng của kiểu nó: kiểu chứa và kiểu lồng nhau không thấy thành viên riêng tư của nhau.
- **Độ sâu.** Kiểu lồng nhau có thể khai báo kiểu lồng nhau tiếp (`A.B.C`).
- **Enum với case.** Các trường hợp của enum `case` lồng nhau nằm cạnh nó: `Draw.Shape` có `Draw.Circle`.
- **Java.** Tên JVM là `Parser$Result`; mã Java viết `Parser.Result`.

Thân interface hoặc trait cũng có thể khai báo kiểu. Chúng công khai và nằm giữa các phương thức:

```onion
sealed interface Res[T, E] {
  record Ok[T, E](value: T) conforms Res[T, E]
  record Err[T, E](error: E) conforms Res[T, E]
  def isOk(): Boolean = this is Ok
}

val r: Res[Int, String] = new Res.Ok[Int, String](3)
```

<!-- en: de84845990 -->
## Bước tiếp theo

- [Kế thừa](inheritance.md) - Mở rộng lớp và hiện thực interface
- [Tương tác với Java](java-interop.md) - Làm việc với lớp Java
- [Ví dụ](../examples/oop.md) - Ví dụ hướng đối tượng
