<!-- en: 338998e867 -->
# Klassen und Objekte

Onion ist eine objektorientierte Sprache mit voller Unterstützung für Klassen, Vererbung und Interfaces.

<!-- en: fa0ccdd31c -->
## Klassen definieren

<!-- en: 1e0ee94abc -->
### Einfache Klasse

Eine Klasse definieren Sie mit dem Schlüsselwort `class`:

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
### Objekte erzeugen

Objekte erzeugen Sie mit dem Schlüsselwort `new`:

```onion
val person: Person = new Person("Alice", 30)
println(person.greet())  // "Hello, I'm Alice"
```

<!-- en: 4d281c26a9 -->
## Primäre Konstruktoren

Die knappe Art, eine Klasse zu deklarieren: Die Parameter nach dem Klassennamen bilden den primären Konstruktor. `val`-/`var`-Parameter werden zu öffentlichen Feldern (unveränderlich oder veränderlich), die automatisch belegt werden. Einfache Parameter gibt es nur im Konstruktor: Argumente der Oberklasse und Feldinitialisierer können sie lesen, Methoden nicht. Vorgabewerte und benannte Argumente funktionieren wie überall.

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

Schreiben Sie `private`, `protected` oder `internal` vor `val`/`var`, damit das Feld von außen nicht sichtbar ist:

```onion
class Session(val user: String, private val key: String, private var hits: Int = 0) {
public:
  def touch(): Int { hits++; return hits }
}

val s = new Session("ann", "k1")
println(s.user)      // s.key is an error (E0014)
```

Eine Klasse mit primärem Konstruktor kann mit `def this` weitere Konstruktoren deklarieren, und jeder davon **delegiert an den primären**, mit `: this(...)`. Siehe [Konstruktoren](#constructors) weiter unten.

<!-- en: 6d56162552 -->
## Felder

<!-- en: 17cac7b0ec -->
### Instanzfelder

Deklarieren Sie Instanzfelder mit `val` (unveränderlich) oder `var` (veränderlich) und greifen Sie mit `this.field` darauf zu:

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
### Zugriffsmodifikatoren

Mitglieder sind **standardmäßig privat**. Öffentliche Mitglieder kennzeichnet `public:`:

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

Ein `internal`-Mitglied ist nur in seinem Modul sichtbar, egal in welchem Abschnitt es steht:

```onion
module app.core
class Cache {
  internal var hits: Int                  // any class of app.core reads and writes it
public:
  def this { hits = 0 }
  internal def reset(): void { hits = 0 } // not callable from another module: E0013
}
```

- Es wird zu einem paketprivaten Mitglied kompiliert, daher kann auch Java-Code im selben Paket es verwenden.
- Eine `internal class` lässt sich nur in ihrem Modul benennen (anderswo E0015).
- Für ein Java-Mitglied oder eine Java-Klasse ohne Zugriffsmodifikator gilt dieselbe Regel: verwendbar aus dem Modul, das den Namen des Pakets trägt.

<!-- en: 2e56c3dcde -->
### Statische Mitglieder

Statische Mitglieder gehören zur Klasse, nicht zu den Instanzen:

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
## Konstruktoren

Onion unterscheidet wie Scala und Kotlin primäre und sekundäre Konstruktoren.

- Der **primäre Konstruktor** ist die Parameterliste nach dem Klassennamen zusammen mit den Argumenten der `extends`-Klausel. Hier wird der Konstruktor der Oberklasse aufgerufen, und hier wird jeder `val`-/`var`-Parameter in seinem Feld abgelegt.
- Ein **sekundärer Konstruktor** ist ein `def this(...)` im Klassenrumpf. In einer Klasse mit primärem Konstruktor delegiert jeder sekundäre mit `: this(...)` an ihn, direkt oder über einen anderen sekundären. Diese Regel stellt sicher, dass ein `val`-Feld des primären Konstruktors nie uninitialisiert sichtbar ist und dass die Oberklasse immer so erzeugt wird, wie es die `extends`-Klausel sagt.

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

Jedes andere `def this` mit Parametern in einer Klasse mit primärem Konstruktor ist ein Fehler (`E0087`).

<!-- en: 8b3a6bfaf1 -->
### Code, der beim Erzeugen läuft

Ein `def this { ... }` ohne Parameter neben einem primären Konstruktor läuft bei jedem `new`:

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

- Es läuft, nachdem die Parameter gespeichert und die Initialisierer der Felder ausgeführt sind.
- Es liest alle Parameter des primären Konstruktors. Eine Zuweisung an den Namen eines `val`/`var`-Parameters setzt das Feld.
- Eine Klasse hat höchstens eines. `throws` steht vor dem Rumpf, wie bei einer Methode.
- `def this : this(0) { }`, das delegiert, bleibt ein gewöhnlicher Konstruktor.

<!-- en: 71a1f4e000 -->
### Argumente für die Oberklasse

Argumente für den Konstruktor der Oberklasse stehen in der `extends`-Klausel und nur dort. Ein sekundärer Konstruktor erreicht sie, indem er an den primären delegiert:

```onion
class Animal(val name: String)

class Dog(name: String, val breed: String) extends Animal(name) {
public:
  def this(name: String) : this(name, "mixed") { }
}
```

Eine Klasse ohne Parameterliste, aber mit Argumenten bei `extends`, hat einen parameterlosen primären Konstruktor, der sie weitergibt, genau wie in Kotlin und Scala:

```onion
class Rex extends Animal("Rex") { }      // new Rex().name == "Rex"
```

<!-- en: a237939e50 -->
### Klassen ohne primären Konstruktor

Eine Klasse ohne Parameterliste und ohne Argumente bei `extends` hat keinen primären Konstruktor. Ihre `def this`-Konstruktoren rufen implizit den parameterlosen Konstruktor der Oberklasse auf und dürfen aneinander delegieren:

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

Eine solche Klasse kann ihrer Oberklasse keine Argumente übergeben; schreiben Sie dafür einen primären Konstruktor. (Eine ältere Form, `def this(x) : (x) { }`, leistete das früher und existiert nicht mehr; trifft der Compiler darauf, verweist er auf die `extends`-Klausel.)

<!-- en: 6c16e968b3 -->
### Feldinitialisierer

Feldinitialisierer laufen, nachdem der primäre Konstruktor seine Parameter abgelegt hat. Sie können jeden seiner Parameter lesen, mit oder ohne `val`/`var`:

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

Sie laufen einmal, im primären Konstruktor, unabhängig davon, über welchen Konstruktor `new` ging. Ein einfacher Parameter (ohne `val`/`var`) ist weiterhin kein Feld:

- Liest ihn eine Methode oder ein `static`-Initialisierer, ist das ein Fehler (`E0002`). Deklarieren Sie ihn als `val` oder `var`, um ihn dort zu verwenden.
- In einem Initialisierer hat er Vorrang vor einem gleichnamigen Feld.
- Ein Lambda in einem Initialisierer behält seinen Wert, auch wenn der Konstruktor längst beendet ist.

Der Typ eines Felds kann entfallen, wenn der Wert ihn nennt: `new T(...)`, ein Literal oder `(e as T)`:

```onion
class Cache {
  val lock = new java.util.concurrent.locks.ReentrantLock()
  val seen = new java.util.HashSet[String]()
  var hits = 0
}
```

- Jeder andere Wert, etwa ein Aufruf oder ein Listenliteral, braucht den Typ: `val history: List[Int] = []`.
- `new T(...)` ergibt genau `T`. Für einen weiteren Typ schreiben Sie ihn hin: `val seen: Set[String] = ...`.

<!-- en: bde9a8f719 -->
### Geprüfte Exceptions

Ein Konstruktor deklariert die geprüften Exceptions, die er wirft, wie eine Methode mit `throws` vor dem Rumpf. Onion prüft sie nicht; Aufrufer in Java müssen sie fangen oder deklarieren.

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
### Was Konstruktorargumente nicht dürfen

Während die Argumente der Delegation ausgewertet werden, gibt es das Objekt noch nicht. Innerhalb von `: this(...)` oder `extends B(...)` lassen sich daher weder `this` noch ein Feld lesen (`E0090`); übergeben Sie stattdessen einen Parameter oder eine Konstante. Eine Closure an dieser Stelle ist in Ordnung: Sie fängt `this` ein und läuft später. Zwei Konstruktoren, die im Kreis aneinander delegieren, werden abgelehnt (`E0088`), statt bei `new` den Stack überlaufen zu lassen. Records und Enums haben ihren kanonischen Konstruktor und können keinen weiteren deklarieren (`E0089`).

Ein Record kann seine Komponenten in einem `def this` ohne Parameter prüfen:

```onion
record Interval(lo: Int, hi: Int) {
public:
  def this {
    if lo > hi { throw new IllegalArgumentException("lo > hi") }
  }
}
```

- Es läuft bei jeder Erzeugung, auch bei `copy`, bevor die Komponenten abgelegt werden.
- Es sieht die Komponenten als Variablen. Eine Zuweisung ändert, was abgelegt wird.
- Es darf kein `return` enthalten, und ein Record hat höchstens eines (`E0089`).

Der primäre Konstruktor ist immer öffentlich. Eine Klasse, die einen privaten Konstruktor will (das Muster der Fabrikmethode), deklariert keinen primären und verwendet `def this` im voreingestellten (privaten) Abschnitt.

<!-- en: f10f482f08 -->
## Methoden

<!-- en: 8464c07e21 -->
### Instanzmethoden

Methoden, die mit den Daten der Instanz arbeiten:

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
### Methoden überladen

Mehrere Methoden mit demselben Namen, aber verschiedenen Parametern:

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
### Getter und Setter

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
## Die Referenz `this`

Die aktuelle Instanz sprechen Sie mit `this` an:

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

`this` gibt es nur im Kontext einer Instanz; statische Methoden und Felder können es nicht verwenden.

Früher nahm Onion `self` als zweite Schreibweise für `this` an. Sie ist abgeschafft: `self` ist jetzt der Fehler E0117, und `onion migrate` schreibt es um (siehe die [Migrationsanleitung](../migration/pre-1.0.md)).

<!-- en: 4610565bc0 -->
## Records

Records sind knappe, unveränderliche Datenklassen, für die `equals`, `hashCode`, `toString` und `copy` erzeugt werden:

```onion
record Point(x: Int, y: Int)

val p = new Point(1, 2)
p.x()                       // component access (methods)
p.copy(y = 9)               // partial copy with named arguments
p.copy()                    // full clone
p.copy(5, 6)                // positional copy
```

Zusammen mit sealed Interfaces lassen sich Records mit `match` verwenden, und sie nehmen Typparameter an:

```onion
record Pair[A, B](first: A, second: B)

val p = new Pair[String, Integer]("gen", 9)
val (s, n) = p                 // destructuring declaration
p.copy(second = 42)            // named-argument copy
```

Ein Record kann wie eine Klasse oder ein Enum auch einen Rumpf `{ ... }` mit Methoden haben: Instanzmethoden, statische Fabriken, private Hilfsmethoden und Operatormethoden. Die Methoden sehen die erzeugten Zugriffsmethoden der Komponenten:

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

Der Rumpf darf auch Felder deklarieren. Ein `static val` ist eine Konstante vom Typ des Records; ein Instanzfeld wird beim Erzeugen des Records aus den Komponenten berechnet:

```onion
record Circle(radius: Double) {
  val squared: Double = radius * radius      // private: before the first section
public:
  static val UNIT: Circle = new Circle(1.0)
  def area(): Double = squared * 3.14
}

println(Circle::UNIT.area())   // 3.14
```

Nur Komponenten spielen bei `==`, `toString`, `copy` und Mustern eine Rolle.

Ein Rumpf kann die Zugriffsmethode einer Komponente nicht neu definieren: `def num(): Int` in `Fraction` ist E0010. Benennen Sie die Methode um; eine Überladung mit Parametern wie `num(scale: Int)` ist in Ordnung.

<!-- en: 244abc2729 -->
## Generische Klassen

Klassen können Typparameter in `[]` haben. Ein Parameter steht im ganzen Rumpf wie ein gewöhnlicher Typ zur Verfügung:

```onion
class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}
```

Ein Konstruktor leitet seine Typargumente ab, daher braucht `new Box(...)` kein `[T]` (der „Diamond“). Abgeleitet wird aus dem erwarteten Typ, falls es einen gibt, sonst aus den Konstruktorargumenten, genau wie beim Aufruf einer generischen Methode. Ausdrückliche Typargumente gehen weiterhin, und alle Formen sind gleichwertig:

```onion
val b: Box[String] = new Box("x")           // T inferred from the expected type
val n: Box[Integer] = new Box(9)            // T inferred as Integer
val b2: Box[String] = new Box[String]("y")  // explicit — same result
val b3 = new Box("z")                       // T inferred from the argument
```

Argumente mit verschiedenen Typen einigen sich auf den gemeinsamen Typ, bei Funktionen wie bei Konstruktoren:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

def pick[T](a: T, b: T): T = a

val shape: Shape = pick(new Circle(1), new Square(2))   // T is Shape
val n: Double = pick(1, 2.5)                            // T is Double
// pick("a", 1)                                         // ERROR E0000: nothing in common
```

- Ein Listen- oder Map-Literal richtet sich nach den anderen Argumenten: Ein `Shape` neben `[new Square(2)]` macht daraus eine `List[Shape]`.
- Eine Liste in einer Variablen behält ihren Typ, also muss das andere Argument zu ihr passen.

Auch ein Lambda zählt, wenn es seine Parametertypen angibt:

```onion
class Loader[K, V](val load: K -> V) {}
val lengths = new Loader((k: String) -> k.length())     // Loader[String, Int]
```

Die Ableitung aus Argumenten verlangt, dass jeder Typparameter durch ein Argument festgelegt ist. Legt ihn nichts fest, wird der bloße generische Typ weiterhin abgelehnt; geben Sie dann einen erwarteten Typ oder ausdrückliche Typargumente an:

```onion
class Empty[T] { public: def this {} }

// val bad = new Empty()    // ERROR E0066: raw generic type Empty — nothing to
                            // infer T from; write `new Empty[String]()` or
                            // annotate the target
```

Typargumente sind invariant (`Box[Dog]` ist keine `Box[Animal]`); siehe [Variablen und Typen](variables-and-types.md#generic-types-java-generics).

<!-- en: 1976b78634 -->
## Operatoren überladen

Binäre Operatoren rufen Methoden mit vereinbarten Namen auf dem linken Operanden auf (wie in Kotlin): `a + b` ruft `a.plus(b)` auf, ebenso `-` → `minus`, `*` → `times`, `/` → `div`, `%` → `rem`. Die zusammengesetzte Zuweisung (`a += b`) nutzt dieselbe Methode. Sobald ein `String` beteiligt ist, bleibt `+` die Verkettung, und bei Zahlen bleibt es bei der primitiven Arithmetik.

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

Das unäre `-a` ruft `a.negate()` auf.

<!-- en: 9c2499c1cf -->
### Geldbeträge und große Zahlen

`BigDecimal` und `BigInteger` haben diese Operatoren ohne eigenen Import:

```onion
import { java.math.BigDecimal }

val price = new BigDecimal("19.99")
var total = price * 3 + new BigDecimal("4.50")   // 64.47, exactly
total -= new BigDecimal("0.47")
println(-total / 7)                              // -9.142857142857142857142857142857143
```

- Der andere Operand hat denselben Typ oder ist ein `Int` oder `Long`. Ein `Double` ist E0001, denn er ist nicht exakt.
- `/` behält bei `BigDecimal` 34 signifikante Stellen und rundet genau in der Mitte zur geraden Ziffer. Wollen Sie selbst wählen, rufen Sie `a.divide(b, 2, RoundingMode::HALF_UP)` auf.
- `==` vergleicht wie `equals` auch die Anzahl der Nachkommastellen: `1.0` ist nicht `1.00`. Verwenden Sie `a.compareTo(b) == 0`.

<!-- en: 60d92cf7d1 -->
## Enums

Enums werden zu gewöhnlichen JVM-Enums kompiliert. Konstanten haben `name()` / `ordinal()`; `values()` und `valueOf(String)` funktionieren wie in Java. Mit Parametern wie bei einem Record trägt ein Enum Daten: Jeder Parameter wird zu einem finalen Feld mit Zugriffsmethode, und die Konstanten übergeben Konstruktorargumente.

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

Enums können nach der Liste der Konstanten Methoden in Zugriffsabschnitten deklarieren: Instanzmethoden sehen die Daten der Konstante, statische Methoden sehen `values()`. Auch ein `static val` ist dort möglich; es wird nach den Konstanten belegt:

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
### Algebraische Datentypen (Fälle mit `case`)

Mit dem Schlüsselwort `case` kann jeder Fall seine **eigenen** Felder tragen. Das Enum wird zu einer vollwertigen Summe von Produkten, sodass ein algebraischer Datentyp kein handgeschriebenes `sealed interface` samt `record`s mehr braucht:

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

Jeder Fall mit Daten (`case Circle(radius: Double)`) hat typisierte Felder mit Zugriffsmethoden; ein einzelner Fall (`case Origin`) hat keine Felder und wird als `new Origin()` verwendet. Das Enum wird in ein `sealed interface` mit einem `record` je Fall übersetzt, daher gibt es die Prüfung auf Vollständigkeit (`E0042`) und `match` gratis dazu.

Ein Fall lässt sich auch mit dem Namen seines Enums schreiben: `new Shape.Circle(2.0)`, `case Shape.Circle(r) =>`. Beide Namen meinen dieselbe Klasse.

Ein Enum mit `case` ist eine sealed-Hierarchie und kein `java.lang.Enum`. Es hat daher kein `values()`/`valueOf()`/`ordinal()`; brauchen Sie diese, nehmen Sie die Form mit Konstanten von oben.

Weil es eine sealed-Hierarchie ist, kann ein Enum mit `case` Typparameter haben. Damit lassen sich Typen wie `Option` ausdrücken:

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

Die Parameter gehen auf das erzeugte Interface und den Record jedes Falls über, und ein Typmuster stellt das Typargument des geprüften Werts wieder her: `Some` aus einem `Opt[String]` ergibt `Some[String]`, sodass `s.value()` ein `String` ist und nicht bloß ein `T`. Die Form mit Konstanten kann keine Typparameter haben: Sie wird zu einem `java.lang.Enum` kompiliert, das in der JVM nicht generisch sein darf.

<!-- en: 19cedbd737 -->
### Ein Fall, der eigene Klauseln braucht

Eine `case`-Zeile hat weder Rumpf noch `derive!`- oder `from`-Klausel. Braucht ein Fall eine Methode, ein beim Bauen geprüftes Prädikat, eine eigene JSON-Kodierung oder einen Regex-Parser, deklarieren Sie ihn neben dem Enum als `record`, der sich mit `conforms` auf das Enum bezieht, und lassen das `case` weg:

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

Der Record gehört dann zur sealed-Menge des Enums, `match` muss ihn also weiterhin aufführen. Bei einem generischen Enum wiederholen Sie die Typparameter auf beiden Seiten: `record Some[T](value: T) conforms Opt[T]`.

<!-- en: 3bf4439c99 -->
## Verschachtelte Typen

Der Rumpf einer Klasse, eines Records oder eines Enums darf Typen deklarieren: `class`, `record`, `interface` oder `enum`.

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

- **Name.** Innerhalb des umgebenden Typs genügt der einfache Name (`Result`). Außerhalb wird er qualifiziert (`Parser.Result`).
- **Keine äußere Instanz.** Ein verschachtelter Typ entspricht einer `static` verschachtelten Klasse in Java. Er sieht weder die Felder noch die Typparameter des umgebenden Typs.
- **Zugriff.** Der Abschnitt entscheidet. Ein verschachtelter Typ in einem `private:`-Abschnitt oder vor dem ersten Abschnitt lässt sich nur innerhalb des äußersten umgebenden Typs benennen (sonst E0015).
- **Mitglieder des umgebenden Typs.** Dessen statische Mitglieder werden qualifiziert (`Parser::run(...)`). Ein `private`-Mitglied bleibt für seinen eigenen Typ privat: Der umgebende und der verschachtelte Typ sehen die des anderen nicht.
- **Tiefe.** Verschachtelte Typen dürfen selbst verschachtelte Typen deklarieren (`A.B.C`).
- **Enums mit case.** Die Fälle eines verschachtelten `case`-Enums stehen neben ihm: Zu `Draw.Shape` gehört `Draw.Circle`.
- **Java.** Der Name in der JVM ist `Parser$Result`; Java-Code schreibt `Parser.Result`.

Auch der Rumpf eines Interfaces oder eines Traits darf Typen deklarieren. Sie sind öffentlich und stehen zwischen den Methoden:

```onion
sealed interface Res[T, E] {
  record Ok[T, E](value: T) conforms Res[T, E]
  record Err[T, E](error: E) conforms Res[T, E]
  def isOk(): Boolean = this is Ok
}

val r: Res[Int, String] = new Res.Ok[Int, String](3)
```

<!-- en: de84845990 -->
## Nächste Schritte

- [Vererbung](inheritance.md) - Klassen erweitern und Interfaces implementieren
- [Zusammenspiel mit Java](java-interop.md) - Mit Java-Klassen arbeiten
- [Beispiele](../examples/oop.md) - Objektorientierte Beispiele
