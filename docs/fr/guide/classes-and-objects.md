<!-- en: 338998e867 -->
# Classes et objets

Onion est un langage orienté objet qui prend pleinement en charge les classes, l'héritage et les interfaces.

<!-- en: fa0ccdd31c -->
## Définition de classes

<!-- en: 1e0ee94abc -->
### Classe simple

Définissez une classe avec le mot-clé `class` :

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
### Créer des objets

Créez des objets avec le mot-clé `new` :

```onion
val person: Person = new Person("Alice", 30)
println(person.greet())  // "Hello, I'm Alice"
```

<!-- en: 4d281c26a9 -->
## Constructeurs primaires

La façon concise de déclarer une classe : les paramètres placés après son nom forment le constructeur primaire. Les paramètres `val`/`var` deviennent des champs publics (immuables ou modifiables) affectés automatiquement ; les paramètres simples n'existent que dans le constructeur : les arguments de la superclasse et les initialiseurs de champs peuvent les lire, pas les méthodes. Les valeurs par défaut et les arguments nommés fonctionnent comme partout ailleurs.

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

Mettez `private`, `protected` ou `internal` devant `val`/`var` pour que le champ ne soit pas visible de l'extérieur :

```onion
class Session(val user: String, private val key: String, private var hits: Int = 0) {
public:
  def touch(): Int { hits++; return hits }
}

val s = new Session("ann", "k1")
println(s.user)      // s.key is an error (E0014)
```

Une classe dotée d'un constructeur primaire peut déclarer d'autres constructeurs avec `def this`, et chacun **délègue au primaire** avec `: this(...)`. Voir [Constructeurs](#constructors) plus bas.

<!-- en: 6d56162552 -->
## Champs

<!-- en: 17cac7b0ec -->
### Champs d'instance

Déclarez les champs d'instance avec `val` (immuable) ou `var` (modifiable) et accédez-y par `this.field` :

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
### Modificateurs d'accès

Les membres sont **privés par défaut**. Utilisez `public:` pour marquer les membres publics :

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

Un membre `internal` n'est visible que dans son module, quelle que soit la section où il est écrit :

```onion
module app.core
class Cache {
  internal var hits: Int                  // any class of app.core reads and writes it
public:
  def this { hits = 0 }
  internal def reset(): void { hits = 0 } // not callable from another module: E0013
}
```

- Il est compilé en membre privé au paquet : le code Java du même paquet peut donc aussi l'utiliser.
- Une `internal class` ne peut être nommée que dans son module (E0015 ailleurs).
- Un membre ou une classe Java sans modificateur d'accès suit la même règle : utilisable depuis le module qui porte le nom du paquet.

<!-- en: 2e56c3dcde -->
### Membres statiques

Les membres statiques appartiennent à la classe, pas aux instances :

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
## Constructeurs

Onion suit le modèle de constructeurs primaire et secondaires de Scala et de Kotlin.

- Le **constructeur primaire** est la liste de paramètres placée après le nom de la classe, avec les arguments de la clause `extends`. C'est là que le constructeur de la superclasse est appelé et que chaque paramètre `val`/`var` est rangé dans son champ.
- Un **constructeur secondaire** est un `def this(...)` dans le corps de la classe. Dans une classe dotée d'un constructeur primaire, chaque secondaire lui délègue avec `: this(...)`, directement ou par un autre secondaire. Cette règle garantit qu'un champ `val` du primaire n'est jamais visible avant son initialisation, et que la superclasse est toujours construite comme l'indique la clause `extends`.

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

Tout autre `def this` avec paramètres dans une classe dotée d'un constructeur primaire est une erreur (`E0087`).

<!-- en: 8b3a6bfaf1 -->
### Du code exécuté à la construction

Un `def this { ... }` sans paramètre, à côté d'un constructeur primaire, s'exécute à chaque `new` :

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

- Il s'exécute une fois les paramètres rangés et les initialiseurs des champs exécutés.
- Il lit tous les paramètres du constructeur primaire. Affecter une valeur au nom d'un paramètre `val`/`var` modifie le champ.
- Une classe en a au plus un. `throws` se place avant son corps, comme pour une méthode.
- `def this : this(0) { }`, qui délègue, reste un constructeur ordinaire.

<!-- en: 71a1f4e000 -->
### Arguments de la superclasse

Les arguments du constructeur de la superclasse s'écrivent dans la clause `extends`, et seulement là. Un constructeur secondaire les transmet en déléguant au primaire :

```onion
class Animal(val name: String)

class Dog(name: String, val breed: String) extends Animal(name) {
public:
  def this(name: String) : this(name, "mixed") { }
}
```

Une classe sans liste de paramètres mais avec des arguments dans `extends` a un constructeur primaire sans argument qui les transmet, comme en Kotlin et en Scala :

```onion
class Rex extends Animal("Rex") { }      // new Rex().name == "Rex"
```

<!-- en: a237939e50 -->
### Classes sans constructeur primaire

Une classe qui ne déclare ni liste de paramètres ni arguments dans `extends` n'a pas de constructeur primaire. Ses constructeurs `def this` appellent implicitement le constructeur sans argument de la superclasse, et peuvent se déléguer les uns aux autres :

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

Une telle classe ne peut pas passer d'arguments à sa superclasse ; écrivez un constructeur primaire quand elle en a besoin. (Une ancienne forme, `def this(x) : (x) { }`, servait à cela et n'existe plus ; si le compilateur la rencontre, il renvoie à la clause `extends`.)

<!-- en: 6c16e968b3 -->
### Initialiseurs de champs

Les initialiseurs de champs s'exécutent une fois que le constructeur primaire a rangé ses paramètres. Ils peuvent lire tous les paramètres du primaire, avec ou sans `val`/`var` :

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

Ils s'exécutent une seule fois, dans le primaire, quel que soit le constructeur emprunté par `new`. Un paramètre simple (sans `val`/`var`) n'est toujours pas un champ :

- Une méthode ou un initialiseur `static` qui le lit est une erreur (`E0002`). Déclarez-le `val` ou `var` pour l'utiliser à cet endroit.
- Dans un initialiseur, il l'emporte sur un champ du même nom.
- Une lambda placée dans un initialiseur garde sa valeur après la fin du constructeur.

Le type d'un champ peut être omis quand sa valeur le nomme : `new T(...)`, un littéral ou `(e as T)` :

```onion
class Cache {
  val lock = new java.util.concurrent.locks.ReentrantLock()
  val seen = new java.util.HashSet[String]()
  var hits = 0
}
```

- Toute autre valeur, comme un appel ou un littéral de liste, demande le type : `val history: List[Int] = []`.
- `new T(...)` donne exactement `T`. Écrivez le type pour en garder un plus large : `val seen: Set[String] = ...`.

<!-- en: bde9a8f719 -->
### Exceptions vérifiées

Un constructeur déclare les exceptions vérifiées qu'il lève comme une méthode, avec `throws` avant le corps. Onion ne les vérifie pas ; le code Java appelant doit les attraper ou les déclarer.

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
### Ce que les arguments d'un constructeur ne peuvent pas faire

L'objet n'existe pas encore pendant l'évaluation des arguments de délégation : on ne peut donc lire ni `this` ni un champ dans `: this(...)` ou `extends B(...)` (`E0090`) ; passez plutôt un paramètre ou une constante. Une fermeture à cet endroit ne pose pas de problème : elle capture `this` et s'exécute plus tard. Deux constructeurs qui se délèguent l'un à l'autre en boucle sont refusés (`E0088`), au lieu de faire déborder la pile lors du `new`. Les enregistrements et les énumérations ont leur constructeur canonique et ne peuvent pas en déclarer d'autre (`E0089`).

Un enregistrement peut vérifier ses composants dans un `def this` sans paramètre :

```onion
record Interval(lo: Int, hi: Int) {
public:
  def this {
    if lo > hi { throw new IllegalArgumentException("lo > hi") }
  }
}
```

- Il s'exécute à chaque construction, `copy` compris, avant que les composants soient rangés.
- Il voit les composants comme des variables. En modifier une change ce qui est rangé.
- Il ne peut pas contenir `return`, et un enregistrement en a au plus un (`E0089`).

Le constructeur primaire est toujours public. Une classe qui veut un constructeur privé (le patron de la méthode de fabrique) ne déclare pas de primaire et utilise `def this` dans la section par défaut (privée).

<!-- en: f10f482f08 -->
## Méthodes

<!-- en: 8464c07e21 -->
### Méthodes d'instance

Méthodes qui travaillent sur les données de l'instance :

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
### Surcharge de méthodes

Plusieurs méthodes de même nom, avec des paramètres différents :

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
### Accesseurs (getters et setters)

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
## La référence `this`

Désignez l'instance courante par `this` :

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

`this` n'est disponible que dans un contexte d'instance ; les méthodes et champs statiques ne peuvent pas l'utiliser.

Onion acceptait autrefois `self` comme autre écriture de `this`. Elle a été retirée : `self` donne maintenant l'erreur E0117, et `onion migrate` la réécrit (voir le [guide de migration](../migration/pre-1.0.md)).

<!-- en: 4610565bc0 -->
## Enregistrements

Les enregistrements (`record`) sont des classes de données immuables et concises, dont `equals`, `hashCode`, `toString` et `copy` sont générés :

```onion
record Point(x: Int, y: Int)

val p = new Point(1, 2)
p.x()                       // component access (methods)
p.copy(y = 9)               // partial copy with named arguments
p.copy()                    // full clone
p.copy(5, 6)                // positional copy
```

Combinés à des interfaces sealed, les enregistrements s'utilisent avec `match` ; ils acceptent aussi des paramètres de type :

```onion
record Pair[A, B](first: A, second: B)

val p = new Pair[String, Integer]("gen", 9)
val (s, n) = p                 // destructuring declaration
p.copy(second = 42)            // named-argument copy
```

Un enregistrement peut aussi avoir un corps `{ ... }` contenant des méthodes (d'instance, fabriques statiques, auxiliaires privées, opérateurs), comme une classe ou une énumération. Ces méthodes voient les accesseurs générés pour les composants :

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

Le corps peut aussi déclarer des champs. Un `static val` est une constante du type de l'enregistrement ; un champ d'instance est calculé à partir des composants à la construction :

```onion
record Circle(radius: Double) {
  val squared: Double = radius * radius      // private: before the first section
public:
  static val UNIT: Circle = new Circle(1.0)
  def area(): Double = squared * 3.14
}

println(Circle::UNIT.area())   // 3.14
```

Seuls les composants interviennent dans `==`, `toString`, `copy` et les motifs.

Un corps ne peut pas redéfinir l'accesseur d'un composant : `def num(): Int` dans `Fraction` donne E0010. Renommez la méthode ; une surcharge avec paramètres, comme `num(scale: Int)`, convient.

<!-- en: 244abc2729 -->
## Classes génériques

Une classe peut prendre des paramètres de type entre `[]`. Un paramètre s'utilise dans tout le corps comme un type ordinaire :

```onion
class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}
```

Un constructeur déduit ses arguments de type : `new Box(...)` se passe donc de `[T]` (le « diamant »). Ils sont déduits du type attendu s'il y en a un, et sinon des arguments du constructeur, comme pour un appel de méthode générique. Les arguments de type explicites restent possibles, et toutes les formes sont équivalentes :

```onion
val b: Box[String] = new Box("x")           // T inferred from the expected type
val n: Box[Integer] = new Box(9)            // T inferred as Integer
val b2: Box[String] = new Box[String]("y")  // explicit — same result
val b3 = new Box("z")                       // T inferred from the argument
```

Des arguments de types différents se ramènent au type qu'ils partagent, dans une fonction comme dans un constructeur :

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

def pick[T](a: T, b: T): T = a

val shape: Shape = pick(new Circle(1), new Square(2))   // T is Shape
val n: Double = pick(1, 2.5)                            // T is Double
// pick("a", 1)                                         // ERROR E0000: nothing in common
```

- Un littéral de liste ou de map s'adapte aux autres arguments : un `Shape` à côté de `[new Square(2)]` en fait une `List[Shape]`.
- Une liste contenue dans une variable garde son type ; c'est donc à l'autre argument de lui convenir.

Une lambda compte aussi, quand elle déclare les types de ses paramètres :

```onion
class Loader[K, V](val load: K -> V) {}
val lengths = new Loader((k: String) -> k.length())     // Loader[String, Int]
```

L'inférence par les arguments exige que chaque paramètre de type soit fixé par un argument. Si rien ne les détermine, le générique nu reste refusé ; donnez un type attendu ou des arguments de type explicites :

```onion
class Empty[T] { public: def this {} }

// val bad = new Empty()    // ERROR E0066: raw generic type Empty — nothing to
                            // infer T from; write `new Empty[String]()` or
                            // annotate the target
```

Les arguments de type sont invariants (`Box[Dog]` n'est pas une `Box[Animal]`) ; voir [Variables et types](variables-and-types.md#generic-types-java-generics).

<!-- en: 1976b78634 -->
## Surcharge d'opérateurs

Les opérateurs binaires appellent des méthodes aux noms convenus sur l'opérande de gauche (comme en Kotlin) : `a + b` appelle `a.plus(b)`, et de même `-` → `minus`, `*` → `times`, `/` → `div`, `%` → `rem`. L'affectation composée (`a += b`) passe par la même méthode. `+` reste une concaténation dès qu'une `String` est en jeu, et les opérandes numériques gardent l'arithmétique primitive.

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

Le `-a` unaire appelle `a.negate()`.

<!-- en: 9c2499c1cf -->
### Montants et grands nombres

`BigDecimal` et `BigInteger` disposent de ces opérateurs sans importation particulière :

```onion
import { java.math.BigDecimal }

val price = new BigDecimal("19.99")
var total = price * 3 + new BigDecimal("4.50")   // 64.47, exactly
total -= new BigDecimal("0.47")
println(-total / 7)                              // -9.142857142857142857142857142857143
```

- L'autre opérande est du même type, un `Int` ou un `Long`. Un `Double` donne E0001 : il n'est pas exact.
- `/` sur un `BigDecimal` garde 34 chiffres significatifs et arrondit les cas médians au chiffre pair. Pour choisir, appelez `a.divide(b, 2, RoundingMode::HALF_UP)`.
- `==` compare aussi l'échelle, comme `equals` : `1.0` n'est pas `1.00`. Utilisez `a.compareTo(b) == 0`.

<!-- en: 60d92cf7d1 -->
## Énumérations

Les énumérations sont compilées en énumérations JVM ordinaires. Les constantes ont `name()` / `ordinal()` ; `values()` et `valueOf(String)` fonctionnent comme en Java. Avec des paramètres à la manière des enregistrements, l'énumération porte des données : chaque paramètre devient un champ final avec un accesseur, et les constantes passent des arguments au constructeur.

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

Une énumération peut déclarer des méthodes dans des sections d'accès après la liste des constantes : les méthodes d'instance voient les données de la constante, les méthodes statiques voient `values()`. Un `static val` y est aussi possible ; il reçoit sa valeur après les constantes :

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
### Types de données algébriques (cas avec `case`)

Quand les cas utilisent le mot-clé `case`, chacun peut porter ses **propres** champs. L'énumération devient une véritable somme de produits : un type de données algébrique ne demande plus d'écrire à la main une `sealed interface` et des `record` :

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

Chaque cas à données (`case Circle(radius: Double)`) a des champs typés avec accesseurs ; un cas unique (`case Origin`) n'a pas de champ et s'écrit `new Origin()`. L'énumération est traduite en une `sealed interface` avec un `record` par cas : la vérification d'exhaustivité (`E0042`) et le filtrage par `match` sont donc offerts.

Un cas peut aussi s'écrire avec le nom de son enum : `new Shape.Circle(2.0)`, `case Shape.Circle(r) =>`. Les deux noms désignent la même classe.

Une énumération avec `case` est une hiérarchie scellée et non un `java.lang.Enum` : elle n'a donc pas `values()`/`valueOf()`/`ordinal()`. Utilisez la forme à constantes ci-dessus quand vous en avez besoin.

Comme c'est une hiérarchie scellée, une énumération avec `case` accepte des paramètres de type, ce qui permet d'exprimer des types comme `Option` :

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

Les paramètres passent à l'interface générée et à l'enregistrement de chaque cas, et un motif de type retrouve l'argument de type de la valeur filtrée : filtrer `Some` dans un `Opt[String]` donne `Some[String]`, si bien que `s.value()` est une `String` et non un simple `T`. La forme à constantes n'accepte pas de paramètres de type : elle est compilée en `java.lang.Enum`, que la JVM n'autorise pas à être générique.

<!-- en: 19cedbd737 -->
### Un cas qui a besoin de ses propres clauses

Une ligne `case` n'admet ni corps, ni clause `derive!` ou `from`. Quand un cas a besoin d'une méthode, d'un prédicat vérifié à la compilation, de son propre encodage JSON ou d'un analyseur par expression régulière, déclarez à côté de l'énumération un `record` qui s'y rattache par `conforms`, et retirez le `case` :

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

L'enregistrement rejoint l'ensemble scellé de l'énumération : `match` doit donc toujours le citer. Pour une énumération générique, répétez ses paramètres de type des deux côtés : `record Some[T](value: T) conforms Opt[T]`.

<!-- en: 3bf4439c99 -->
## Types imbriqués

Le corps d'une classe, d'un enregistrement ou d'une énumération peut déclarer des types : `class`, `record`, `interface` ou `enum`.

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

- **Nom.** Dans le type englobant, utilisez le nom simple (`Result`). À l'extérieur, qualifiez-le (`Parser.Result`).
- **Pas d'instance externe.** Un type imbriqué est comme une classe imbriquée `static` de Java. Il ne voit ni les champs ni les paramètres de type du type englobant.
- **Accès.** C'est la section qui décide. Un type imbriqué placé dans une section `private:`, ou avant la première section, ne peut être nommé que dans le type le plus externe qui le contient (sinon E0015).
- **Membres du type englobant.** Qualifiez ses membres statiques (`Parser::run(...)`). Un membre `private` reste privé à son propre type : le type englobant et le type imbriqué ne voient pas ceux de l'autre.
- **Profondeur.** Un type imbriqué peut lui-même déclarer des types imbriqués (`A.B.C`).
- **Énumérations avec case.** Les cas d'une énumération `case` imbriquée se placent à côté d'elle : avec `Draw.Shape`, on a `Draw.Circle`.
- **Java.** Le nom dans la JVM est `Parser$Result` ; le code Java écrit `Parser.Result`.

Le corps d'une interface, ou d'un trait, peut aussi déclarer des types. Ils sont publics et se placent entre les méthodes :

```onion
sealed interface Res[T, E] {
  record Ok[T, E](value: T) conforms Res[T, E]
  record Err[T, E](error: E) conforms Res[T, E]
  def isOk(): Boolean = this is Ok
}

val r: Res[Int, String] = new Res.Ok[Int, String](3)
```

<!-- en: de84845990 -->
## Étapes suivantes

- [Héritage](inheritance.md) - Étendre des classes et implémenter des interfaces
- [Interopérabilité avec Java](java-interop.md) - Travailler avec des classes Java
- [Exemples](../examples/oop.md) - Exemples orientés objet
