<!-- en: d8db6f0429 -->
# Onion für Kotlin-Entwickler

Null-Sicherheit, `val` und `var`, nachgestellte Lambdas, Erweiterungen und versiegelte Typen funktionieren, wie Sie es kennen. Diese Seite zeigt, was man anders schreibt und was fehlt.

<!-- en: 0cfbef362d -->
## Dasselbe Programm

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
## Schreibweise

| Kotlin | Onion |
|---|---|
| `fun add(a: Int, b: Int) = a + b` | `def add(a: Int, b: Int): Int = a + b` |
| `fun f() { ... }` | `def f(): void { ... }` |
| `List<String>`, `Box<Int>(1)` | `List[String]`, `new Box[Int](1)` |
| `Point(1, 2)` | `new Point(1, 2)` |
| `data class Point(val x: Int, val y: Int)` | `record Point(x: Int, y: Int)` |
| `p.x` bei einer Data Class | `p.x()` |
| `p.copy(y = 9)` | genauso |
| `when (v) { 1 -> a; else -> b }` | `v match { case 1 => a case _ => b }` |
| `when (v) { in 1..9 -> a }` | `v match { case 1..9 => a }` |
| `when (e) { is Joined -> ... }` | `e match { case j: Joined => ... }` |
| `x as Dog`, `x is Dog` | genauso. `x as Dog` wirft eine Ausnahme, wenn es keiner ist |
| `"$name ${a + b}"` | `"#{name} #{a + b}"` |
| `for (x in xs)`, `for ((k, v) in map)` | `foreach x in xs`, `foreach (k, v) in map` |
| `0..9`, `0 until 10` | `0..9`, `0..<10` |
| `listOf(1, 2)`, `mapOf("a" to 1)` | `[1, 2]`, `["a": 1]`. Beide sind veränderbar |
| `xs.map { it * 2 }` | `xs.map { x -> x * 2 }` |
| `xs.asSequence().map { f(it) }`, `generateSequence(1) { it * 2 }` | `xs.lazy.map { x -> f(x) }`, `Lazy::iterate(1) { n -> n * 2 }` |
| `pairs.map { (a, b) -> a + b }` | genauso. Bei einer Map `m.map { k, v -> ... }`, ohne die Klammern |
| `val (a, b) = pair` | genauso, für Records, Listen und Map-Einträge |
| `a?.b()`, `a ?: b`, `a!!` | genauso |
| `class A : B(), C` | `class A extends B conforms C` |
| `companion object { fun of() ... }` | `static def of() ...` in der Klasse |
| `object Registry { ... }` | Eine Klasse mit `static`-Mitgliedern oder Funktionen auf oberster Ebene |
| `throw`, `try` und `if` als Werte | genauso |
| `x.let { f(it) }` | `x \|> f` |
| `import a.b.C as D` | `import { a.b.C as D }` |

<!-- en: bc9097011f -->
## Erweiterungen

Die Erweiterungen eines Typs stehen zusammen in einem Block:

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
## Klassen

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

- **Mitglieder sind privat, bis `public:` kommt.** In Kotlin sind sie öffentlich, solange Sie nichts anderes sagen.
- **Klassen sind offen.** Mit `final class` schließen Sie eine.
- **Es gibt keine Properties** mit eigenem `get()`. Schreiben Sie eine Methode; ein Aufruf ohne Argumente kommt ohne Klammern aus.

<!-- en: 7630778d42 -->
## Was fehlt

| Kotlin | Stattdessen |
|---|---|
| Der Name einer Funktion als Wert, `::describe` | `describe`. Die Methode einer Klasse: `String::trim` |
| Coroutinen, `suspend` | `Future`, `Concurrent::pool` oder ein Java-Executor |
| `it` | Geben Sie dem Parameter einen Namen |
| `out T`, `in T` | Generics sind invariant: Eine `List[Dog]` ist keine `List[Animal]` |
| `by lazy`, Delegates | Ein Feld, das Sie bei der ersten Verwendung füllen |
| `inline`, `reified` | Übergeben Sie eine `Class[T]`, wie in `db.queryAs(User::class, ...)` |
| Multiplattform | Nur JVM |

<!-- en: 2ccec64056 -->
## Was Kotlin nicht hat

- **Shapes** lesen JSON, Logs und Einstellungen in Records und bewahren jeden Grund auf, warum etwas nicht passte. Siehe [Shapes](shapes.md).
- **Ein typisiertes `main`** gibt einem Skript seine Optionen und `--help`:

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

- **Ein Befehl für alles:** `onion test`, `onion add`, `onion package`. Eine Gradle-Datei gibt es nicht.

<!-- en: ea0f8e4519 -->
## Nächste Schritte

- [Null-Sicherheit](null-safety.md) - Wo die Regeln von denen in Kotlin abweichen
- [Testen](testing.md) und [Debuggen](debugging.md)
- [Zusammenspiel mit Java](java-interop.md)
