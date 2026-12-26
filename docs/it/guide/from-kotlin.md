<!-- en: d8db6f0429 -->
# Onion per chi programma in Kotlin

Sicurezza rispetto a null, `val` e `var`, lambda finali, estensioni e tipi sealed funzionano come li conosci. Questa pagina elenca che cosa si scrive in modo diverso e che cosa manca.

<!-- en: 0cfbef362d -->
## Lo stesso programma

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
## Come si scrive

| Kotlin | Onion |
|---|---|
| `fun add(a: Int, b: Int) = a + b` | `def add(a: Int, b: Int): Int = a + b` |
| `fun f() { ... }` | `def f(): void { ... }` |
| `List<String>`, `Box<Int>(1)` | `List[String]`, `new Box[Int](1)` |
| `Point(1, 2)` | `new Point(1, 2)` |
| `data class Point(val x: Int, val y: Int)` | `record Point(x: Int, y: Int)` |
| `p.x` su una data class | `p.x()` |
| `p.copy(y = 9)` | lo stesso |
| `when (v) { 1 -> a; else -> b }` | `v match { case 1 => a case _ => b }` |
| `when (v) { in 1..9 -> a }` | `v match { case 1..9 => a }` |
| `when (e) { is Joined -> ... }` | `e match { case j: Joined => ... }` |
| `x as Dog`, `x is Dog` | lo stesso. `x as Dog` lancia un'eccezione quando non lo è |
| `"$name ${a + b}"` | `"#{name} #{a + b}"` |
| `for (x in xs)`, `for ((k, v) in map)` | `foreach x in xs`, `foreach (k, v) in map` |
| `0..9`, `0 until 10` | `0..9`, `0..<10` |
| `listOf(1, 2)`, `mapOf("a" to 1)` | `[1, 2]`, `["a": 1]`. Entrambe si possono modificare |
| `xs.map { it * 2 }` | `xs.map { x -> x * 2 }` |
| `xs.asSequence().map { f(it) }`, `generateSequence(1) { it * 2 }` | `xs.lazy.map { x -> f(x) }`, `Lazy::iterate(1) { n -> n * 2 }` |
| `pairs.map { (a, b) -> a + b }` | lo stesso. Su una mappa, `m.map { k, v -> ... }` senza le parentesi |
| `val (a, b) = pair` | lo stesso, per record, liste e voci di una mappa |
| `a?.b()`, `a ?: b`, `a!!` | lo stesso |
| `class A : B(), C` | `class A extends B conforms C` |
| `companion object { fun of() ... }` | `static def of() ...` nella classe |
| `object Registry { ... }` | Una classe con membri `static`, o funzioni di primo livello |
| `throw`, `try` e `if` come valori | lo stesso |
| `x.let { f(it) }` | `x \|> f` |
| `import a.b.C as D` | `import { a.b.C as D }` |

<!-- en: bc9097011f -->
## Estensioni

Le estensioni di uno stesso tipo stanno insieme in un blocco:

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
## Classi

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

- **I membri sono privati fino a `public:`.** In Kotlin sono pubblici finché non dici altrimenti.
- **Le classi sono aperte.** Scrivi `final class` per chiuderne una.
- **Non ci sono proprietà** con un `get()` personalizzato. Scrivi un metodo; una chiamata senza argomenti può omettere le parentesi.

<!-- en: 7630778d42 -->
## Che cosa manca

| Kotlin | Al suo posto |
|---|---|
| Il nome di una funzione come valore, `::describe` | `describe`. Il metodo di una classe: `String::trim` |
| Coroutine, `suspend` | `Future`, `Concurrent::pool` o un executor di Java |
| `it` | Dai un nome al parametro |
| `out T`, `in T` | I generici sono invarianti: una `List[Dog]` non è una `List[Animal]` |
| `by lazy`, delegati | Un campo che riempi al primo uso |
| `inline`, `reified` | Passa una `Class[T]`, come in `db.queryAs(User::class, ...)` |
| Multiplatform | Solo JVM |

<!-- en: 2ccec64056 -->
## Che cosa Kotlin non ha

- **Gli shape** leggono JSON, log e impostazioni in record, e conservano ogni motivo per cui qualcosa non corrispondeva. Vedi [Shape](shapes.md).
- **Un `main` con i tipi** dà a uno script le sue opzioni e `--help`:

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

- **Un solo comando per tutto:** `onion test`, `onion add`, `onion package`. Non c'è nessun file Gradle.

<!-- en: ea0f8e4519 -->
## Passi successivi

- [Sicurezza rispetto a null](null-safety.md) - Dove le regole sono diverse da quelle di Kotlin
- [Test](testing.md) e [Debug](debugging.md)
- [Interoperabilità con Java](java-interop.md)
