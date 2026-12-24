<!-- en: 338998e867 -->
# Kelas dan Objek

Onion adalah bahasa berorientasi objek dengan dukungan penuh untuk kelas, pewarisan, dan antarmuka.

<!-- en: fa0ccdd31c -->
## Definisi Kelas

<!-- en: 1e0ee94abc -->
### Kelas Dasar

Definisikan kelas dengan kata kunci `class`:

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
### Membuat Objek

Buat objek dengan kata kunci `new`:

```onion
val person: Person = new Person("Alice", 30)
println(person.greet())  // "Hello, I'm Alice"
```

<!-- en: 4d281c26a9 -->
## Konstruktor Utama

Cara ringkas mendeklarasikan kelas: parameter setelah nama kelas membentuk konstruktor utama. Parameter `val`/`var` menjadi field publik (final/dapat diubah) yang diisi otomatis; parameter biasa hanya ada di dalam konstruktor: argumen superkelas dan nilai awal field dapat membacanya, metode tidak. Nilai bawaan dan argumen bernama bekerja seperti di tempat lain.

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

Tulis `private`, `protected`, atau `internal` sebelum `val`/`var` agar field tidak terlihat dari luar:

```onion
class Session(val user: String, private val key: String, private var hits: Int = 0) {
public:
  def touch(): Int { hits++; return hits }
}

val s = new Session("ann", "k1")
println(s.user)      // s.key is an error (E0014)
```

Kelas dengan konstruktor utama tetap dapat mendeklarasikan konstruktor lain dengan `def this`, dan masing-masing **mendelegasikan ke konstruktor utama** dengan `: this(...)`. Lihat [Konstruktor](#constructors) di bawah.

<!-- en: 6d56162552 -->
## Field

<!-- en: 17cac7b0ec -->
### Field Instans

Deklarasikan field instans dengan `val` (tidak dapat diubah) atau `var` (dapat diubah), dan akses melalui `this.field`:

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
### Pengubah Akses

Anggota **secara bawaan bersifat privat**. Gunakan `public:` untuk menandai anggota publik:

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

Anggota `internal` hanya terlihat di modulnya, di bagian mana pun ia ditulis:

```onion
module app.core
class Cache {
  internal var hits: Int                  // any class of app.core reads and writes it
public:
  def this { hits = 0 }
  internal def reset(): void { hits = 0 } // not callable from another module: E0013
}
```

- Anggota ini dikompilasi menjadi anggota package-private, jadi kode Java dalam paket yang sama juga dapat memakainya.
- `internal class` hanya dapat disebut di modulnya (E0015 di tempat lain).
- Anggota atau kelas Java tanpa pengubah akses mengikuti aturan yang sama: dapat dipakai dari modul yang bernama sama dengan paketnya.

<!-- en: 2e56c3dcde -->
### Anggota Statis

Anggota statis dimiliki oleh kelas, bukan oleh instans:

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
## Konstruktor

Onion memakai model konstruktor utama/sekunder dari Scala dan Kotlin.

- **Konstruktor utama** adalah daftar parameter setelah nama kelas, bersama argumen pada klausa `extends`. Di situlah konstruktor superkelas dipanggil dan setiap parameter `val`/`var` disimpan ke field-nya.
- **Konstruktor sekunder** adalah `def this(...)` di dalam isi kelas. Pada kelas yang memiliki konstruktor utama, setiap konstruktor sekunder mendelegasikan kepadanya dengan `: this(...)`, secara langsung atau melalui konstruktor sekunder lain. Aturan inilah yang menjamin field `val` dari konstruktor utama tidak pernah terlihat sebelum diisi, dan superkelas selalu dibuat sesuai klausa `extends`.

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

`def this` lain yang berparameter pada kelas dengan konstruktor utama adalah kesalahan (`E0087`).

<!-- en: 8b3a6bfaf1 -->
### Kode yang Berjalan saat Pembuatan

`def this { ... }` tanpa parameter, di samping konstruktor utama, berjalan pada setiap `new`:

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

- Ia berjalan setelah parameter disimpan dan nilai awal field dihitung.
- Ia membaca setiap parameter konstruktor utama. Memberi nilai pada nama parameter `val`/`var` akan mengisi field-nya.
- Sebuah kelas memiliki paling banyak satu. `throws` ditulis sebelum isinya, seperti pada metode.
- `def this : this(0) { }`, yang mendelegasikan, tetap merupakan konstruktor biasa.

<!-- en: 71a1f4e000 -->
### Argumen Superkelas

Argumen untuk konstruktor superkelas ditulis pada klausa `extends`, dan hanya di sana. Konstruktor sekunder mencapainya dengan mendelegasikan ke konstruktor utama:

```onion
class Animal(val name: String)

class Dog(name: String, val breed: String) extends Animal(name) {
public:
  def this(name: String) : this(name, "mixed") { }
}
```

Kelas tanpa daftar parameter tetapi dengan argumen pada `extends` memiliki konstruktor utama tanpa argumen yang meneruskannya, sama seperti di Kotlin dan Scala:

```onion
class Rex extends Animal("Rex") { }      // new Rex().name == "Rex"
```

<!-- en: a237939e50 -->
### Kelas Tanpa Konstruktor Utama

Kelas yang tidak mendeklarasikan daftar parameter maupun argumen `extends` tidak memiliki konstruktor utama. Konstruktor `def this`-nya memanggil konstruktor tanpa argumen milik superkelas secara implisit, dan boleh saling mendelegasikan:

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

Kelas seperti itu tidak dapat meneruskan argumen ke superkelasnya; tulis konstruktor utama jika diperlukan. (Bentuk lama, `def this(x) : (x) { }`, dahulu bisa melakukannya dan kini tidak ada lagi; kompilator menunjuk ke klausa `extends` jika menemukannya.)

<!-- en: 6c16e968b3 -->
### Nilai Awal Field

Nilai awal field dihitung setelah konstruktor utama menyimpan parameternya. Nilai awal dapat membaca setiap parameter utama, dengan atau tanpa `val`/`var`:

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

Nilai awal dihitung satu kali, di konstruktor utama, lewat konstruktor mana pun `new` berjalan. Parameter biasa (tanpa `val`/`var`) tetap bukan field:

- Metode atau nilai awal `static` yang membacanya adalah kesalahan (`E0002`). Deklarasikan sebagai `val` atau `var` untuk memakainya di sana.
- Di dalam nilai awal, parameter didahulukan daripada field dengan nama yang sama.
- Lambda di dalam nilai awal tetap menyimpan nilainya setelah konstruktor selesai.

Tipe field boleh dihilangkan jika nilainya menyebutkan tipe itu: `new T(...)`, sebuah literal, atau `(e as T)`:

```onion
class Cache {
  val lock = new java.util.concurrent.locks.ReentrantLock()
  val seen = new java.util.HashSet[String]()
  var hits = 0
}
```

- Nilai lain, seperti panggilan atau literal list, memerlukan tipe: `val history: List[Int] = []`.
- `new T(...)` memberikan tepat `T`. Tulis tipenya untuk mempertahankan tipe yang lebih luas: `val seen: Set[String] = ...`.

<!-- en: bde9a8f719 -->
### Checked Exception

Konstruktor mendeklarasikan checked exception yang dilemparnya seperti metode, dengan `throws` sebelum isinya. Onion tidak memeriksanya; pemanggil dari Java harus menangkap atau mendeklarasikannya.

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
### Yang Tidak Boleh Dilakukan Argumen Konstruktor

Objek belum ada ketika argumen delegasinya dievaluasi, jadi `this` maupun field tidak dapat dibaca di dalam `: this(...)` atau `extends B(...)` (`E0090`); berikan parameter atau konstanta. Closure di posisi itu tidak masalah: ia menangkap `this` dan berjalan kemudian. Dua konstruktor yang saling mendelegasikan secara melingkar ditolak (`E0088`), alih-alih dibiarkan menghabiskan tumpukan saat `new`. Record dan enum memiliki konstruktor kanonisnya sendiri dan tidak dapat mendeklarasikan yang lain (`E0089`).

Record dapat memeriksa komponennya dalam `def this` tanpa parameter:

```onion
record Interval(lo: Int, hi: Int) {
public:
  def this {
    if lo > hi { throw new IllegalArgumentException("lo > hi") }
  }
}
```

- Ia berjalan pada setiap pembuatan, termasuk `copy`, sebelum komponennya disimpan.
- Ia melihat komponen sebagai variabel. Memberi nilai pada salah satunya mengubah apa yang disimpan.
- Ia tidak boleh berisi `return`, dan sebuah record memiliki paling banyak satu (`E0089`).

Konstruktor utama selalu publik. Kelas yang menginginkan konstruktor privat (pola metode pabrik) tidak mendeklarasikan konstruktor utama dan memakai `def this` di bagian bawaan (privat).

<!-- en: f10f482f08 -->
## Metode

<!-- en: 8464c07e21 -->
### Metode Instans

Metode yang bekerja pada data instans:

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
### Overloading Metode

Beberapa metode dengan nama yang sama tetapi parameter berbeda:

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
### Metode Getter dan Setter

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
## Referensi `this`

Rujuk instans saat ini dengan `this`:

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

`this` hanya tersedia dalam konteks instans; metode statis dan field statis tidak dapat merujuknya.

Dahulu Onion menerima `self` sebagai penulisan kedua untuk `this`. Kini itu dihapus: `self` adalah kesalahan E0117, dan `onion migrate` menulisnya ulang (lihat [panduan migrasi](../migration/pre-1.0.md)).

<!-- en: 4610565bc0 -->
## Record

Record adalah kelas data ringkas yang tidak dapat diubah, dengan `equals`, `hashCode`, `toString`, dan `copy` yang dibuat otomatis:

```onion
record Point(x: Int, y: Int)

val p = new Point(1, 2)
p.x()                       // component access (methods)
p.copy(y = 9)               // partial copy with named arguments
p.copy()                    // full clone
p.copy(5, 6)                // positional copy
```

Record bekerja dengan pencocokan pola `match` jika dipadukan dengan antarmuka sealed, dan dapat memiliki parameter tipe:

```onion
record Pair[A, B](first: A, second: B)

val p = new Pair[String, Integer]("gen", 9)
val (s, n) = p                 // destructuring declaration
p.copy(second = 42)            // named-argument copy
```

Record juga dapat memiliki isi `{ ... }` berupa metode (metode instans, pabrik statis, pembantu privat, dan metode operator), seperti kelas atau enum. Metode-metode itu melihat pengakses komponen yang dibuat otomatis:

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

Isinya juga boleh mendeklarasikan field. `static val` adalah konstanta dari tipe record; field instans dihitung dari komponennya saat record dibuat:

```onion
record Circle(radius: Double) {
  val squared: Double = radius * radius      // private: before the first section
public:
  static val UNIT: Circle = new Circle(1.0)
  def area(): Double = squared * 3.14
}

println(Circle::UNIT.area())   // 3.14
```

Hanya komponen yang ikut serta dalam `==`, `toString`, `copy`, dan pola.

Isi record tidak dapat mendefinisikan ulang pengakses komponen: `def num(): Int` di `Fraction` adalah E0010. Ganti nama metodenya; overload dengan parameter, seperti `num(scale: Int)`, tidak masalah.

<!-- en: 244abc2729 -->
## Kelas Generik

Kelas dapat memiliki parameter tipe dalam `[]`. Parameter itu tersedia di seluruh isinya sebagai tipe biasa:

```onion
class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}
```

Konstruktor menyimpulkan argumen tipenya, jadi `new Box(...)` tidak memerlukan `[T]` (bentuk "diamond"). Argumen tipe disimpulkan dari tipe yang diharapkan jika ada, dan jika tidak, dari argumen konstruktor, sama seperti panggilan metode generik. Argumen tipe eksplisit tetap bisa dipakai, dan semua bentuknya setara:

```onion
val b: Box[String] = new Box("x")           // T inferred from the expected type
val n: Box[Integer] = new Box(9)            // T inferred as Integer
val b2: Box[String] = new Box[String]("y")  // explicit — same result
val b3 = new Box("z")                       // T inferred from the argument
```

Argumen yang berbeda bertemu pada tipe yang sama-sama mereka miliki, dalam fungsi maupun konstruktor:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

def pick[T](a: T, b: T): T = a

val shape: Shape = pick(new Circle(1), new Square(2))   // T is Shape
val n: Double = pick(1, 2.5)                            // T is Double
// pick("a", 1)                                         // ERROR E0000: nothing in common
```

- Literal list atau map menyesuaikan diri dengan argumen lain: `Shape` di samping `[new Square(2)]` menjadikannya `List[Shape]`.
- List dalam sebuah variabel mempertahankan tipenya, jadi argumen lainnya yang harus cocok.

Lambda juga diperhitungkan, jika mendeklarasikan tipe parameternya:

```onion
class Loader[K, V](val load: K -> V) {}
val lengths = new Loader((k: String) -> k.length())     // Loader[String, Int]
```

Inferensi dari argumen mengharuskan setiap parameter tipe ditentukan oleh sebuah argumen. Jika tidak ada yang menentukannya, generik polos tetap ditolak; berikan tipe yang diharapkan atau argumen tipe eksplisit:

```onion
class Empty[T] { public: def this {} }

// val bad = new Empty()    // ERROR E0066: raw generic type Empty — nothing to
                            // infer T from; write `new Empty[String]()` or
                            // annotate the target
```

Argumen tipe bersifat invarian (`Box[Dog]` bukan `Box[Animal]`); lihat [Variabel dan Tipe](variables-and-types.md#generic-types-java-generics).

<!-- en: 1976b78634 -->
## Overloading Operator

Operator biner memanggil metode konvensi pada operan kiri (gaya Kotlin): `a + b` memanggil `a.plus(b)`, begitu pula `-` → `minus`, `*` → `times`, `/` → `div`, `%` → `rem`. Penugasan majemuk (`a += b`) memakai metode yang sama. `+` tetap berarti penggabungan string jika ada `String`, dan operan numerik tetap memakai aritmetika primitif.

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

`-a` uner memanggil `a.negate()`.

<!-- en: 9c2499c1cf -->
### Uang dan bilangan besar

`BigDecimal` dan `BigInteger` memiliki operator-operator ini tanpa impor tersendiri:

```onion
import { java.math.BigDecimal }

val price = new BigDecimal("19.99")
var total = price * 3 + new BigDecimal("4.50")   // 64.47, exactly
total -= new BigDecimal("0.47")
println(-total / 7)                              // -9.142857142857142857142857142857143
```

- Operan lainnya bertipe sama, `Int`, atau `Long`. `Double` adalah E0001: nilainya tidak eksak.
- `/` pada `BigDecimal` mempertahankan 34 digit penting dan membulatkan setengah ke digit genap. Untuk memilih sendiri, panggil `a.divide(b, 2, RoundingMode::HALF_UP)`.
- `==` juga membandingkan jumlah desimalnya, seperti `equals`: `1.0` tidak sama dengan `1.00`. Gunakan `a.compareTo(b) == 0`.

<!-- en: 60d92cf7d1 -->
## Enum

Enum dikompilasi menjadi enum JVM standar. Konstantanya memiliki `name()` / `ordinal()`; `values()` dan `valueOf(String)` bekerja seperti di Java. Parameter bergaya record menghasilkan enum yang membawa data: setiap parameter menjadi field final dengan pengakses, dan konstanta memberikan argumen konstruktor.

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

Enum dapat mendeklarasikan metode di bagian akses setelah daftar konstanta: metode instans melihat data konstanta, metode statis melihat `values()`. `static val` juga bisa dipakai di sana, dan diisi setelah konstanta:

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
### Tipe data aljabar (kasus `case`)

Jika kasus-kasusnya memakai kata kunci `case`, setiap kasus dapat membawa field-nya **sendiri**: enum menjadi sum-of-products penuh, sehingga tipe data aljabar tidak lagi memerlukan `sealed interface` dan `record` yang ditulis tangan:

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

Setiap kasus dengan field (`case Circle(radius: Double)`) memiliki field bertipe dengan pengakses; kasus tunggal (`case Origin`) tidak memiliki field dan dipakai sebagai `new Origin()`. Enum diterjemahkan menjadi `sealed interface` dengan satu `record` per kasus, jadi pemeriksaan kelengkapan (`E0042`) dan pencocokan pola `match` tersedia dengan sendirinya.

Kasus juga boleh ditulis dengan nama enumnya: `new Shape.Circle(2.0)`, `case Shape.Circle(r) =>`. Kedua nama itu berarti kelas yang sama.

Enum bergaya `case` adalah hierarki sealed, bukan `java.lang.Enum`, jadi tidak memiliki `values()`/`valueOf()`/`ordinal()`; gunakan bentuk konstanta biasa di atas jika Anda menginginkannya.

Karena merupakan hierarki sealed, enum bergaya `case` dapat memiliki parameter tipe, sehingga tipe seperti `Option` dapat dinyatakan:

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

Parameternya diteruskan ke antarmuka yang dihasilkan dan record setiap kasus, dan pola tipe memulihkan argumen tipe dari nilai yang dicocokkan: mencocokkan `Some` dari `Opt[String]` mengikat `Some[String]`, jadi `s.value()` adalah `String`, bukan `T` polos. Bentuk konstanta biasa tidak dapat memiliki parameter tipe: ia dikompilasi menjadi `java.lang.Enum`, yang oleh JVM tidak boleh generik.

<!-- en: 19cedbd737 -->
### Kasus yang memerlukan klausanya sendiri

Baris `case` tidak menerima isi, `derive!`, atau klausa `from`. Jika sebuah kasus memerlukan metode, predikat yang diperiksa saat build, pengodean JSON sendiri, atau pengurai regex, deklarasikan sebagai `record` di samping enum yang `conforms` kepadanya, dan hilangkan `case`-nya:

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

Record itu bergabung dengan himpunan sealed milik enum, jadi `match` tetap harus mencantumkannya. Untuk enum generik, ulangi parameter tipenya di kedua sisi: `record Some[T](value: T) conforms Opt[T]`.

<!-- en: 3bf4439c99 -->
## Tipe Bersarang

Isi kelas, record, atau enum boleh mendeklarasikan tipe: `class`, `record`, `interface`, atau `enum`.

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

- **Nama.** Di dalam tipe induknya, gunakan nama sederhana (`Result`). Di luar, sertakan induknya (`Parser.Result`).
- **Tanpa instans luar.** Tipe bersarang seperti kelas bersarang `static` di Java. Ia tidak melihat field maupun parameter tipe induknya.
- **Akses.** Ditentukan oleh bagiannya. Tipe bersarang di bagian `private:`, atau sebelum bagian pertama, hanya dapat disebut di dalam tipe terluar yang melingkupinya (jika tidak, E0015).
- **Anggota induk.** Sertakan nama induk untuk anggota statisnya (`Parser::run(...)`). Anggota `private` tetap privat bagi tipenya sendiri: induk dan tipe bersarang tidak saling melihat anggota privatnya.
- **Kedalaman.** Tipe bersarang boleh mendeklarasikan tipe bersarang lagi (`A.B.C`).
- **Enum case.** Kasus dari enum `case` yang bersarang berada di sampingnya: `Draw.Shape` memiliki `Draw.Circle`.
- **Java.** Nama JVM-nya adalah `Parser$Result`; kode Java menulis `Parser.Result`.

Isi antarmuka, atau isi trait, juga boleh mendeklarasikan tipe. Tipe itu publik dan berada di antara metode-metodenya:

```onion
sealed interface Res[T, E] {
  record Ok[T, E](value: T) conforms Res[T, E]
  record Err[T, E](error: E) conforms Res[T, E]
  def isOk(): Boolean = this is Ok
}

val r: Res[Int, String] = new Res.Ok[Int, String](3)
```

<!-- en: de84845990 -->
## Langkah Berikutnya

- [Pewarisan](inheritance.md) - Memperluas kelas dan mengimplementasikan antarmuka
- [Interoperabilitas Java](java-interop.md) - Bekerja dengan kelas Java
- [Contoh](../examples/oop.md) - Contoh berorientasi objek
