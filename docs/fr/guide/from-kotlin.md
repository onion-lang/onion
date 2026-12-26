<!-- en: d8db6f0429 -->
# Onion pour les programmeurs Kotlin

La sûreté face à null, `val` et `var`, les lambdas en fin d'appel, les extensions et les types scellés fonctionnent comme vous en avez l'habitude. Cette page présente ce qui s'écrit autrement et ce qui manque.

<!-- en: 0cfbef362d -->
## Le même programme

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
## Écriture

| Kotlin | Onion |
|---|---|
| `fun add(a: Int, b: Int) = a + b` | `def add(a: Int, b: Int): Int = a + b` |
| `fun f() { ... }` | `def f(): void { ... }` |
| `List<String>`, `Box<Int>(1)` | `List[String]`, `new Box[Int](1)` |
| `Point(1, 2)` | `new Point(1, 2)` |
| `data class Point(val x: Int, val y: Int)` | `record Point(x: Int, y: Int)` |
| `p.x` sur une data class | `p.x()` |
| `p.copy(y = 9)` | pareil |
| `when (v) { 1 -> a; else -> b }` | `v match { case 1 => a case _ => b }` |
| `when (v) { in 1..9 -> a }` | `v match { case 1..9 => a }` |
| `when (e) { is Joined -> ... }` | `e match { case j: Joined => ... }` |
| `x as Dog`, `x is Dog` | pareil. `x as Dog` lève une exception quand ce n'en est pas un |
| `"$name ${a + b}"` | `"#{name} #{a + b}"` |
| `for (x in xs)`, `for ((k, v) in map)` | `foreach x in xs`, `foreach (k, v) in map` |
| `0..9`, `0 until 10` | `0..9`, `0..<10` |
| `listOf(1, 2)`, `mapOf("a" to 1)` | `[1, 2]`, `["a": 1]`. Les deux sont modifiables |
| `xs.map { it * 2 }` | `xs.map { x -> x * 2 }` |
| `xs.asSequence().map { f(it) }`, `generateSequence(1) { it * 2 }` | `xs.lazy.map { x -> f(x) }`, `Lazy::iterate(1) { n -> n * 2 }` |
| `pairs.map { (a, b) -> a + b }` | identique. Sur une map, `m.map { k, v -> ... }`, sans les parenthèses |
| `val (a, b) = pair` | pareil, pour les enregistrements, les listes et les entrées de table |
| `a?.b()`, `a ?: b`, `a!!` | pareil |
| `class A : B(), C` | `class A extends B conforms C` |
| `companion object { fun of() ... }` | `static def of() ...` dans la classe |
| `object Registry { ... }` | Une classe avec des membres `static`, ou des fonctions de premier niveau |
| `throw`, `try` et `if` comme valeurs | pareil |
| `x.let { f(it) }` | `x \|> f` |
| `import a.b.C as D` | `import { a.b.C as D }` |

<!-- en: bc9097011f -->
## Extensions

Les extensions d'un même type sont réunies dans un bloc :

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
## Classes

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

- **Les membres sont privés jusqu'à `public:`.** En Kotlin, ils sont publics sauf indication contraire.
- **Les classes sont ouvertes.** Écrivez `final class` pour en fermer une.
- **Il n'y a pas de propriétés** avec un `get()` personnalisé. Écrivez une méthode ; un appel sans argument peut se passer de parenthèses.

<!-- en: 7630778d42 -->
## Ce qui manque

| Kotlin | À la place |
|---|---|
| Le nom d'une fonction comme valeur, `::describe` | `describe`. La méthode d'une classe : `String::trim` |
| Les coroutines, `suspend` | `Future`, `Concurrent::pool` ou un executor Java |
| `it` | Donnez un nom au paramètre |
| `out T`, `in T` | Les génériques sont invariants : une `List[Dog]` n'est pas une `List[Animal]` |
| `by lazy`, les délégués | Un champ rempli à la première utilisation |
| `inline`, `reified` | Passez un `Class[T]`, comme dans `db.queryAs(User::class, ...)` |
| Multiplateforme | JVM uniquement |

<!-- en: 2ccec64056 -->
## Ce que Kotlin n'a pas

- **Les Shapes** lisent du JSON, des journaux et des réglages dans des enregistrements, et gardent chaque raison pour laquelle quelque chose ne convenait pas. Voir [Shapes](shapes.md).
- **Un `main` typé** donne à un script ses options et `--help` :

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

- **Une seule commande pour tout :** `onion test`, `onion add`, `onion package`. Il n'y a pas de fichier Gradle.

<!-- en: ea0f8e4519 -->
## Étapes suivantes

- [Sûreté face à null](null-safety.md) - Où les règles diffèrent de celles de Kotlin
- [Tests](testing.md) et [Débogage](debugging.md)
- [Interopérabilité avec Java](java-interop.md)
