<!-- en: d8db6f0429 -->
# Onion untuk Pemrogram Kotlin

Keamanan null, `val` dan `var`, trailing lambda, ekstensi, dan tipe sealed bekerja seperti yang Anda kenal. Halaman ini memuat apa saja yang ditulis berbeda dan apa saja yang tidak ada.

<!-- en: 0cfbef362d -->
## Program yang sama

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
## Penulisan

| Kotlin | Onion |
|---|---|
| `fun add(a: Int, b: Int) = a + b` | `def add(a: Int, b: Int): Int = a + b` |
| `fun f() { ... }` | `def f(): void { ... }` |
| `List<String>`, `Box<Int>(1)` | `List[String]`, `new Box[Int](1)` |
| `Point(1, 2)` | `new Point(1, 2)` |
| `data class Point(val x: Int, val y: Int)` | `record Point(x: Int, y: Int)` |
| `p.x` pada data class | `p.x()` |
| `p.copy(y = 9)` | sama |
| `when (v) { 1 -> a; else -> b }` | `v match { case 1 => a case _ => b }` |
| `when (v) { in 1..9 -> a }` | `v match { case 1..9 => a }` |
| `when (e) { is Joined -> ... }` | `e match { case j: Joined => ... }` |
| `x as Dog`, `x is Dog` | sama. `x as Dog` melempar exception jika nilainya bukan tipe itu |
| `"$name ${a + b}"` | `"#{name} #{a + b}"` |
| `for (x in xs)`, `for ((k, v) in map)` | `foreach x in xs`, `foreach (k, v) in map` |
| `0..9`, `0 until 10` | `0..9`, `0..<10` |
| `listOf(1, 2)`, `mapOf("a" to 1)` | `[1, 2]`, `["a": 1]`. Keduanya dapat diubah |
| `xs.map { it * 2 }` | `xs.map { x -> x * 2 }` |
| `xs.asSequence().map { f(it) }`, `generateSequence(1) { it * 2 }` | `xs.lazy.map { x -> f(x) }`, `Lazy::iterate(1) { n -> n * 2 }` |
| `pairs.map { (a, b) -> a + b }` | sama. Pada map, `m.map { k, v -> ... }` tanpa tanda kurung |
| `val (a, b) = pair` | sama, untuk record, list, dan entri map |
| `a?.b()`, `a ?: b`, `a!!` | sama |
| `class A : B(), C` | `class A extends B conforms C` |
| `companion object { fun of() ... }` | `static def of() ...` di dalam kelas |
| `object Registry { ... }` | Kelas dengan anggota `static`, atau fungsi tingkat atas |
| `throw`, `try`, dan `if` sebagai nilai | sama |
| `x.let { f(it) }` | `x \|> f` |
| `import a.b.C as D` | `import { a.b.C as D }` |

<!-- en: bc9097011f -->
## Ekstensi

Ekstensi untuk satu tipe dikumpulkan dalam satu blok:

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
## Kelas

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

- **Anggota bersifat privat sampai ada `public:`.** Di Kotlin, anggota bersifat publik kecuali Anda menyatakan lain.
- **Kelas bersifat terbuka.** Tulis `final class` untuk menutupnya.
- **Tidak ada properti** dengan `get()` buatan sendiri. Tulis metode; panggilan tanpa argumen boleh menghilangkan tanda kurung.

<!-- en: 7630778d42 -->
## Yang tidak ada

| Kotlin | Gantinya |
|---|---|
| Nama fungsi sebagai nilai, `::describe` | `describe`. Untuk metode sebuah kelas: `String::trim` |
| Coroutine, `suspend` | `Future`, `Concurrent::pool`, atau executor Java |
| `it` | Beri nama parameternya |
| `out T`, `in T` | Generik bersifat invarian: `List[Dog]` bukan `List[Animal]` |
| `by lazy`, delegasi | Field yang Anda isi saat pertama kali dipakai |
| `inline`, `reified` | Berikan `Class[T]`, seperti pada `db.queryAs(User::class, ...)` |
| Multiplatform | Hanya JVM |

<!-- en: 2ccec64056 -->
## Yang tidak dimiliki Kotlin

- **Shape** membaca JSON, log, dan pengaturan menjadi record, serta menyimpan setiap alasan mengapa sesuatu tidak cocok. Lihat [Shape](shapes.md).
- **`main` yang bertipe** memberi skrip opsi-opsinya dan `--help`:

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

- **Satu perintah untuk semuanya:** `onion test`, `onion add`, `onion package`. Tidak ada berkas Gradle.

<!-- en: ea0f8e4519 -->
## Langkah Berikutnya

- [Keamanan Null](null-safety.md) - Di mana aturannya berbeda dari Kotlin
- [Pengujian](testing.md) dan [Debugging](debugging.md)
- [Interoperabilitas Java](java-interop.md)
