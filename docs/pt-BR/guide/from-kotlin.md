<!-- en: d8db6f0429 -->
# Onion para quem programa em Kotlin

Segurança contra null, `val` e `var`, lambdas no fim da chamada, extensões e tipos selados funcionam como você já conhece. Esta página lista o que se escreve de outro jeito e o que falta.

<!-- en: 0cfbef362d -->
## O mesmo programa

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
## Escrita

| Kotlin | Onion |
|---|---|
| `fun add(a: Int, b: Int) = a + b` | `def add(a: Int, b: Int): Int = a + b` |
| `fun f() { ... }` | `def f(): void { ... }` |
| `List<String>`, `Box<Int>(1)` | `List[String]`, `new Box[Int](1)` |
| `Point(1, 2)` | `new Point(1, 2)` |
| `data class Point(val x: Int, val y: Int)` | `record Point(x: Int, y: Int)` |
| `p.x` em uma data class | `p.x()` |
| `p.copy(y = 9)` | igual |
| `when (v) { 1 -> a; else -> b }` | `v match { case 1 => a case _ => b }` |
| `when (v) { in 1..9 -> a }` | `v match { case 1..9 => a }` |
| `when (e) { is Joined -> ... }` | `e match { case j: Joined => ... }` |
| `x as Dog`, `x is Dog` | igual. `x as Dog` lança uma exceção quando não é |
| `"$name ${a + b}"` | `"#{name} #{a + b}"` |
| `for (x in xs)`, `for ((k, v) in map)` | `foreach x in xs`, `foreach (k, v) in map` |
| `0..9`, `0 until 10` | `0..9`, `0..<10` |
| `listOf(1, 2)`, `mapOf("a" to 1)` | `[1, 2]`, `["a": 1]`. Os dois podem ser alterados |
| `xs.map { it * 2 }` | `xs.map { x -> x * 2 }` |
| `xs.asSequence().map { f(it) }`, `generateSequence(1) { it * 2 }` | `xs.lazy.map { x -> f(x) }`, `Lazy::iterate(1) { n -> n * 2 }` |
| `pairs.map { (a, b) -> a + b }` | igual. Em um mapa, `m.map { k, v -> ... }`, sem os parênteses |
| `val (a, b) = pair` | igual, para registros, listas e entradas de mapas |
| `a?.b()`, `a ?: b`, `a!!` | igual |
| `class A : B(), C` | `class A extends B conforms C` |
| `companion object { fun of() ... }` | `static def of() ...` na classe |
| `object Registry { ... }` | Uma classe com membros `static`, ou funções de nível superior |
| `throw`, `try` e `if` como valores | igual |
| `x.let { f(it) }` | `x \|> f` |
| `import a.b.C as D` | `import { a.b.C as D }` |

<!-- en: bc9097011f -->
## Extensões

As extensões de um tipo ficam juntas em um bloco:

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

- **Os membros são privados até `public:`.** Em Kotlin são públicos até você dizer o contrário.
- **As classes são abertas.** Escreva `final class` para fechar uma.
- **Não há propriedades** com um `get()` próprio. Escreva um método; uma chamada sem argumentos pode dispensar os parênteses.

<!-- en: 7630778d42 -->
## O que falta

| Kotlin | No lugar |
|---|---|
| O nome de uma função como valor, `::describe` | `describe`. O método de uma classe: `String::trim` |
| Corrotinas, `suspend` | `Future`, `Concurrent::pool` ou um executor Java |
| `it` | Dê nome ao parâmetro |
| `out T`, `in T` | Os genéricos são invariantes: uma `List[Dog]` não é uma `List[Animal]` |
| `by lazy`, delegados | Um campo que você preenche no primeiro uso |
| `inline`, `reified` | Passe um `Class[T]`, como em `db.queryAs(User::class, ...)` |
| Multiplataforma | Só JVM |

<!-- en: 2ccec64056 -->
## O que Kotlin não tem

- **Shapes** leem JSON, logs e configurações como registros e guardam cada motivo de algo não ter encaixado. Veja [Shapes](shapes.md).
- **Um `main` com tipos** dá a um script suas opções e `--help`:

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

- **Um comando para tudo:** `onion test`, `onion add`, `onion package`. Não há arquivo do Gradle.

<!-- en: ea0f8e4519 -->
## Próximos passos

- [Segurança contra null](null-safety.md) - Onde as regras diferem das do Kotlin
- [Testes](testing.md) e [Depuração](debugging.md)
- [Interoperabilidade com Java](java-interop.md)
