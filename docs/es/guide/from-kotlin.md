<!-- en: d8db6f0429 -->
# Onion para programadores de Kotlin

La seguridad ante null, `val` y `var`, las lambdas finales, las extensiones y los tipos sellados funcionan como ya los conoces. Esta página recoge lo que se escribe de otra forma y lo que falta.

<!-- en: 0cfbef362d -->
## El mismo programa

```onion
sealed interface Event {}
record Joined(name: String) conforms Event
record Left(name: String, reason: String?) conforms Event

def describe(e: Event): String = e match {
  case Joined(name) => "#{name} joined"
  case l: Left => "#{l.name()} left: #{l.reason() ?: "no reason"}"
}

val events: List[Event] = [new Joined("ann"), new Left("bob", null)]
foreach e in events { println(describe(e)) }
```
```text
ann joined
bob left: no reason
```

<!-- en: 7d46ae9b62 -->
## Escritura

| Kotlin | Onion |
|---|---|
| `fun add(a: Int, b: Int) = a + b` | `def add(a: Int, b: Int): Int = a + b` |
| `fun f() { ... }` | `def f(): void { ... }` |
| `List<String>`, `Box<Int>(1)` | `List[String]`, `new Box[Int](1)` |
| `Point(1, 2)` | `new Point(1, 2)` |
| `data class Point(val x: Int, val y: Int)` | `record Point(x: Int, y: Int)` |
| `p.x` en una data class | `p.x()` |
| `p.copy(y = 9)` | igual |
| `when (v) { 1 -> a; else -> b }` | `v match { case 1 => a case _ => b }` |
| `when (v) { in 1..9 -> a }` | `v match { case 1..9 => a }` |
| `when (e) { is Joined -> ... }` | `e match { case j: Joined => ... }` |
| `x as Dog`, `x is Dog` | igual. `x as Dog` lanza una excepción cuando no lo es |
| `"$name ${a + b}"` | `"#{name} #{a + b}"` |
| `for (x in xs)`, `for ((k, v) in map)` | `foreach x in xs`, `foreach (k, v) in map` |
| `0..9`, `0 until 10` | `0..9`, `0..<10` |
| `listOf(1, 2)`, `mapOf("a" to 1)` | `[1, 2]`, `["a": 1]`. Ambos se pueden modificar |
| `xs.map { it * 2 }` | `xs.map { x -> x * 2 }` |
| `xs.asSequence().map { f(it) }`, `generateSequence(1) { it * 2 }` | `xs.lazy.map { x -> f(x) }`, `Lazy::iterate(1) { n -> n * 2 }` |
| `pairs.map { (a, b) -> a + b }` | igual. En un mapa, `m.map { k, v -> ... }`, sin los paréntesis |
| `val (a, b) = pair` | igual, para registros, listas y entradas de mapas |
| `a?.b()`, `a ?: b`, `a!!` | igual |
| `class A : B(), C` | `class A extends B conforms C` |
| `companion object { fun of() ... }` | `static def of() ...` en la clase |
| `object Registry { ... }` | Una clase con miembros `static`, o funciones de nivel superior |
| `throw`, `try` e `if` como valores | igual |
| `x.let { f(it) }` | `x \|> f` |
| `import a.b.C as D` | `import { a.b.C as D }` |

<!-- en: bc9097011f -->
## Extensiones

Las extensiones de un tipo van juntas en un bloque:

```onion
extension String {
  def shout(): String = this.toUpperCase() + "!"
}

extension[T] List[T] {
  def second(): T = this[1]
}

println("hello".shout())
println(["a", "b", "c"].second())
```
```text
HELLO!
b
```

<!-- en: faea57f7dd -->
## Clases

```onion
class Account(val owner: String) {
  var balance: Int = 0
public:
  def deposit(amount: Int): void {
    if amount <= 0 { throw new IllegalArgumentException("amount must be positive") }
    balance += amount
  }
  def total(): Int = balance
}

val a = new Account("ann")
a.deposit(30)
println("#{a.owner}: #{a.total()}")
```
```text
ann: 30
```

- **Los miembros son privados hasta `public:`.** En Kotlin son públicos mientras no digas lo contrario.
- **Las clases son abiertas.** Escribe `final class` para cerrar una.
- **No hay propiedades** con un `get()` propio. Escribe un método; una llamada sin argumentos puede omitir los paréntesis.

<!-- en: 7630778d42 -->
## Lo que falta

| Kotlin | En su lugar |
|---|---|
| El nombre de una función como valor, `::describe` | `describe`. El método de una clase: `String::trim` |
| Corrutinas, `suspend` | `Future`, `Concurrent::pool` o un executor de Java |
| `it` | Pon nombre al parámetro |
| `out T`, `in T` | Los genéricos son invariantes: una `List[Dog]` no es una `List[Animal]` |
| `by lazy`, delegados | Un campo que rellenas al usarlo por primera vez |
| `inline`, `reified` | Pasa un `Class[T]`, como en `db.queryAs(User::class, ...)` |
| Multiplataforma | Solo JVM |

<!-- en: 2ccec64056 -->
## Lo que Kotlin no tiene

- **Los Shapes** leen JSON, logs y configuración como registros, y conservan cada motivo por el que algo no encajó. Consulta [Shapes](shapes.md).
- **Un `main` con tipos** da a un script sus opciones y `--help`:

```onion
def main(name: String, times: Int = 1, loud: Boolean = false): void {
  val text = if loud { "HELLO " + name } else { "hello " + name }
  foreach i in 1..times { println(text) }
}
```

```console
$ onion hello.on ann --times 2
hello ann
hello ann
```

- **Un solo comando para todo:** `onion test`, `onion add`, `onion package`. No hay archivo de Gradle.

<!-- en: ea0f8e4519 -->
## Siguientes pasos

- [Seguridad ante null](null-safety.md) - Dónde difieren las reglas de las de Kotlin
- [Pruebas](testing.md) y [Depuración](debugging.md)
- [Interoperabilidad con Java](java-interop.md)
