# Onion for Kotlin Programmers

Null safety, `val` and `var`, trailing lambdas, extensions and sealed types work as you know them.
This page lists what is spelled differently, and what is missing.

## The same program

<!-- onion-example: run -->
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
<!-- onion-output: stdout -->
```text
ann joined
bob left: no reason
```

## Spelling

| Kotlin | Onion |
|---|---|
| `fun add(a: Int, b: Int) = a + b` | `def add(a: Int, b: Int): Int = a + b` |
| `fun f() { ... }` | `def f(): void { ... }` |
| `List<String>`, `Box<Int>(1)` | `List[String]`, `new Box[Int](1)` |
| `Point(1, 2)` | `new Point(1, 2)` |
| `data class Point(val x: Int, val y: Int)` | `record Point(x: Int, y: Int)` |
| `p.x` on a data class | `p.x()` |
| `p.copy(y = 9)` | the same |
| `when (v) { 1 -> a; else -> b }` | `v match { case 1 => a case _ => b }` |
| `when (v) { in 1..9 -> a }` | `v match { case 1..9 => a }` |
| `when (e) { is Joined -> ... }` | `e match { case j: Joined => ... }` |
| `x as Dog`, `x is Dog` | the same. `x as Dog` throws when it is not one |
| `"$name ${a + b}"` | `"#{name} #{a + b}"` |
| `for (x in xs)`, `for ((k, v) in map)` | `foreach x in xs`, `foreach (k, v) in map` |
| `0..9`, `0 until 10` | `0..9`, `0..<10` |
| `listOf(1, 2)`, `mapOf("a" to 1)` | `[1, 2]`, `["a": 1]`. Both can be changed |
| `xs.map { it * 2 }` | `xs.map { x -> x * 2 }` |
| `xs.asSequence().map { f(it) }`, `generateSequence(1) { it * 2 }` | `xs.lazy.map { x -> f(x) }`, `Lazy::iterate(1) { n -> n * 2 }` |
| `pairs.map { (a, b) -> a + b }` | the same. On a map, `m.map { k, v -> ... }` without the parentheses |
| `val (a, b) = pair` | the same, for records, lists and map entries |
| `a?.b()`, `a ?: b`, `a!!` | the same |
| `class A : B(), C` | `class A extends B conforms C` |
| `companion object { fun of() ... }` | `static def of() ...` in the class |
| `object Registry { ... }` | A class with `static` members, or top-level functions |
| `throw`, `try` and `if` as values | the same |
| `x.let { f(it) }` | `x \|> f` |
| `x.let { it.a + it.b }` | `x \|> { v -> v.a + v.b }` |
| `x?.let { f(it) }` | `x?.let(f)`, or `x?.let { v -> f(v) }` |
| `import a.b.C as D` | `import { a.b.C as D }` |

## Extensions

Extensions of one type stand together in a block:

<!-- onion-example: run -->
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
<!-- onion-output: stdout -->
```text
HELLO!
b
```

## Classes

<!-- onion-example: run -->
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
<!-- onion-output: stdout -->
```text
ann: 30
```

- **Members are private until `public:`.** In Kotlin they are public until you say otherwise.
- **Classes are open.** Write `final class` to close one.
- **There are no properties** with a custom `get()`. Write a method; a call without arguments may
  leave out the parentheses.

## What is missing

| Kotlin | Instead |
|---|---|
| A function's name as a value, `::describe` | `describe`. A class's method: `String::trim`. An object's: `log::add`, `this::add` |
| Coroutines, `suspend` | `Future`, `Concurrent::pool`, or a Java executor |
| `it` | Name the parameter |
| `out T`, `in T` | Generics are invariant: a `List[Dog]` is not a `List[Animal]`. `Option`, `Result`, `Outcome`, `Future`, `Pair` and functions vary: an `Option[Dog]` is an `Option[Animal]` |
| `by lazy`, delegates | A field you fill on first use |
| `inline`, `reified` | Pass a `Class[T]`, as in `db.queryAs(User::class, ...)` |
| Multiplatform | JVM only |

## What Kotlin does not have

- **Shapes** read JSON, logs and settings into records, and keep every reason why something did not
  fit. See [Shapes](shapes.md).
- **A typed `main`** gives a script its flags and `--help`:

<!-- onion-example: compile -->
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

- **One command for everything:** `onion test`, `onion add`, `onion package`. There is no Gradle file.

## Next Steps

- [Null Safety](null-safety.md) - Where the rules differ from Kotlin's
- [Testing](testing.md) and [Debugging](debugging.md)
- [Java Interoperability](java-interop.md)
