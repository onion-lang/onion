<!-- en: ab924c8e2d -->
# Onion untuk Pemrogram Java

Onion dikompilasi menjadi berkas class yang sama seperti Java dan memanggil pustaka Java secara langsung. Halaman ini memuat apa saja yang ditulis berbeda dan apa saja yang akan mengejutkan Anda.

<!-- en: 8fb0c7f463 -->
## Program yang sama

```onion
record Order(customer: String, amount: Int)

def totals(orders: List[Order]): Map[String, Int] {
  val result: Map[String, Int] = [:]
  foreach o in orders {
    result[o.customer()] = result.getOrDefault(o.customer(), 0) + o.amount()
  }
  return result
}

val orders = [new Order("ann", 30), new Order("bob", 5), new Order("ann", 12)]
foreach (name, total) in totals(orders) { println("#{name}: #{total}") }
```
```text
ann: 42
bob: 5
```

Tidak ada `public static void main`, tidak ada titik koma, dan tidak ada kelas yang membungkusnya. Simpan sebagai `totals.on` dan jalankan dengan `onion totals.on`.

<!-- en: 642f8f234e -->
## Penulisan

| Java | Onion |
|---|---|
| `final int n = 1;` / `int n = 1;` | `val n = 1` / `var n = 1` |
| `int`, `long`, `boolean` | `Int`, `Long`, `Boolean` |
| `List<String>` | `List[String]` |
| `String[] a = new String[3]` | `val a: String[] = new String[3]` |
| `int add(int a, int b) { return a + b; }` | `def add(a: Int, b: Int): Int = a + b` |
| `if (x > 0) { ... }` | `if x > 0 { ... }` |
| `for (var x : xs) { ... }` | `foreach x in xs { ... }` |
| `switch (v) { case 1 -> ...; default -> ... }` | `v match { case 1 => ... case _ => ... }` |
| `cond ? a : b` | `if cond { a } else { b }` |
| `(Dog) animal` | `animal as Dog` |
| `animal instanceof Dog` | `animal is Dog` |
| `Math.max(1, 2)`, `System.out` | `Math::max(1, 2)`, `System::out` |
| `String.class` | `String::class` |
| `String::trim` sebagai fungsi | `String::trim` |
| `"a" + x + "b"` | sama, atau `"a#{x}b"` |
| `import java.util.*;` | `import { java.util.* }` |
| `catch (IOException e)` | `catch e: IOException` |
| `try (var in = open()) { ... }` | `try (val in = open()) { ... }` |
| `class A extends B implements C` | `class A extends B conforms C` |

<!-- en: 8b3cfff351 -->
## Kelas

```onion
interface Greeter {
  def greet(name: String): String
}

class Polite(title: String) conforms Greeter {
  val prefix: String = "Dear " + title
  var count: Int = 0
public:
  def greet(name: String): String {
    count += 1
    return "#{prefix} #{name} (#{count})"
  }
  static def formal(): Polite = new Polite("Dr.")
}

val g = Polite::formal()
println(g.greet("Ito"))
println(g.greet("Sato"))
```
```text
Dear Dr. Ito (1)
Dear Dr. Sato (2)
```

- **Akses ditulis sebagai bagian, bukan kata pada setiap anggota.** Semua yang ada setelah `public:` bersifat publik. Anggota sebelum bagian pertama bersifat privat.
- **Parameter setelah nama kelas** adalah konstruktornya. Untuk konstruktor lain, tulis `def this(...) { ... }`.
- **Tidak perlu menulis getter.** `class Point(val x: Int)` menjadikan `x` field publik. Untuk data biasa, gunakan `record`.

<!-- en: 4ed66fb801 -->
## Yang akan mengejutkan Anda

| Di Java | Di Onion |
|---|---|
| `==` membandingkan referensi | `==` membandingkan nilai, dan aman terhadap `null`. `===` membandingkan referensi |
| Referensi apa pun bisa `null` | Hanya `String?` yang bisa. Kompilator mengharuskan Anda memeriksanya dahulu |
| Checked exception harus dideklarasikan | Tidak ada exception yang wajib dideklarasikan atau ditangkap |
| `[1, 2]` bukan ekspresi | Itu adalah `List[Int]` yang dapat Anda ubah. `["a": 1]` adalah `Map` |
| `list.get(0)`, `map.get("a")` | `list[0]`, `map["a"]` |
| `list.stream().map(f).toList()` | `list.map(f)` |
| `if` dan `switch` memilih apa yang dilakukan | `if`, `match`, dan `try` juga merupakan nilai |
| Lambda memerlukan antarmuka, misalnya `BiFunction` | `(Int, Int) -> Int` juga merupakan tipe |
| `? extends T` | Tidak ada wildcard. `List[Dog]` bukan `List[Animal]` |

```onion
def lookup(id: Int): String? = if id == 1 { "ann" } else { null }

val name = lookup(2)
println(name ?: "nobody")            // a default
println(name?.length() ?: 0)         // a call only when it is there

val found = lookup(1)
if found != null { println(found.toUpperCase()) }   // found is a String in here

val words = ["pear", "fig", "apple"]
println(words.filter { w -> w.length > 3 }.map(String::toUpperCase).sorted())
```
```text
nobody
0
ANN
[APPLE, PEAR]
```

Memakai `name` seolah-olah tidak mungkin null adalah kesalahan kompilasi:

```onion
def lookup(id: Int): String? = if id == 1 { "ann" } else { null }
val name: String = lookup(2)
```

<!-- en: e08cb1f124 -->
## Menggunakan pustaka Java

Sebutkan pustakanya, impor kelasnya, lalu panggil. Tidak ada pembungkus yang perlu ditulis:

```onion
import {
  java.time.LocalDate
  java.util.concurrent.Executors
}

println(LocalDate::of(2026, 1, 31).plusMonths(1L))

val pool = Executors::newFixedThreadPool(2)
val answer = pool.submit(() -> 6 * 7)     // a lambda is a Callable where Java wants one
println(answer.get())
pool.shutdown()
```
```text
2026-02-28
42
```

Onion tidak tahu apakah nilai yang dikembalikan metode Java bisa null. Anda dapat langsung memakainya, seperti di Java. Jika Anda tahu nilainya bisa null, tulis tipenya dengan `?`.

<!-- en: cf5ff95241 -->
## Alat Anda

| Yang Anda pakai | Di sini |
|---|---|
| `javac`, `java` | `onionc`, `onion` |
| Maven atau Gradle | `onion.toml` dengan `onion build`, `onion test`, `onion package` |
| `mvn dependency:tree`, plugin pengunci versi | `onion.lock`, ditulis oleh proses build |
| JUnit | `onion.test.FunSuite`. Lihat [Pengujian](testing.md) |
| IDE | [Language server](../tools/language-server.md) |
| Debugger | Debugger JVM apa pun. Lihat [Debugging](debugging.md) |

<!-- en: 7b1485e12e -->
## Langkah Berikutnya

- [Keamanan Null](null-safety.md) dan [Kelas dan Objek](classes-and-objects.md)
- [Shape](shapes.md) - Membaca JSON, log, dan pengaturan menjadi record
- [Interoperabilitas Java](java-interop.md)
