<!-- en: d8db6f0429 -->
# Kotlin Programcıları İçin Onion

Null güvenliği, `val` ve `var`, sondaki lambda'lar, uzantılar ve kapalı tipler bildiğiniz gibi çalışır. Bu sayfa, farklı yazılanları ve eksik olanları listeler.

<!-- en: 0cfbef362d -->
## Aynı program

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
## Yazım

| Kotlin | Onion |
|---|---|
| `fun add(a: Int, b: Int) = a + b` | `def add(a: Int, b: Int): Int = a + b` |
| `fun f() { ... }` | `def f(): void { ... }` |
| `List<String>`, `Box<Int>(1)` | `List[String]`, `new Box[Int](1)` |
| `Point(1, 2)` | `new Point(1, 2)` |
| `data class Point(val x: Int, val y: Int)` | `record Point(x: Int, y: Int)` |
| bir data class üzerinde `p.x` | `p.x()` |
| `p.copy(y = 9)` | aynısı |
| `when (v) { 1 -> a; else -> b }` | `v match { case 1 => a case _ => b }` |
| `when (v) { in 1..9 -> a }` | `v match { case 1..9 => a }` |
| `when (e) { is Joined -> ... }` | `e match { case j: Joined => ... }` |
| `x as Dog`, `x is Dog` | aynısı. `x as Dog`, değer o tipten değilse istisna fırlatır |
| `"$name ${a + b}"` | `"#{name} #{a + b}"` |
| `for (x in xs)`, `for ((k, v) in map)` | `foreach x in xs`, `foreach (k, v) in map` |
| `0..9`, `0 until 10` | `0..9`, `0..<10` |
| `listOf(1, 2)`, `mapOf("a" to 1)` | `[1, 2]`, `["a": 1]`. İkisi de değiştirilebilir |
| `xs.map { it * 2 }` | `xs.map { x -> x * 2 }` |
| `xs.asSequence().map { f(it) }`, `generateSequence(1) { it * 2 }` | `xs.lazy.map { x -> f(x) }`, `Lazy::iterate(1) { n -> n * 2 }` |
| `pairs.map { (a, b) -> a + b }` | aynısı. Bir map'te parantezsiz olarak `m.map { k, v -> ... }` |
| `val (a, b) = pair` | aynısı; record'lar, listeler ve map girdileri için |
| `a?.b()`, `a ?: b`, `a!!` | aynısı |
| `class A : B(), C` | `class A extends B conforms C` |
| `companion object { fun of() ... }` | sınıfın içinde `static def of() ...` |
| `object Registry { ... }` | `static` üyeleri olan bir sınıf veya üst düzey fonksiyonlar |
| değer olarak `throw`, `try` ve `if` | aynısı |
| `x.let { f(it) }` | `x \|> f` |
| `import a.b.C as D` | `import { a.b.C as D }` |

<!-- en: bc9097011f -->
## Uzantılar

Bir tipin uzantıları tek bir blokta bir arada durur:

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
## Sınıflar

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

- **Üyeler `public:` görülene kadar özeldir.** Kotlin'de ise siz aksini söyleyene kadar herkese açıktır.
- **Sınıflar açıktır.** Bir sınıfı kapatmak için `final class` yazın.
- Özel bir `get()` içeren **property'ler yoktur**. Bir metot yazın; argümansız bir çağrıda parantezler yazılmayabilir.

<!-- en: 7630778d42 -->
## Eksik olanlar

| Kotlin | Yerine |
|---|---|
| Bir fonksiyonun adını değer olarak kullanma, `::describe` | `describe`. Bir sınıfın metodu için: `String::trim` |
| Eşyordamlar (coroutine), `suspend` | `Future`, `Concurrent::pool` veya bir Java executor'ı |
| `it` | Parametreye ad verin |
| `out T`, `in T` | Jenerikler değişmezdir (invariant): `List[Dog]`, `List[Animal]` değildir |
| `by lazy`, delegate'ler | İlk kullanımda doldurduğunuz bir alan |
| `inline`, `reified` | Bir `Class[T]` geçirin, örneğin `db.queryAs(User::class, ...)` |
| Multiplatform | Yalnızca JVM |

<!-- en: 2ccec64056 -->
## Kotlin'de olmayanlar

- **Shape'ler** JSON'u, günlükleri ve ayarları record'lara okur ve uymayan her şeyin nedenini saklar. Bkz. [Shape'ler](shapes.md).
- **Tipleri yazılmış bir `main`**, betiğe seçeneklerini ve `--help` desteğini verir:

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

- **Her şey için tek komut:** `onion test`, `onion add`, `onion package`. Gradle dosyası yoktur.

<!-- en: ea0f8e4519 -->
## Sonraki Adımlar

- [Null Güvenliği](null-safety.md) - Kuralların Kotlin'dekilerden ayrıldığı yerler
- [Test](testing.md) ve [Hata Ayıklama](debugging.md)
- [Java ile Birlikte Çalışma](java-interop.md)
