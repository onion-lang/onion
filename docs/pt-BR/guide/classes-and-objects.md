<!-- en: 338998e867 -->
# Classes e objetos

Onion é uma linguagem orientada a objetos com suporte completo a classes, herança e interfaces.

<!-- en: fa0ccdd31c -->
## Definição de classes

<!-- en: 1e0ee94abc -->
### Classe básica

Defina uma classe com a palavra-chave `class`:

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
### Criando objetos

Crie objetos com a palavra-chave `new`:

```onion
val person: Person = new Person("Alice", 30)
println(person.greet())  // "Hello, I'm Alice"
```

<!-- en: 4d281c26a9 -->
## Construtores primários

A forma concisa de declarar uma classe: os parâmetros depois do nome formam o construtor primário. Parâmetros `val`/`var` viram campos públicos (imutáveis ou mutáveis) atribuídos automaticamente; parâmetros simples existem só no construtor: os argumentos da superclasse e os inicializadores de campos podem lê-los, os métodos não. Valores padrão e argumentos nomeados funcionam como em qualquer lugar.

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

Coloque `private`, `protected` ou `internal` antes de `val`/`var` para que o campo não seja visto de fora:

```onion
class Session(val user: String, private val key: String, private var hits: Int = 0) {
public:
  def touch(): Int { hits++; return hits }
}

val s = new Session("ann", "k1")
println(s.user)      // s.key is an error (E0014)
```

Uma classe com construtor primário ainda pode declarar mais construtores com `def this`, e cada um **delega ao primário** com `: this(...)`. Veja [Construtores](#constructors) abaixo.

<!-- en: 6d56162552 -->
## Campos

<!-- en: 17cac7b0ec -->
### Campos de instância

Declare campos de instância com `val` (imutável) ou `var` (mutável) e acesse-os com `this.field`:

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
### Modificadores de acesso

Os membros são **privados por padrão**. Use `public:` para marcar os públicos:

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

Um membro `internal` só é visível no seu módulo, seja qual for a seção em que está escrito:

```onion
module app.core
class Cache {
  internal var hits: Int                  // any class of app.core reads and writes it
public:
  def this { hits = 0 }
  internal def reset(): void { hits = 0 } // not callable from another module: E0013
}
```

- Ele é compilado como membro privado do pacote, então o código Java do mesmo pacote também pode usá-lo.
- Uma `internal class` só pode ser nomeada no seu módulo (fora dele, E0015).
- Um membro ou uma classe Java sem modificador de acesso segue a mesma regra: pode ser usado pelo módulo que tem o nome do pacote.

<!-- en: 2e56c3dcde -->
### Membros estáticos

Membros estáticos pertencem à classe, não às instâncias:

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
## Construtores

Onion segue o modelo de construtor primário e secundários do Scala e do Kotlin.

- O **construtor primário** é a lista de parâmetros depois do nome da classe, junto com os argumentos da cláusula `extends`. É ali que o construtor da superclasse é chamado e que cada parâmetro `val`/`var` é guardado no seu campo.
- Um **construtor secundário** é um `def this(...)` no corpo da classe. Em uma classe com construtor primário, todo secundário delega a ele com `: this(...)`, diretamente ou por meio de outro secundário. Essa regra garante que um campo `val` do primário nunca seja visto sem inicialização e que a superclasse seja sempre construída como diz a cláusula `extends`.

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

Qualquer outro `def this` com parâmetros em uma classe com construtor primário é um erro (`E0087`).

<!-- en: 8b3a6bfaf1 -->
### Código executado na construção

Um `def this { ... }` sem parâmetros, ao lado de um construtor primário, é executado a cada `new`:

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

- Ele é executado depois que os parâmetros são guardados e os inicializadores dos campos são executados.
- Ele lê todos os parâmetros do construtor primário. Atribuir ao nome de um parâmetro `val`/`var` altera o campo.
- Uma classe tem no máximo um. `throws` vem antes do corpo, como em um método.
- `def this : this(0) { }`, que delega, continua sendo um construtor comum.

<!-- en: 71a1f4e000 -->
### Argumentos da superclasse

Os argumentos do construtor da superclasse são escritos na cláusula `extends`, e só ali. Um construtor secundário os fornece delegando ao primário:

```onion
class Animal(val name: String)

class Dog(name: String, val breed: String) extends Animal(name) {
public:
  def this(name: String) : this(name, "mixed") { }
}
```

Uma classe sem lista de parâmetros, mas com argumentos em `extends`, tem um construtor primário sem argumentos que os repassa, como em Kotlin e Scala:

```onion
class Rex extends Animal("Rex") { }      // new Rex().name == "Rex"
```

<!-- en: a237939e50 -->
### Classes sem construtor primário

Uma classe que não declara lista de parâmetros nem argumentos em `extends` não tem construtor primário. Seus construtores `def this` chamam implicitamente o construtor sem argumentos da superclasse e podem delegar uns aos outros:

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

Uma classe assim não pode passar argumentos à superclasse; escreva um construtor primário quando ela precisar disso. (Uma forma antiga, `def this(x) : (x) { }`, servia para isso e não existe mais; se o compilador a encontra, aponta a cláusula `extends`.)

<!-- en: 6c16e968b3 -->
### Inicializadores de campos

Os inicializadores de campos são executados depois que o construtor primário guarda seus parâmetros. Eles podem ler todos os parâmetros do primário, com ou sem `val`/`var`:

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

Eles são executados uma vez, no primário, seja qual for o construtor usado por `new`. Um parâmetro simples (sem `val`/`var`) continua não sendo um campo:

- Um método ou um inicializador `static` que o lê é um erro (`E0002`). Declare-o `val` ou `var` para usá-lo ali.
- Em um inicializador, ele tem prioridade sobre um campo de mesmo nome.
- Uma lambda em um inicializador mantém o valor dele depois que o construtor termina.

O tipo de um campo pode ser omitido quando o valor o nomeia: `new T(...)`, um literal ou `(e as T)`:

```onion
class Cache {
  val lock = new java.util.concurrent.locks.ReentrantLock()
  val seen = new java.util.HashSet[String]()
  var hits = 0
}
```

- Qualquer outro valor, como uma chamada ou um literal de lista, precisa do tipo: `val history: List[Int] = []`.
- `new T(...)` dá exatamente `T`. Escreva o tipo para manter um mais amplo: `val seen: Set[String] = ...`.

<!-- en: bde9a8f719 -->
### Exceções verificadas

Um construtor declara as exceções verificadas que lança como um método, com `throws` antes do corpo. Onion não as verifica; quem chama a partir de Java precisa capturá-las ou declará-las.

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
### O que os argumentos de um construtor não podem fazer

O objeto ainda não existe enquanto os argumentos da delegação são avaliados, então nem `this` nem um campo podem ser lidos dentro de `: this(...)` ou `extends B(...)` (`E0090`); passe um parâmetro ou uma constante. Uma closure nessa posição é válida: ela captura `this` e é executada mais tarde. Dois construtores que delegam um ao outro em ciclo são rejeitados (`E0088`), em vez de estourar a pilha no `new`. Registros e enums têm seu construtor canônico e não podem declarar outro (`E0089`).

Um registro pode verificar seus componentes em um `def this` sem parâmetros:

```onion
record Interval(lo: Int, hi: Int) {
public:
  def this {
    if lo > hi { throw new IllegalArgumentException("lo > hi") }
  }
}
```

- Ele é executado em toda construção, inclusive em `copy`, antes de os componentes serem guardados.
- Ele vê os componentes como variáveis. Atribuir a um deles muda o que é guardado.
- Ele não pode conter `return`, e um registro tem no máximo um (`E0089`).

O construtor primário é sempre público. Uma classe que quer um construtor privado (o padrão de método de fábrica) não declara um primário e usa `def this` na seção padrão (privada).

<!-- en: f10f482f08 -->
## Métodos

<!-- en: 8464c07e21 -->
### Métodos de instância

Métodos que trabalham com os dados da instância:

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

Vários métodos com o mesmo nome e parâmetros diferentes:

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
### Métodos de acesso (getters e setters)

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
## A referência `this`

Refira-se à instância atual com `this`:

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

`this` só está disponível em contextos de instância; métodos e campos estáticos não podem usá-lo.

Onion aceitava `self` como outra grafia de `this`. Ela foi retirada: `self` agora é o erro E0117, e `onion migrate` a reescreve (veja o [guia de migração](../migration/pre-1.0.md)).

<!-- en: 4610565bc0 -->
## Registros

Registros são classes de dados imutáveis e concisas, com `equals`, `hashCode`, `toString` e `copy` gerados:

```onion
record Point(x: Int, y: Int)

val p = new Point(1, 2)
p.x()                       // component access (methods)
p.copy(y = 9)               // partial copy with named arguments
p.copy()                    // full clone
p.copy(5, 6)                // positional copy
```

Registros funcionam com `match` quando combinados com interfaces sealed e aceitam parâmetros de tipo:

```onion
record Pair[A, B](first: A, second: B)

val p = new Pair[String, Integer]("gen", 9)
val (s, n) = p                 // destructuring declaration
p.copy(second = 42)            // named-argument copy
```

Um registro também pode ter um corpo `{ ... }` com métodos (de instância, fábricas estáticas, auxiliares privados e operadores), como uma classe ou um enum. Os métodos enxergam os métodos de acesso gerados para os componentes:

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

O corpo também pode declarar campos. Um `static val` é uma constante do tipo do registro; um campo de instância é calculado a partir dos componentes quando o registro é construído:

```onion
record Circle(radius: Double) {
  val squared: Double = radius * radius      // private: before the first section
public:
  static val UNIT: Circle = new Circle(1.0)
  def area(): Double = squared * 3.14
}

println(Circle::UNIT.area())   // 3.14
```

Só os componentes participam de `==`, `toString`, `copy` e dos padrões.

Um corpo não pode redefinir o método de acesso de um componente: `def num(): Int` em `Fraction` é E0010. Mude o nome do método; uma sobrecarga com parâmetros, como `num(scale: Int)`, é válida.

<!-- en: 244abc2729 -->
## Classes genéricas

Classes podem ter parâmetros de tipo entre `[]`. Um parâmetro fica disponível em todo o corpo como um tipo comum:

```onion
class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}
```

Um construtor infere seus argumentos de tipo, então `new Box(...)` não precisa de `[T]` (o “diamante”). Eles são inferidos do tipo esperado, quando há um, e caso contrário dos argumentos do construtor, como em uma chamada de método genérico. Argumentos de tipo explícitos continuam valendo, e todas as formas são equivalentes:

```onion
val b: Box[String] = new Box("x")           // T inferred from the expected type
val n: Box[Integer] = new Box(9)            // T inferred as Integer
val b2: Box[String] = new Box[String]("y")  // explicit — same result
val b3 = new Box("z")                       // T inferred from the argument
```

Argumentos de tipos diferentes convergem para o tipo que compartilham, tanto em uma função quanto em um construtor:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

def pick[T](a: T, b: T): T = a

val shape: Shape = pick(new Circle(1), new Square(2))   // T is Shape
val n: Double = pick(1, 2.5)                            // T is Double
// pick("a", 1)                                         // ERROR E0000: nothing in common
```

- Um literal de lista ou de mapa se adapta aos outros argumentos: um `Shape` ao lado de `[new Square(2)]` o torna uma `List[Shape]`.
- Uma lista em uma variável mantém seu tipo, então o outro argumento precisa se encaixar nela.

Uma lambda também conta, quando declara os tipos dos seus parâmetros:

```onion
class Loader[K, V](val load: K -> V) {}
val lengths = new Loader((k: String) -> k.length())     // Loader[String, Int]
```

A inferência por argumentos exige que algum argumento determine cada parâmetro de tipo. Quando nada os determina, o genérico sem argumentos é rejeitado; forneça um tipo esperado ou argumentos de tipo explícitos:

```onion
class Empty[T] { public: def this {} }

// val bad = new Empty()    // ERROR E0066: raw generic type Empty — nothing to
                            // infer T from; write `new Empty[String]()` or
                            // annotate the target
```

Argumentos de tipo são invariantes (`Box[Dog]` não é um `Box[Animal]`); veja [Variáveis e tipos](variables-and-types.md#generic-types-java-generics).

<!-- en: 1976b78634 -->
## Sobrecarga de operadores

Operadores binários chamam métodos com nomes convencionados no operando esquerdo (como em Kotlin): `a + b` chama `a.plus(b)`, e da mesma forma `-` → `minus`, `*` → `times`, `/` → `div`, `%` → `rem`. A atribuição composta (`a += b`) usa o mesmo método. `+` continua sendo concatenação sempre que há uma `String`, e operandos numéricos mantêm a aritmética primitiva.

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

O `-a` unário chama `a.negate()`.

<!-- en: 9c2499c1cf -->
### Dinheiro e números grandes

`BigDecimal` e `BigInteger` têm esses operadores sem precisar importá-los:

```onion
import { java.math.BigDecimal }

val price = new BigDecimal("19.99")
var total = price * 3 + new BigDecimal("4.50")   // 64.47, exactly
total -= new BigDecimal("0.47")
println(-total / 7)                              // -9.142857142857142857142857142857143
```

- O outro operando é do mesmo tipo, um `Int` ou um `Long`. Um `Double` é E0001: ele não é exato.
- `/` em um `BigDecimal` mantém 34 dígitos significativos e arredonda os empates para o par. Para escolher, chame `a.divide(b, 2, RoundingMode::HALF_UP)`.
- `==` compara também a escala, como `equals`: `1.0` não é `1.00`. Use `a.compareTo(b) == 0`.

<!-- en: 60d92cf7d1 -->
## Enums

Enums são compilados como enums comuns da JVM. As constantes têm `name()` / `ordinal()`; `values()` e `valueOf(String)` funcionam como em Java. Com parâmetros no estilo dos registros, o enum carrega dados: cada parâmetro vira um campo final com método de acesso, e as constantes passam argumentos ao construtor.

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

Enums podem declarar métodos em seções de acesso depois da lista de constantes: os de instância enxergam os dados da constante, e os estáticos enxergam `values()`. Um `static val` também funciona ali e é definido depois das constantes:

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
### Tipos de dados algébricos (casos com `case`)

Quando os casos usam a palavra-chave `case`, cada um pode ter seus **próprios** campos. O enum se torna uma soma de produtos completa, então um tipo de dados algébrico não precisa mais de uma `sealed interface` e de vários `record` escritos à mão:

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

Cada caso com dados (`case Circle(radius: Double)`) tem campos tipados com métodos de acesso; um caso único (`case Origin`) não tem campos e é usado como `new Origin()`. O enum é convertido em uma `sealed interface` com um `record` por caso, então a verificação de exaustividade (`E0042`) e o `match` já vêm incluídos.

Um caso também pode ser escrito com o nome do seu enum: `new Shape.Circle(2.0)`, `case Shape.Circle(r) =>`. Os dois nomes indicam a mesma classe.

Um enum com `case` é uma hierarquia selada e não um `java.lang.Enum`, por isso não tem `values()`/`valueOf()`/`ordinal()`; use a forma de constantes acima quando precisar deles.

Por ser uma hierarquia selada, um enum com `case` aceita parâmetros de tipo, o que permite expressar tipos como `Option`:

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

Os parâmetros passam para a interface gerada e para o registro de cada caso, e um padrão de tipo recupera o argumento de tipo do valor comparado: ao extrair `Some` de um `Opt[String]`, obtém-se `Some[String]`, então `s.value()` é uma `String` e não um simples `T`. A forma de constantes não aceita parâmetros de tipo: ela é compilada como `java.lang.Enum`, que a JVM não permite que seja genérico.

<!-- en: 19cedbd737 -->
### Um caso que precisa das próprias cláusulas

Uma linha `case` não aceita corpo nem cláusulas `derive!` ou `from`. Quando um caso precisa de um método, de um predicado verificado na compilação, de uma codificação JSON própria ou de um analisador com expressão regular, declare ao lado do enum um `record` ligado a ele por `conforms` e retire o `case`:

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

O registro entra no conjunto selado do enum, então `match` ainda precisa listá-lo. Para um enum genérico, repita os parâmetros de tipo dos dois lados: `record Some[T](value: T) conforms Opt[T]`.

<!-- en: 3bf4439c99 -->
## Tipos aninhados

O corpo de uma classe, de um registro ou de um enum pode declarar tipos: `class`, `record`, `interface` ou `enum`.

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

- **Nome.** Dentro do tipo que o contém, use o nome simples (`Result`). Fora dele, qualifique-o (`Parser.Result`).
- **Sem instância externa.** Um tipo aninhado é como uma classe aninhada `static` do Java. Ele não enxerga os campos nem os parâmetros de tipo do tipo que o contém.
- **Acesso.** A seção decide. Um tipo aninhado em uma seção `private:`, ou antes da primeira seção, só pode ser nomeado dentro do tipo mais externo que o contém (senão, E0015).
- **Membros do tipo externo.** Qualifique os membros estáticos dele (`Parser::run(...)`). Um membro `private` é privado do seu próprio tipo: o tipo externo e o aninhado não enxergam os membros privados um do outro.
- **Profundidade.** Tipos aninhados podem declarar tipos aninhados (`A.B.C`).
- **Enums com case.** Os casos de um enum `case` aninhado ficam ao lado dele: com `Draw.Shape`, existe `Draw.Circle`.
- **Java.** O nome na JVM é `Parser$Result`; o código Java escreve `Parser.Result`.

O corpo de uma interface, ou de um trait, também pode declarar tipos. Eles são públicos e ficam entre os métodos:

```onion
sealed interface Res[T, E] {
  record Ok[T, E](value: T) conforms Res[T, E]
  record Err[T, E](error: E) conforms Res[T, E]
  def isOk(): Boolean = this is Ok
}

val r: Res[Int, String] = new Res.Ok[Int, String](3)
```

<!-- en: de84845990 -->
## Próximos passos

- [Herança](inheritance.md) - Estender classes e implementar interfaces
- [Interoperabilidade com Java](java-interop.md) - Como trabalhar com classes Java
- [Exemplos](../examples/oop.md) - Exemplos orientados a objetos
