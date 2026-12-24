<!-- en: 338998e867 -->
# Sınıflar ve Nesneler

Onion; sınıfları, kalıtımı ve arayüzleri tam olarak destekleyen nesne yönelimli bir dildir.

<!-- en: fa0ccdd31c -->
## Sınıf Tanımı

<!-- en: 1e0ee94abc -->
### Temel Sınıf

Bir sınıfı `class` anahtar sözcüğüyle tanımlayın:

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
### Nesne Oluşturma

Nesneleri `new` anahtar sözcüğüyle oluşturun:

```onion
val person: Person = new Person("Alice", 30)
println(person.greet())  // "Hello, I'm Alice"
```

<!-- en: 4d281c26a9 -->
## Birincil Kurucular

Sınıf bildirmenin kısa yolu: sınıf adından sonraki parametreler birincil kurucuyu oluşturur. `val`/`var` parametreleri, kendiliğinden atanan herkese açık alanlar (final/değişebilir) olur; yalın parametreler yalnızca kurucuda vardır: üst sınıf argümanları ve alanların başlangıç değerleri onları okuyabilir, metotlar okuyamaz. Varsayılan değerler ve adlı argümanlar her yerdeki gibi çalışır.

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

Alanı dışarıdan gizli tutmak için `val`/`var`'dan önce `private`, `protected` veya `internal` yazın:

```onion
class Session(val user: String, private val key: String, private var hits: Int = 0) {
public:
  def touch(): Int { hits++; return hits }
}

val s = new Session("ann", "k1")
println(s.user)      // s.key is an error (E0014)
```

Birincil kurucusu olan bir sınıf `def this` ile başka kurucular da bildirebilir ve bunların her biri `: this(...)` ile **birincil olana devreder**. Aşağıdaki [Kurucular](#constructors) bölümüne bakın.

<!-- en: 6d56162552 -->
## Alanlar

<!-- en: 17cac7b0ec -->
### Örnek Alanları

Örnek alanlarını `val` (değişmez) veya `var` (değişebilir) ile bildirin ve `this.field` ile erişin:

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
### Erişim Belirleyicileri

Üyeler **varsayılan olarak özeldir**. Herkese açık üyeler için `public:` kullanın:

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

`internal` bir üye, hangi bölümde yazılırsa yazılsın yalnızca kendi modülünde görünür:

```onion
module app.core
class Cache {
  internal var hits: Int                  // any class of app.core reads and writes it
public:
  def this { hits = 0 }
  internal def reset(): void { hits = 0 } // not callable from another module: E0013
}
```

- Package-private bir üyeye derlenir, bu yüzden aynı paketteki Java kodu da onu kullanabilir.
- `internal class` yalnızca kendi modülünde adlandırılabilir (başka yerde E0015).
- Erişim belirleyicisi olmayan bir Java üyesi veya sınıfı da aynı kurala uyar: paketin adını taşıyan modülden kullanılabilir.

<!-- en: 2e56c3dcde -->
### Statik Üyeler

Statik üyeler örneklere değil, sınıfa aittir:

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
## Kurucular

Onion, Scala ve Kotlin'in birincil/ikincil kurucu modelini kullanır.

- **Birincil kurucu**, sınıf adından sonraki parametre listesi ile `extends` bölümündeki argümanlardır. Üst sınıfın kurucusu burada çağrılır ve her `val`/`var` parametresi alanına burada yazılır.
- **İkincil kurucu**, sınıf gövdesindeki bir `def this(...)`'dir. Birincil kurucusu olan bir sınıfta her ikincil kurucu, doğrudan veya başka bir ikincil üzerinden `: this(...)` ile ona devreder. Birincil kurucudan gelen bir `val` alanının hiçbir zaman ilk değeri verilmemiş görünmemesini ve üst sınıfın her zaman `extends` bölümünde yazıldığı gibi kurulmasını bu kural güvence altına alır.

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

Birincil kurucusu olan bir sınıfta parametreli başka her `def this` hatadır (`E0087`).

<!-- en: 8b3a6bfaf1 -->
### Kurulum Sırasında Çalışan Kod

Birincil kurucunun yanında, parametresiz `def this { ... }` her `new` işleminde çalışır:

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

- Parametreler saklandıktan ve alanların başlangıç değerleri hesaplandıktan sonra çalışır.
- Birincil kurucunun her parametresini okur. Bir `val`/`var` parametresinin adına atama yapmak alanı değiştirir.
- Bir sınıfta en çok bir tane olur. `throws`, metotta olduğu gibi gövdeden önce gelir.
- Devreden `def this : this(0) { }` ise sıradan bir kurucu olarak kalır.

<!-- en: 71a1f4e000 -->
### Üst Sınıf Argümanları

Üst sınıf kurucusunun argümanları `extends` bölümüne, yalnızca oraya yazılır. İkincil bir kurucu onlara birincil olana devrederek ulaşır:

```onion
class Animal(val name: String)

class Dog(name: String, val breed: String) extends Animal(name) {
public:
  def this(name: String) : this(name, "mixed") { }
}
```

Parametre listesi olmayan ama `extends`'te argümanları olan bir sınıfın, bunları ileten argümansız bir birincil kurucusu vardır; Kotlin ve Scala da böyle yorumlar:

```onion
class Rex extends Animal("Rex") { }      // new Rex().name == "Rex"
```

<!-- en: a237939e50 -->
### Birincil Kurucusu Olmayan Sınıflar

Ne parametre listesi ne de `extends` argümanı bildiren bir sınıfın birincil kurucusu yoktur. `def this` kurucuları üst sınıfın argümansız kurucusunu örtük olarak çağırır ve birbirlerine devredebilir:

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

Böyle bir sınıf üst sınıfına argüman geçiremez; gerektiğinde birincil kurucu yazın. (Bunu yapan eski biçim `def this(x) : (x) { }` artık yoktur; derleyici onu görürse `extends` bölümünü gösterir.)

<!-- en: 6c16e968b3 -->
### Alanların Başlangıç Değerleri

Alanların başlangıç değerleri, birincil kurucu parametrelerini sakladıktan sonra hesaplanır. `val`/`var` olsun olmasın her birincil parametreyi okuyabilirler:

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

`new` hangi kurucudan geçerse geçsin, birincil kurucuda bir kez hesaplanırlar. Yalın (`val`/`var` olmayan) bir parametre yine de alan değildir:

- Onu okuyan bir metot veya `static` başlangıç değeri hatadır (`E0002`). Orada kullanmak için `val` veya `var` olarak bildirin.
- Başlangıç değerinde, aynı adlı bir alana göre önceliklidir.
- Başlangıç değerindeki bir lambda, kurucu döndükten sonra da değerini korur.

Değeri tipi kendisi belirtiyorsa alanın tipi yazılmayabilir: `new T(...)`, bir sabit veya `(e as T)`:

```onion
class Cache {
  val lock = new java.util.concurrent.locks.ReentrantLock()
  val seen = new java.util.HashSet[String]()
  var hits = 0
}
```

- Çağrı veya liste sabiti gibi başka her değer tip ister: `val history: List[Int] = []`.
- `new T(...)` tam olarak `T` verir. Daha geniş bir tipi korumak için tipi yazın: `val seen: Set[String] = ...`.

<!-- en: bde9a8f719 -->
### Denetlenen İstisnalar

Bir kurucu, fırlattığı denetlenen istisnaları metot gibi, gövdeden önce `throws` ile bildirir. Onion bunları denetlemez; Java'dan çağıranlar yakalamalı veya bildirmelidir.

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
### Kurucu Argümanlarının Yapamayacakları

Devir argümanları hesaplanırken nesne henüz yoktur; bu yüzden `: this(...)` veya `extends B(...)` içinde ne `this` ne de bir alan okunabilir (`E0090`); yerine bir parametre veya sabit geçirin. O konumdaki bir kapanış sorun değildir: `this`'i yakalar ve daha sonra çalışır. Döngü halinde birbirine devreden iki kurucu, `new` sırasında yığını taşırmaya bırakılmaz, reddedilir (`E0088`). Record ve enum'ların kendi asıl kurucusu vardır ve başkasını bildiremezler (`E0089`).

Bir record, bileşenlerini parametresiz bir `def this` içinde denetleyebilir:

```onion
record Interval(lo: Int, hi: Int) {
public:
  def this {
    if lo > hi { throw new IllegalArgumentException("lo > hi") }
  }
}
```

- `copy` dahil her kurulumda, bileşenler saklanmadan önce çalışır.
- Bileşenleri değişken olarak görür. Birine atama yapmak saklanan değeri değiştirir.
- `return` içeremez ve bir record'da en çok bir tane olur (`E0089`).

Birincil kurucu her zaman herkese açıktır. Özel kurucu isteyen bir sınıf (fabrika metodu kalıbı) birincil kurucu bildirmez ve varsayılan (özel) bölümde `def this` kullanır.

<!-- en: f10f482f08 -->
## Metotlar

<!-- en: 8464c07e21 -->
### Örnek Metotları

Örnek verileri üzerinde çalışan metotlar:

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
### Metot Aşırı Yükleme

Aynı adlı ama farklı parametreli birden çok metot:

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
### Getter ve Setter Metotları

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
## `this` Referansı

Geçerli örneğe `this` ile başvurun:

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

`this` yalnızca örnek bağlamında kullanılabilir; statik metotlar ve statik alanlar ona başvuramaz.

Onion eskiden `this` için ikinci bir yazım olarak `self`'i de kabul ederdi. Bu kaldırıldı: `self` artık E0117 hatasıdır ve `onion migrate` onu yeniden yazar (bkz. [geçiş kılavuzu](../migration/pre-1.0.md)).

<!-- en: 4610565bc0 -->
## Record'lar

Record'lar; `equals`, `hashCode`, `toString` ve `copy`'si üretilen kısa, değişmez veri sınıflarıdır:

```onion
record Point(x: Int, y: Int)

val p = new Point(1, 2)
p.x()                       // component access (methods)
p.copy(y = 9)               // partial copy with named arguments
p.copy()                    // full clone
p.copy(5, 6)                // positional copy
```

Record'lar kapalı arayüzlerle birlikte `match` desen eşleştirmesinde çalışır ve tip parametresi alabilir:

```onion
record Pair[A, B](first: A, second: B)

val p = new Pair[String, Integer]("gen", 9)
val (s, n) = p                 // destructuring declaration
p.copy(second = 42)            // named-argument copy
```

Bir record, sınıf veya enum gibi, metotlardan oluşan bir `{ ... }` gövdesi de taşıyabilir: örnek metotları, statik fabrikalar, özel yardımcılar ve işleç metotları. Metotlar, üretilen bileşen erişimcilerini görür:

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

Gövde alan da bildirebilir. `static val`, record tipinin bir sabitidir; örnek alanı ise record oluşturulurken bileşenlerden hesaplanır:

```onion
record Circle(radius: Double) {
  val squared: Double = radius * radius      // private: before the first section
public:
  static val UNIT: Circle = new Circle(1.0)
  def area(): Double = squared * 3.14
}

println(Circle::UNIT.area())   // 3.14
```

`==`, `toString`, `copy` ve desenlere yalnızca bileşenler katılır.

Gövde, bir bileşenin erişimcisini yeniden tanımlayamaz: `Fraction` içinde `def num(): Int` E0010'dur. Metoda başka bir ad verin; `num(scale: Int)` gibi parametreli bir aşırı yükleme sorun değildir.

<!-- en: 244abc2729 -->
## Jenerik Sınıflar

Sınıflar `[]` içinde tip parametresi alabilir. Parametre, gövdenin her yerinde sıradan bir tip gibi kullanılır:

```onion
class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}
```

Kurucu, tip argümanlarını çıkarır; bu yüzden `new Box(...)` için `[T]` gerekmez («elmas» biçimi). Beklenen bir tip varsa ondan, yoksa kurucu argümanlarından çıkarılır; jenerik metot çağrısının argümanlarından çıkarım yapmasıyla aynıdır. Açık tip argümanları yine çalışır ve tüm biçimler eşdeğerdir:

```onion
val b: Box[String] = new Box("x")           // T inferred from the expected type
val n: Box[Integer] = new Box(9)            // T inferred as Integer
val b2: Box[String] = new Box[String]("y")  // explicit — same result
val b3 = new Box("z")                       // T inferred from the argument
```

Farklı argümanlar, kurucuda olduğu gibi fonksiyonda da ortak oldukları tipte buluşur:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

def pick[T](a: T, b: T): T = a

val shape: Shape = pick(new Circle(1), new Square(2))   // T is Shape
val n: Double = pick(1, 2.5)                            // T is Double
// pick("a", 1)                                         // ERROR E0000: nothing in common
```

- Bir liste veya map sabiti diğer argümanlara uyar: `[new Square(2)]` yanındaki bir `Shape`, onu `List[Shape]` yapar.
- Değişkendeki bir liste tipini korur, bu yüzden diğer argüman ona uymalıdır.

Parametre tiplerini bildiren bir lambda da hesaba katılır:

```onion
class Loader[K, V](val load: K -> V) {}
val lengths = new Loader((k: String) -> k.length())     // Loader[String, Int]
```

Argümanlardan çıkarım, her tip parametresinin bir argümanla belirlenmesini gerektirir. Onları hiçbir şey belirlemiyorsa yalın jenerik yine reddedilir; beklenen bir tip veya açık tip argümanları verin:

```onion
class Empty[T] { public: def this {} }

// val bad = new Empty()    // ERROR E0066: raw generic type Empty — nothing to
                            // infer T from; write `new Empty[String]()` or
                            // annotate the target
```

Tip argümanları değişmezdir (`Box[Dog]`, `Box[Animal]` değildir); bkz. [Değişkenler ve Tipler](variables-and-types.md#generic-types-java-generics).

<!-- en: 1976b78634 -->
## İşleç Aşırı Yükleme

İkili işleçler, sol işlenendeki kural metotlarına gider (Kotlin tarzı): `a + b`, `a.plus(b)`'yi çağırır; aynı şekilde `-` → `minus`, `*` → `times`, `/` → `div`, `%` → `rem`. Bileşik atama (`a += b`) aynı metodu kullanır. Bir `String` olduğunda `+` yine metin birleştirmedir; sayısal işlenenler de ilkel aritmetiği korur.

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

Tekli `-a`, `a.negate()`'i çağırır.

<!-- en: 9c2499c1cf -->
### Para ve büyük sayılar

`BigDecimal` ve `BigInteger`, ayrıca içe aktarma olmadan bu işleçlere sahiptir:

```onion
import { java.math.BigDecimal }

val price = new BigDecimal("19.99")
var total = price * 3 + new BigDecimal("4.50")   // 64.47, exactly
total -= new BigDecimal("0.47")
println(-total / 7)                              // -9.142857142857142857142857142857143
```

- Diğer işlenen aynı tiptedir, `Int`'tir veya `Long`'dur. `Double` E0001'dir: kesin değildir.
- `BigDecimal` üzerinde `/`, 34 anlamlı basamak tutar ve yarımı çift basamağa yuvarlar. Kendiniz seçmek için `a.divide(b, 2, RoundingMode::HALF_UP)` çağırın.
- `==`, `equals` gibi ondalık basamak sayısını da karşılaştırır: `1.0`, `1.00` değildir. `a.compareTo(b) == 0` kullanın.

<!-- en: 60d92cf7d1 -->
## Enum'lar

Enum'lar standart JVM enum'larına derlenir. Sabitlerin `name()` / `ordinal()`'ı vardır; `values()` ve `valueOf(String)` Java'daki gibi çalışır. Record tarzı parametreler, veri taşıyan enum'lar oluşturur: her parametre, erişimcisi olan bir final alan olur ve sabitler kurucu argümanlarını geçirir.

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

Enum'lar, sabit listesinden sonraki erişim bölümlerinde metot bildirebilir: örnek metotları sabitin verilerini, statik metotlar `values()`'u görür. `static val` de orada çalışır ve sabitlerden sonra atanır:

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
### Cebirsel veri tipleri (`case` durumları)

Durumlar `case` anahtar sözcüğünü kullandığında her durum **kendi** alanlarını taşıyabilir. Enum tam bir çarpımların toplamı olur; böylece cebirsel veri tipi için elle `sealed interface` ve `record`'lar yazmak gerekmez:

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

Alanları olan her durumun (`case Circle(radius: Double)`) tipli alanları ve erişimcileri vardır; tekil durum (`case Origin`) alansızdır ve `new Origin()` olarak kullanılır. Enum, her durum için bir `record` içeren bir `sealed interface`'e çevrilir; böylece eksiksizlik (`E0042`) ve `match` desen eşleştirmesi kendiliğinden gelir.

Bir durum, enum'unun adıyla da yazılabilir: `new Shape.Circle(2.0)`, `case Shape.Circle(r) =>`. İki ad da aynı sınıfı gösterir.

`case` tarzı bir enum, `java.lang.Enum` değil kapalı bir hiyerarşidir; bu yüzden `values()`/`valueOf()`/`ordinal()` içermez. Bunları istediğinizde yukarıdaki yalın sabit biçimini kullanın.

Kapalı bir hiyerarşi olduğu için `case` tarzı bir enum tip parametresi alabilir; `Option` benzeri tipler böyle ifade edilir:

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

Parametreler, üretilen arayüze ve her durumun record'una aktarılır; tip deseni de eşleştirilen değerin tip argümanını geri kazanır: bir `Opt[String]` içinden `Some` eşleştirmek `Some[String]` bağlar, yani `s.value()` yalın `T` değil bir `String`'dir. Yalın sabit biçimi tip parametresi alamaz: `java.lang.Enum`'a derlenir ve JVM onun jenerik olmasına izin vermez.

<!-- en: 19cedbd737 -->
### Kendi bölümlerine ihtiyaç duyan bir durum

Bir `case` satırı gövde, `derive!` veya `from` bölümü almaz. Bir durumun metoda, derleme sırasında denetlenen bir yükleme, kendi JSON kodlamasına veya düzenli ifadeli bir ayrıştırıcıya ihtiyacı varsa onu enum'un yanında, enum'a `conforms` eden bir `record` olarak bildirin ve `case`'i kaldırın:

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

Record, enum'un kapalı kümesine katılır; bu yüzden `match` onu yine listelemelidir. Jenerik bir enum'da tip parametrelerini iki tarafta da yineleyin: `record Some[T](value: T) conforms Opt[T]`.

<!-- en: 3bf4439c99 -->
## İç İçe Tipler

Bir sınıfın, record'un veya enum'un gövdesi tip bildirebilir: `class`, `record`, `interface` veya `enum`.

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

- **Ad.** Barındıranın içinde yalın adı kullanın (`Result`). Dışarıda niteleyin (`Parser.Result`).
- **Dış örnek yok.** İç içe bir tip, Java'nın `static` iç içe sınıfı gibidir. Barındıranın alanlarını ve tip parametrelerini görmez.
- **Erişim.** Bölüm belirler. `private:` bölümündeki veya ilk bölümden önceki iç içe bir tip, yalnızca onu çevreleyen en dıştaki tipin içinde adlandırılabilir (yoksa E0015).
- **Barındıranın üyeleri.** Barındıranın statik üyelerini niteleyin (`Parser::run(...)`). `private` bir üye kendi tipine özel kalır: barındıran ile iç içe tip birbirininkileri görmez.
- **Derinlik.** İç içe tipler de iç içe tip bildirebilir (`A.B.C`).
- **Case enum'ları.** İç içe bir `case` enum'unun durumları onun yanında durur: `Draw.Shape`'in `Draw.Circle`'ı vardır.
- **Java.** JVM adı `Parser$Result`'tır; Java kodu `Parser.Result` yazar.

Bir arayüz veya trait gövdesi de tip bildirebilir. Bunlar herkese açıktır ve metotların arasında durur:

```onion
sealed interface Res[T, E] {
  record Ok[T, E](value: T) conforms Res[T, E]
  record Err[T, E](error: E) conforms Res[T, E]
  def isOk(): Boolean = this is Ok
}

val r: Res[Int, String] = new Res.Ok[Int, String](3)
```

<!-- en: de84845990 -->
## Sonraki Adımlar

- [Kalıtım](inheritance.md) - Sınıfları genişletme ve arayüz gerçekleştirme
- [Java ile Birlikte Çalışma](java-interop.md) - Java sınıflarıyla çalışma
- [Örnekler](../examples/oop.md) - Nesne yönelimli örnekler
