<!-- en: 338998e867 -->
# Classi e oggetti

Onion è un linguaggio orientato agli oggetti con pieno supporto per classi, ereditarietà e interfacce.

<!-- en: fa0ccdd31c -->
## Definizione di una classe

<!-- en: 1e0ee94abc -->
### Classe di base

Definisci una classe con la parola chiave `class`:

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
### Creare oggetti

Crea gli oggetti con la parola chiave `new`:

```onion
val person: Person = new Person("Alice", 30)
println(person.greet())  // "Hello, I'm Alice"
```

<!-- en: 4d281c26a9 -->
## Costruttori primari

Il modo conciso di dichiarare una classe: i parametri dopo il nome della classe formano il costruttore primario. I parametri `val`/`var` diventano campi pubblici (final o modificabili) assegnati in automatico; i parametri semplici esistono solo nel costruttore: possono leggerli gli argomenti della superclasse e i valori iniziali dei campi, non i metodi. Valori predefiniti e argomenti con nome funzionano come ovunque.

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

Metti `private`, `protected` o `internal` prima di `val`/`var` per nascondere il campo all'esterno:

```onion
class Session(val user: String, private val key: String, private var hits: Int = 0) {
public:
  def touch(): Int { hits++; return hits }
}

val s = new Session("ann", "k1")
println(s.user)      // s.key is an error (E0014)
```

Una classe con un costruttore primario può dichiararne altri con `def this`, e ognuno di essi **delega al primario** con `: this(...)`. Vedi [Costruttori](#constructors) più sotto.

<!-- en: 6d56162552 -->
## Campi

<!-- en: 17cac7b0ec -->
### Campi di istanza

Dichiara i campi di istanza con `val` (immutabile) o `var` (modificabile) e accedi con `this.field`:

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
### Modificatori di accesso

I membri sono **privati per impostazione predefinita**. Usa `public:` per quelli pubblici:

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

Un membro `internal` è visibile solo nel suo modulo, in qualunque sezione sia scritto:

```onion
module app.core
class Cache {
  internal var hits: Int                  // any class of app.core reads and writes it
public:
  def this { hits = 0 }
  internal def reset(): void { hits = 0 } // not callable from another module: E0013
}
```

- Viene compilato come membro package-private, quindi può usarlo anche il codice Java dello stesso package.
- Una `internal class` si può nominare solo nel suo modulo (altrove è E0015).
- Un membro o una classe Java senza modificatore di accesso segue la stessa regola: si può usare dal modulo che ha il nome del package.

<!-- en: 2e56c3dcde -->
### Membri statici

I membri statici appartengono alla classe, non alle istanze:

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
## Costruttori

Onion ha il modello a costruttore primario e secondari di Scala e Kotlin.

- Il **costruttore primario** è l'elenco di parametri dopo il nome della classe, insieme agli argomenti nella clausola `extends`. È lì che si chiama il costruttore della superclasse e che ogni parametro `val`/`var` viene salvato nel suo campo.
- Un **costruttore secondario** è un `def this(...)` nel corpo della classe. In una classe con un costruttore primario, ogni secondario delega a esso con `: this(...)`, direttamente o tramite un altro secondario. È questa regola a garantire che un campo `val` del primario non si veda mai non inizializzato, e che la superclasse sia sempre costruita come dice la clausola `extends`.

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

Qualsiasi altro `def this` con parametri in una classe con un costruttore primario è un errore (`E0087`).

<!-- en: 8b3a6bfaf1 -->
### Codice eseguito alla costruzione

Un `def this { ... }` senza parametri, accanto a un costruttore primario, viene eseguito a ogni `new`:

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

- Viene eseguito dopo che i parametri sono stati salvati e i valori iniziali dei campi calcolati.
- Legge ogni parametro del costruttore primario. Assegnare al nome di un parametro `val`/`var` imposta il campo.
- Una classe ne ha al massimo uno. `throws` va prima del corpo, come in un metodo.
- `def this : this(0) { }`, che delega, resta un normale costruttore.

<!-- en: 71a1f4e000 -->
### Argomenti della superclasse

Gli argomenti per il costruttore della superclasse si scrivono nella clausola `extends`, e solo lì. Un costruttore secondario li raggiunge delegando al primario:

```onion
class Animal(val name: String)

class Dog(name: String, val breed: String) extends Animal(name) {
public:
  def this(name: String) : this(name, "mixed") { }
}
```

Una classe senza elenco di parametri ma con argomenti su `extends` ha un costruttore primario senza argomenti che li passa, proprio come in Kotlin e Scala:

```onion
class Rex extends Animal("Rex") { }      // new Rex().name == "Rex"
```

<!-- en: a237939e50 -->
### Classi senza costruttore primario

Una classe che non dichiara né un elenco di parametri né argomenti su `extends` non ha un costruttore primario. I suoi costruttori `def this` chiamano implicitamente il costruttore senza argomenti della superclasse, e possono delegare l'uno all'altro:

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

Una classe del genere non può passare argomenti alla superclasse; quando serve, scrivi un costruttore primario. (Una forma più vecchia, `def this(x) : (x) { }`, lo permetteva e non esiste più: se il compilatore la incontra, indica la clausola `extends`.)

<!-- en: 6c16e968b3 -->
### Valori iniziali dei campi

I valori iniziali dei campi si calcolano dopo che il costruttore primario ha salvato i suoi parametri. Possono leggere ogni parametro del primario, con o senza `val`/`var`:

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

Si calcolano una volta sola, nel primario, qualunque costruttore abbia usato `new`. Un parametro semplice (senza `val`/`var`) resta comunque diverso da un campo:

- Un metodo o un valore iniziale `static` che ne legge uno è un errore (`E0002`). Dichiaralo `val` o `var` per usarlo lì.
- In un valore iniziale ha la precedenza su un campo con lo stesso nome.
- Una lambda in un valore iniziale ne conserva il valore anche dopo il ritorno del costruttore.

Il tipo di un campo si può omettere quando il suo valore lo nomina: `new T(...)`, un letterale o `(e as T)`:

```onion
class Cache {
  val lock = new java.util.concurrent.locks.ReentrantLock()
  val seen = new java.util.HashSet[String]()
  var hits = 0
}
```

- Qualsiasi altro valore, come una chiamata o il letterale di una lista, ha bisogno del tipo: `val history: List[Int] = []`.
- `new T(...)` dà esattamente `T`. Scrivi il tipo per tenerne uno più ampio: `val seen: Set[String] = ...`.

<!-- en: bde9a8f719 -->
### Eccezioni controllate

Un costruttore dichiara le eccezioni controllate che lancia come fa un metodo, con `throws` prima del corpo. Onion non le verifica; chi chiama da Java deve catturarle o dichiararle.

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
### Che cosa non possono fare gli argomenti di un costruttore

Mentre si calcolano gli argomenti della delega l'oggetto non esiste ancora, quindi dentro `: this(...)` o `extends B(...)` non si possono leggere né `this` né un campo (`E0090`); passa un parametro o una costante. Una closure in quella posizione va bene: cattura `this` e viene eseguita più tardi. Due costruttori che delegano l'uno all'altro in cerchio vengono rifiutati (`E0088`), invece di esaurire lo stack al momento di `new`. Record ed enum hanno il loro costruttore canonico e non possono dichiararne un altro (`E0089`).

Un record può controllare i suoi componenti in un `def this` senza parametri:

```onion
record Interval(lo: Int, hi: Int) {
public:
  def this {
    if lo > hi { throw new IllegalArgumentException("lo > hi") }
  }
}
```

- Viene eseguito a ogni costruzione, `copy` compreso, prima che i componenti siano salvati.
- Vede i componenti come variabili. Assegnare a uno cambia ciò che viene salvato.
- Non può contenere `return`, e un record ne ha al massimo uno (`E0089`).

Il costruttore primario è sempre pubblico. Una classe che vuole un costruttore privato (lo schema del metodo factory) non dichiara un primario e usa `def this` nella sezione predefinita, che è privata.

<!-- en: f10f482f08 -->
## Metodi

<!-- en: 8464c07e21 -->
### Metodi di istanza

Metodi che lavorano sui dati dell'istanza:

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
### Overload dei metodi

Più metodi con lo stesso nome ma parametri diversi:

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
### Metodi getter e setter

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
## Il riferimento `this`

Indica l'istanza corrente con `this`:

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

`this` è disponibile solo nel contesto di un'istanza; metodi e campi statici non possono usarlo.

Un tempo Onion accettava `self` come altro modo di scrivere `this`. È stato ritirato: ora `self` è l'errore E0117, e `onion migrate` lo riscrive (vedi la [guida alla migrazione](../migration/pre-1.0.md)).

<!-- en: 4610565bc0 -->
## Record

I record sono classi di dati concise e immutabili, con `equals`, `hashCode`, `toString` e `copy` generati:

```onion
record Point(x: Int, y: Int)

val p = new Point(1, 2)
p.x()                       // component access (methods)
p.copy(y = 9)               // partial copy with named arguments
p.copy()                    // full clone
p.copy(5, 6)                // positional copy
```

Insieme alle interfacce sealed, i record funzionano con il pattern matching di `match`; possono avere parametri di tipo:

```onion
record Pair[A, B](first: A, second: B)

val p = new Pair[String, Integer]("gen", 9)
val (s, n) = p                 // destructuring declaration
p.copy(second = 42)            // named-argument copy
```

Un record può avere anche un corpo `{ ... }` con metodi (di istanza, factory statici, ausiliari privati e operatori), proprio come una classe o un enum. I metodi vedono i metodi di accesso generati per i componenti:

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

Il corpo può dichiarare anche campi. Un `static val` è una costante del tipo record; un campo di istanza viene calcolato dai componenti quando si crea il record:

```onion
record Circle(radius: Double) {
  val squared: Double = radius * radius      // private: before the first section
public:
  static val UNIT: Circle = new Circle(1.0)
  def area(): Double = squared * 3.14
}

println(Circle::UNIT.area())   // 3.14
```

Solo i componenti contano in `==`, `toString`, `copy` e nei pattern.

Un corpo non può ridefinire il metodo di accesso di un componente: `def num(): Int` in `Fraction` è E0010. Dai un altro nome al metodo; un overload con parametri, come `num(scale: Int)`, va bene.

<!-- en: 244abc2729 -->
## Classi generiche

Le classi possono avere parametri di tipo tra `[]`. Un parametro si usa in tutto il corpo come un tipo qualsiasi:

```onion
class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}
```

Un costruttore deduce i suoi argomenti di tipo, quindi `new Box(...)` non ha bisogno di `[T]` (il «diamante»). Si deducono dal tipo atteso quando c'è, altrimenti dagli argomenti del costruttore, come nella chiamata di un metodo generico. Gli argomenti di tipo espliciti funzionano ancora, e tutte le forme sono equivalenti:

```onion
val b: Box[String] = new Box("x")           // T inferred from the expected type
val n: Box[Integer] = new Box(9)            // T inferred as Integer
val b2: Box[String] = new Box[String]("y")  // explicit — same result
val b3 = new Box("z")                       // T inferred from the argument
```

Argomenti diversi si accordano sul tipo che hanno in comune, in una funzione come in un costruttore:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

def pick[T](a: T, b: T): T = a

val shape: Shape = pick(new Circle(1), new Square(2))   // T is Shape
val n: Double = pick(1, 2.5)                            // T is Double
// pick("a", 1)                                         // ERROR E0000: nothing in common
```

- Il letterale di una lista o di una mappa si adegua agli altri argomenti: una `Shape` accanto a `[new Square(2)]` ne fa una `List[Shape]`.
- Una lista in una variabile conserva il suo tipo, quindi è l'altro argomento a doversi adattare.

Conta anche una lambda, quando dichiara i tipi dei suoi parametri:

```onion
class Loader[K, V](val load: K -> V) {}
val lengths = new Loader((k: String) -> k.length())     // Loader[String, Int]
```

La deduzione dagli argomenti richiede che ogni parametro di tipo sia fissato da un argomento. Quando nulla li determina, il generico da solo viene ancora rifiutato: indica un tipo atteso o gli argomenti di tipo:

```onion
class Empty[T] { public: def this {} }

// val bad = new Empty()    // ERROR E0066: raw generic type Empty — nothing to
                            // infer T from; write `new Empty[String]()` or
                            // annotate the target
```

Gli argomenti di tipo sono invarianti (`Box[Dog]` non è una `Box[Animal]`); vedi [Variabili e tipi](variables-and-types.md#generic-types-java-generics).

<!-- en: 1976b78634 -->
## Overload degli operatori

Gli operatori binari chiamano metodi convenzionali dell'operando di sinistra (come in Kotlin): `a + b` chiama `a.plus(b)`, e allo stesso modo `-` → `minus`, `*` → `times`, `/` → `div`, `%` → `rem`. L'assegnazione composta (`a += b`) usa lo stesso metodo. `+` resta concatenazione di stringhe quando c'è una `String`, e gli operandi numerici mantengono l'aritmetica dei primitivi.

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

`-a` unario chiama `a.negate()`.

<!-- en: 9c2499c1cf -->
### Denaro e numeri grandi

`BigDecimal` e `BigInteger` hanno questi operatori senza bisogno di importazioni:

```onion
import { java.math.BigDecimal }

val price = new BigDecimal("19.99")
var total = price * 3 + new BigDecimal("4.50")   // 64.47, exactly
total -= new BigDecimal("0.47")
println(-total / 7)                              // -9.142857142857142857142857142857143
```

- L'altro operando è dello stesso tipo, un `Int` o un `Long`. Un `Double` è E0001: non è esatto.
- `/` su un `BigDecimal` mantiene 34 cifre significative e arrotonda la metà alla cifra pari. Per scegliere, chiama `a.divide(b, 2, RoundingMode::HALF_UP)`.
- `==` confronta anche il numero di decimali, come `equals`: `1.0` non è `1.00`. Usa `a.compareTo(b) == 0`.

<!-- en: 60d92cf7d1 -->
## Enum

Gli enum vengono compilati in normali enum della JVM. Le costanti hanno `name()` / `ordinal()`; `values()` e `valueOf(String)` funzionano come in Java. I parametri in stile record danno enum che portano dati: ogni parametro diventa un campo final con un metodo di accesso, e le costanti passano gli argomenti al costruttore.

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

Gli enum possono dichiarare metodi nelle sezioni di accesso dopo l'elenco delle costanti: i metodi di istanza vedono i dati della costante, quelli statici vedono `values()`. Vi si può usare anche un `static val`, che viene impostato dopo le costanti:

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
### Tipi di dati algebrici (casi con `case`)

Quando i casi usano la parola chiave `case`, ognuno può avere i **propri** campi: l'enum diventa una vera somma di prodotti, e un tipo di dati algebrico non richiede più di scrivere a mano una `sealed interface` e dei `record`:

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

Ogni caso con campi (`case Circle(radius: Double)`) ha campi tipizzati con metodi di accesso; un caso singolo (`case Origin`) non ha campi e si usa come `new Origin()`. L'enum si traduce in una `sealed interface` con un `record` per caso, quindi l'esaustività (`E0042`) e il pattern matching con `match` arrivano gratis.

Un caso si può scrivere anche con il nome del suo enum: `new Shape.Circle(2.0)`, `case Shape.Circle(r) =>`. I due nomi indicano la stessa classe.

Un enum con `case` è una gerarchia sealed e non un `java.lang.Enum`, quindi non ha `values()`/`valueOf()`/`ordinal()`: se ti servono, usa la forma a costanti vista sopra.

Essendo una gerarchia sealed, un enum con `case` può avere parametri di tipo, e questo permette di esprimere tipi simili a `Option`:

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

I parametri passano all'interfaccia generata e al record di ogni caso, e un pattern di tipo recupera l'argomento di tipo del valore esaminato: riconoscere `Some` in un `Opt[String]` lega `Some[String]`, quindi `s.value()` è una `String` e non il semplice `T`. La forma a costanti non può avere parametri di tipo: diventa un `java.lang.Enum`, che la JVM non permette di rendere generico.

<!-- en: 19cedbd737 -->
### Un caso che ha bisogno di clausole proprie

Una riga `case` non accetta corpo, `derive!` né clausola `from`. Quando un caso ha bisogno di un metodo, di un predicato controllato durante la build, di una propria codifica JSON o di un parser con espressione regolare, dichiaralo come `record` accanto all'enum con `conforms`, e togli il `case`:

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

Il record entra nell'insieme sealed dell'enum, quindi `match` deve comunque elencarlo. Per un enum generico, ripeti i parametri di tipo da entrambe le parti: `record Some[T](value: T) conforms Opt[T]`.

<!-- en: 3bf4439c99 -->
## Tipi annidati

Il corpo di una classe, di un record o di un enum può dichiarare tipi: `class`, `record`, `interface` o `enum`.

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

- **Nome.** Dentro il tipo ospite usa il nome semplice (`Result`). Fuori, qualificalo (`Parser.Result`).
- **Nessuna istanza esterna.** Un tipo annidato è come una classe annidata `static` di Java. Non vede i campi né i parametri di tipo dell'ospite.
- **Accesso.** Decide la sezione. Un tipo annidato in una sezione `private:`, o prima della prima sezione, si può nominare solo dentro il tipo più esterno che lo contiene (altrimenti E0015).
- **Membri dell'ospite.** Qualifica i membri statici dell'ospite (`Parser::run(...)`). Un membro `private` resta privato del suo tipo: l'ospite e un tipo annidato non vedono quelli dell'altro.
- **Profondità.** I tipi annidati possono dichiarare altri tipi annidati (`A.B.C`).
- **Enum con case.** I casi di un enum `case` annidato stanno accanto a esso: `Draw.Shape` ha `Draw.Circle`.
- **Java.** Il nome JVM è `Parser$Result`; il codice Java scrive `Parser.Result`.

Anche il corpo di un'interfaccia o di un trait può dichiarare tipi. Sono pubblici e stanno tra i metodi:

```onion
sealed interface Res[T, E] {
  record Ok[T, E](value: T) conforms Res[T, E]
  record Err[T, E](error: E) conforms Res[T, E]
  def isOk(): Boolean = this is Ok
}

val r: Res[Int, String] = new Res.Ok[Int, String](3)
```

<!-- en: de84845990 -->
## Passi successivi

- [Ereditarietà](inheritance.md) - Estendere classi e implementare interfacce
- [Interoperabilità con Java](java-interop.md) - Lavorare con le classi Java
- [Esempi](../examples/oop.md) - Esempi orientati agli oggetti
