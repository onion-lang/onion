<!-- en: 338998e867 -->
# Clases y objetos

Onion es un lenguaje orientado a objetos con soporte completo para clases, herencia e interfaces.

<!-- en: fa0ccdd31c -->
## Definición de clases

<!-- en: 1e0ee94abc -->
### Clase básica

Define una clase con la palabra clave `class`:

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
### Creación de objetos

Crea objetos con la palabra clave `new`:

```onion
val person: Person = new Person("Alice", 30)
println(person.greet())  // "Hello, I'm Alice"
```

<!-- en: 4d281c26a9 -->
## Constructores primarios

La forma concisa de declarar una clase: los parámetros que siguen al nombre forman el constructor primario. Los parámetros `val`/`var` se convierten en campos públicos (inmutables o mutables) que se asignan solos; los parámetros simples existen solo en el constructor: los argumentos de la superclase y los inicializadores de campos pueden leerlos, los métodos no. Los valores predeterminados y los argumentos con nombre funcionan como en todas partes.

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

Pon `private`, `protected` o `internal` delante de `val`/`var` para que el campo no se vea desde fuera:

```onion
class Session(val user: String, private val key: String, private var hits: Int = 0) {
public:
  def touch(): Int { hits++; return hits }
}

val s = new Session("ann", "k1")
println(s.user)      // s.key is an error (E0014)
```

Una clase con constructor primario puede declarar más constructores con `def this`, y cada uno **delega en el primario** con `: this(...)`. Consulta [Constructores](#constructors) más abajo.

<!-- en: 6d56162552 -->
## Campos

<!-- en: 17cac7b0ec -->
### Campos de instancia

Declara los campos de instancia con `val` (inmutable) o `var` (mutable) y accede a ellos con `this.field`:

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
### Modificadores de acceso

Los miembros son **privados de forma predeterminada**. Usa `public:` para marcar los públicos:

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

Un miembro `internal` solo es visible en su módulo, sea cual sea la sección en la que esté escrito:

```onion
module app.core
class Cache {
  internal var hits: Int                  // any class of app.core reads and writes it
public:
  def this { hits = 0 }
  internal def reset(): void { hits = 0 } // not callable from another module: E0013
}
```

- Se compila como miembro privado del paquete, así que el código Java del mismo paquete también puede usarlo.
- Una `internal class` solo se puede nombrar en su módulo (fuera de él, E0015).
- Un miembro o una clase de Java sin modificador de acceso sigue la misma regla: se puede usar desde el módulo que lleva el nombre del paquete.

<!-- en: 2e56c3dcde -->
### Miembros estáticos

Los miembros estáticos pertenecen a la clase, no a las instancias:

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
## Constructores

Onion sigue el modelo de constructor primario y secundarios de Scala y Kotlin.

- El **constructor primario** es la lista de parámetros que sigue al nombre de la clase, junto con los argumentos de la cláusula `extends`. Ahí se llama al constructor de la superclase y se guarda cada parámetro `val`/`var` en su campo.
- Un **constructor secundario** es un `def this(...)` en el cuerpo de la clase. En una clase con constructor primario, todos los secundarios delegan en él con `: this(...)`, directamente o a través de otro secundario. Esa regla garantiza que un campo `val` del primario nunca se vea sin inicializar, y que la superclase se construya siempre como indica la cláusula `extends`.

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

Cualquier otro `def this` con parámetros en una clase con constructor primario es un error (`E0087`).

<!-- en: 8b3a6bfaf1 -->
### Código que se ejecuta al construir

Un `def this { ... }` sin parámetros, junto a un constructor primario, se ejecuta en cada `new`:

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

- Se ejecuta después de guardar los parámetros y de ejecutar los inicializadores de los campos.
- Lee todos los parámetros del constructor primario. Asignar al nombre de un parámetro `val`/`var` cambia el campo.
- Una clase tiene como mucho uno. `throws` va delante del cuerpo, como en un método.
- `def this : this(0) { }`, que delega, sigue siendo un constructor corriente.

<!-- en: 71a1f4e000 -->
### Argumentos de la superclase

Los argumentos del constructor de la superclase se escriben en la cláusula `extends`, y solo ahí. Un constructor secundario los hace llegar delegando en el primario:

```onion
class Animal(val name: String)

class Dog(name: String, val breed: String) extends Animal(name) {
public:
  def this(name: String) : this(name, "mixed") { }
}
```

Una clase sin lista de parámetros pero con argumentos en `extends` tiene un constructor primario sin argumentos que los transmite, igual que en Kotlin y Scala:

```onion
class Rex extends Animal("Rex") { }      // new Rex().name == "Rex"
```

<!-- en: a237939e50 -->
### Clases sin constructor primario

Una clase que no declara lista de parámetros ni argumentos en `extends` no tiene constructor primario. Sus constructores `def this` llaman de forma implícita al constructor sin argumentos de la superclase, y pueden delegar unos en otros:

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

Una clase así no puede pasar argumentos a su superclase; escribe un constructor primario cuando lo necesite. (Una forma antigua, `def this(x) : (x) { }`, servía para eso y ya no existe; si el compilador la encuentra, señala la cláusula `extends`.)

<!-- en: 6c16e968b3 -->
### Inicializadores de campos

Los inicializadores de campos se ejecutan después de que el constructor primario guarde sus parámetros. Pueden leer todos los parámetros del primario, tengan o no `val`/`var`:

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

Se ejecutan una vez, en el primario, sea cual sea el constructor por el que pasó `new`. Un parámetro simple (sin `val`/`var`) sigue sin ser un campo:

- Un método o un inicializador `static` que lo lea es un error (`E0002`). Decláralo `val` o `var` para usarlo ahí.
- En un inicializador tiene prioridad sobre un campo del mismo nombre.
- Una lambda en un inicializador conserva su valor cuando el constructor ya ha terminado.

Se puede omitir el tipo de un campo cuando su valor lo nombra: `new T(...)`, un literal o `(e as T)`:

```onion
class Cache {
  val lock = new java.util.concurrent.locks.ReentrantLock()
  val seen = new java.util.HashSet[String]()
  var hits = 0
}
```

- Cualquier otro valor, como una llamada o un literal de lista, necesita el tipo: `val history: List[Int] = []`.
- `new T(...)` da exactamente `T`. Escribe el tipo para conservar uno más amplio: `val seen: Set[String] = ...`.

<!-- en: bde9a8f719 -->
### Excepciones comprobadas

Un constructor declara las excepciones comprobadas que lanza igual que un método, con `throws` antes del cuerpo. Onion no las comprueba; el código Java que lo llame debe capturarlas o declararlas.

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
### Lo que no pueden hacer los argumentos de un constructor

El objeto aún no existe mientras se evalúan los argumentos de la delegación, así que dentro de `: this(...)` o `extends B(...)` no se puede leer ni `this` ni un campo (`E0090`); pasa un parámetro o una constante. Una clausura en esa posición sí es válida: captura `this` y se ejecuta más tarde. Dos constructores que delegan el uno en el otro en ciclo se rechazan (`E0088`), en lugar de desbordar la pila en `new`. Los registros y los enums tienen su constructor canónico y no pueden declarar otro (`E0089`).

Un registro puede comprobar sus componentes en un `def this` sin parámetros:

```onion
record Interval(lo: Int, hi: Int) {
public:
  def this {
    if lo > hi { throw new IllegalArgumentException("lo > hi") }
  }
}
```

- Se ejecuta en cada construcción, incluido `copy`, antes de guardar los componentes.
- Ve los componentes como variables. Asignar a uno cambia lo que se guarda.
- No puede contener `return`, y un registro tiene como máximo uno (`E0089`).

El constructor primario siempre es público. Una clase que quiere un constructor privado (el patrón de método de fábrica) no declara primario y usa `def this` en la sección predeterminada (privada).

<!-- en: f10f482f08 -->
## Métodos

<!-- en: 8464c07e21 -->
### Métodos de instancia

Métodos que trabajan con los datos de la instancia:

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
### Sobrecarga de métodos

Varios métodos con el mismo nombre y distintos parámetros:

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
### Métodos de acceso (getters y setters)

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
## La referencia `this`

Refiérete a la instancia actual con `this`:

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

`this` solo está disponible en contextos de instancia; los métodos y campos estáticos no pueden usarlo.

Onion aceptaba antes `self` como otra forma de escribir `this`. Se ha retirado: `self` es ahora el error E0117, y `onion migrate` lo reescribe (consulta la [guía de migración](../migration/pre-1.0.md)).

<!-- en: 4610565bc0 -->
## Registros

Los registros son clases de datos inmutables y concisas, con `equals`, `hashCode`, `toString` y `copy` generados:

```onion
record Point(x: Int, y: Int)

val p = new Point(1, 2)
p.x()                       // component access (methods)
p.copy(y = 9)               // partial copy with named arguments
p.copy()                    // full clone
p.copy(5, 6)                // positional copy
```

Los registros funcionan con `match` cuando se combinan con interfaces sealed, y admiten parámetros de tipo:

```onion
record Pair[A, B](first: A, second: B)

val p = new Pair[String, Integer]("gen", 9)
val (s, n) = p                 // destructuring declaration
p.copy(second = 42)            // named-argument copy
```

Un registro también puede llevar un cuerpo `{ ... }` con métodos (de instancia, fábricas estáticas, auxiliares privados y operadores), igual que una clase o un enum. Los métodos ven los métodos de acceso generados para los componentes:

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

El cuerpo también puede declarar campos. Un `static val` es una constante del tipo del registro; un campo de instancia se calcula a partir de los componentes al construir el registro:

```onion
record Circle(radius: Double) {
  val squared: Double = radius * radius      // private: before the first section
public:
  static val UNIT: Circle = new Circle(1.0)
  def area(): Double = squared * 3.14
}

println(Circle::UNIT.area())   // 3.14
```

Solo los componentes intervienen en `==`, `toString`, `copy` y los patrones.

Un cuerpo no puede redefinir el método de acceso de un componente: `def num(): Int` en `Fraction` es E0010. Cambia el nombre del método; una sobrecarga con parámetros, como `num(scale: Int)`, es válida.

<!-- en: 244abc2729 -->
## Clases genéricas

Las clases pueden tener parámetros de tipo entre `[]`. Un parámetro está disponible en todo el cuerpo como un tipo corriente:

```onion
class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}
```

Un constructor infiere sus argumentos de tipo, así que `new Box(...)` no necesita `[T]` (el «diamante»). Se infieren del tipo esperado, si lo hay, y si no de los argumentos del constructor, igual que en una llamada a un método genérico. Los argumentos de tipo explícitos siguen siendo válidos, y todas las formas son equivalentes:

```onion
val b: Box[String] = new Box("x")           // T inferred from the expected type
val n: Box[Integer] = new Box(9)            // T inferred as Integer
val b2: Box[String] = new Box[String]("y")  // explicit — same result
val b3 = new Box("z")                       // T inferred from the argument
```

Los argumentos de tipos distintos se resuelven al tipo que comparten, tanto en una función como en un constructor:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

def pick[T](a: T, b: T): T = a

val shape: Shape = pick(new Circle(1), new Square(2))   // T is Shape
val n: Double = pick(1, 2.5)                            // T is Double
// pick("a", 1)                                         // ERROR E0000: nothing in common
```

- Un literal de lista o de mapa se adapta a los demás argumentos: un `Shape` junto a `[new Square(2)]` lo convierte en `List[Shape]`.
- Una lista guardada en una variable conserva su tipo, así que el otro argumento tiene que encajar con ella.

Una lambda también cuenta, si declara los tipos de sus parámetros:

```onion
class Loader[K, V](val load: K -> V) {}
val lengths = new Loader((k: String) -> k.length())     // Loader[String, Int]
```

La inferencia por argumentos exige que algún argumento determine cada parámetro de tipo. Cuando nada los determina, el genérico sin argumentos se rechaza; indica un tipo esperado o argumentos de tipo explícitos:

```onion
class Empty[T] { public: def this {} }

// val bad = new Empty()    // ERROR E0066: raw generic type Empty — nothing to
                            // infer T from; write `new Empty[String]()` or
                            // annotate the target
```

Los argumentos de tipo son invariantes (`Box[Dog]` no es un `Box[Animal]`); consulta [Variables y tipos](variables-and-types.md#generic-types-java-generics).

<!-- en: 1976b78634 -->
## Sobrecarga de operadores

Los operadores binarios llaman a métodos con nombres convenidos del operando izquierdo (como en Kotlin): `a + b` llama a `a.plus(b)`, y del mismo modo `-` → `minus`, `*` → `times`, `/` → `div`, `%` → `rem`. La asignación compuesta (`a += b`) usa el mismo método. `+` sigue siendo concatenación siempre que interviene un `String`, y los operandos numéricos mantienen la aritmética primitiva.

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

El `-a` unario llama a `a.negate()`.

<!-- en: 9c2499c1cf -->
### Dinero y números grandes

`BigDecimal` y `BigInteger` tienen estos operadores sin necesidad de importarlos:

```onion
import { java.math.BigDecimal }

val price = new BigDecimal("19.99")
var total = price * 3 + new BigDecimal("4.50")   // 64.47, exactly
total -= new BigDecimal("0.47")
println(-total / 7)                              // -9.142857142857142857142857142857143
```

- El otro operando es del mismo tipo, un `Int` o un `Long`. Un `Double` es E0001: no es exacto.
- `/` sobre un `BigDecimal` conserva 34 dígitos significativos y redondea los empates al par. Para elegir, llama a `a.divide(b, 2, RoundingMode::HALF_UP)`.
- `==` compara también la escala, como `equals`: `1.0` no es `1.00`. Usa `a.compareTo(b) == 0`.

<!-- en: 60d92cf7d1 -->
## Enums

Los enums se compilan como enums normales de la JVM. Las constantes tienen `name()` / `ordinal()`; `values()` y `valueOf(String)` funcionan como en Java. Con parámetros al estilo de los registros, el enum lleva datos: cada parámetro se convierte en un campo final con método de acceso, y las constantes pasan argumentos al constructor.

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

Los enums pueden declarar métodos en secciones de acceso después de la lista de constantes: los de instancia ven los datos de la constante y los estáticos ven `values()`. Ahí también se admite un `static val`, que se asigna después de las constantes:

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
### Tipos de datos algebraicos (casos con `case`)

Cuando los casos usan la palabra clave `case`, cada uno puede llevar sus **propios** campos. El enum pasa a ser una suma de productos completa, así que un tipo de datos algebraico ya no necesita una `sealed interface` y varios `record` escritos a mano:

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

Cada caso con datos (`case Circle(radius: Double)`) tiene campos con tipo y métodos de acceso; un caso único (`case Origin`) no tiene campos y se usa como `new Origin()`. El enum se traduce a una `sealed interface` con un `record` por caso, de modo que la comprobación de exhaustividad (`E0042`) y el `match` vienen incluidos.

Un caso también se puede escribir con el nombre de su enum: `new Shape.Circle(2.0)`, `case Shape.Circle(r) =>`. Los dos nombres designan la misma clase.

Un enum con `case` es una jerarquía sellada y no un `java.lang.Enum`, así que no tiene `values()`/`valueOf()`/`ordinal()`; usa la forma de constantes de arriba cuando los necesites.

Al ser una jerarquía sellada, un enum con `case` admite parámetros de tipo, lo que permite expresar tipos como `Option`:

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

Los parámetros pasan a la interfaz generada y al registro de cada caso, y un patrón de tipo recupera el argumento de tipo del valor comparado: al extraer `Some` de un `Opt[String]` se obtiene `Some[String]`, así que `s.value()` es un `String` y no un simple `T`. La forma de constantes no admite parámetros de tipo: se compila como `java.lang.Enum`, que la JVM no permite que sea genérico.

<!-- en: 19cedbd737 -->
### Un caso que necesita sus propias cláusulas

Una línea `case` no admite cuerpo ni cláusulas `derive!` o `from`. Cuando un caso necesita un método, un predicado comprobado al compilar, su propia codificación JSON o un analizador con expresión regular, declara junto al enum un `record` que lo cumpla con `conforms`, y quita el `case`:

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

El registro se une al conjunto sellado del enum, así que `match` debe incluirlo igualmente. Para un enum genérico, repite sus parámetros de tipo en ambos lados: `record Some[T](value: T) conforms Opt[T]`.

<!-- en: 3bf4439c99 -->
## Tipos anidados

El cuerpo de una clase, un registro o un enum puede declarar tipos: `class`, `record`, `interface` o `enum`.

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

- **Nombre.** Dentro del tipo que lo contiene, usa el nombre simple (`Result`). Fuera, cualifícalo (`Parser.Result`).
- **Sin instancia externa.** Un tipo anidado es como una clase anidada `static` de Java. No ve los campos ni los parámetros de tipo del tipo que lo contiene.
- **Acceso.** Lo decide la sección. Un tipo anidado en una sección `private:`, o antes de la primera sección, solo se puede nombrar dentro del tipo más externo que lo contiene (si no, E0015).
- **Miembros del tipo contenedor.** Cualifica sus miembros estáticos (`Parser::run(...)`). Un miembro `private` es privado de su propio tipo: el contenedor y el tipo anidado no ven los del otro.
- **Profundidad.** Los tipos anidados pueden declarar tipos anidados (`A.B.C`).
- **Enums con case.** Los casos de un enum `case` anidado quedan a su lado: con `Draw.Shape` existe `Draw.Circle`.
- **Java.** El nombre en la JVM es `Parser$Result`; el código Java escribe `Parser.Result`.

El cuerpo de una interfaz, o de un trait, también puede declarar tipos. Son públicos y se escriben entre los métodos:

```onion
sealed interface Res[T, E] {
  record Ok[T, E](value: T) conforms Res[T, E]
  record Err[T, E](error: E) conforms Res[T, E]
  def isOk(): Boolean = this is Ok
}

val r: Res[Int, String] = new Res.Ok[Int, String](3)
```

<!-- en: de84845990 -->
## Próximos pasos

- [Herencia](inheritance.md) - Extender clases e implementar interfaces
- [Interoperabilidad con Java](java-interop.md) - Trabajar con clases de Java
- [Ejemplos](../examples/oop.md) - Ejemplos orientados a objetos
