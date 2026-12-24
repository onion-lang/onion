<!-- en: 5d810fdd78 -->
# Pengujian

`onion test` menjalankan setiap berkas `tests/**/*_test.on` sebuah proyek. Pustaka pengujian adalah bagian dari Onion, jadi tidak ada yang perlu ditambahkan.

<!-- en: 27ec686133 -->
## Pengujian pertama

**`src/cart.on`**

```onion
record Item(name: String, price: Int, count: Int)

def total(items: List[Item]): Int {
  var sum = 0
  foreach i in items {
    if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    sum += i.price() * i.count()
  }
  return sum
}
```

**`tests/cart_test.on`**

```onion
import { onion.test.FunSuite }

class CartSuite extends FunSuite {
public:
  def this {
    test("adds price times count") {
      assertEquals(total([new Item("pen", 120, 2), new Item("ink", 900, 1)]), 1140)
    }

    test("refuses a negative count") {
      val e = intercept(IllegalArgumentException::class) { total([new Item("ink", 900, -1)]) }
      assertEquals(e.getMessage(), "negative count: ink")
    }
  }
}

new CartSuite().run()
```

```console
$ onion test
test tests/cart_test.on / CartSuite / adds price times count ... ok
test tests/cart_test.on / CartSuite / refuses a negative count ... ok

2 tests, 2 passed, 0 failed
```

- Pengujian melihat kelas dan fungsi di `src/` berdasarkan namanya.
- Kegagalan menyebut barisnya, menampilkannya, dan tidak menghentikan pengujian lain.
- `onion test cart` hanya menjalankan pengujian yang namanya memuat `cart`.
- Baris terakhir, `new CartSuite().run()`, diperlukan. Tanpanya, berkas itu dilaporkan sebagai kesalahan.

<!-- en: 1b7fdeeca4 -->
## Pemeriksaan

| Panggilan | Lulus jika |
|---|---|
| `assertEquals(actual, expected)` | nilainya sama; list, record, dan array menurut isinya |
| `assertNotEquals(actual, other)` | nilainya tidak sama |
| `assert(condition)`, `assert(condition, "message")` | kondisinya benar |
| `intercept(SomeException::class) { ... }` | bloknya melempar exception itu; mengembalikan exception tersebut |
| `fail("message")` | tidak pernah |

`assertEquals` menerima nilai sebenarnya lebih dahulu. `Assert::equals(expected, actual)`, untuk skrip, urutannya terbalik.

<!-- en: c5aa7f20ba -->
## Satu pengujian untuk setiap kasus

`test` adalah panggilan biasa, jadi sebuah perulangan dapat membuat banyak pengujian:

```onion
import { onion.test.FunSuite }

def quantity(text: String): Int? = text.trim() match {
  case re"(\d+)" (n) => JInteger::parseInt(n)
  case _ => null
}

class QuantitySuite extends FunSuite {
public:
  def this {
    foreach (text, expected) in ["7": 7, " 7 ": 7, "x": null] {
      test("reads '#{text}'") { assertEquals(quantity(text), expected) }
    }
  }
}

new QuantitySuite().run()
```

Setiap nama harus berbeda.

<!-- en: c21fb3cc83 -->
## Menyiapkan dan membersihkan

Timpa metode-metode ini. Pembersihan tetap berjalan meskipun pengujian gagal:

| Metode | Berjalan |
|---|---|
| `beforeAll()`, `afterAll()` | sekali untuk seluruh rangkaian |
| `beforeEach()`, `afterEach()` | di sekitar setiap pengujian |

```onion
import {
  onion.Files
  onion.test.FunSuite
}

class ReportSuite extends FunSuite {
  var dir: String = ""
public:
  override def beforeEach(): void { dir = Files::createTempDir("report") }
  override def afterEach(): void { Files::deleteDir(dir) }

  def this {
    test("writes one line for each order") {
      Files::writeText(dir + "/r.txt", "pen\nink\n")
      assertEquals(file(dir + "/r.txt").lines(), ["pen", "ink"])
    }
  }
}

new ReportSuite().run()
```

<!-- en: 7e51798296 -->
## Mengganti yang tidak dapat dipakai pengujian

Terima jam, jaringan, atau layanan berbayar sebagai antarmuka. Pengujian memberikan versinya sendiri:

```onion
import { onion.test.FunSuite }

interface Rates {
  def of(currency: String): Double
}

def price(yen: Int, currency: String, rates: Rates): Double = yen / rates.of(currency)

class FixedRates(rate: Double) conforms Rates {
  val rate: Double = rate
public:
  def of(currency: String): Double = rate
}

class PriceSuite extends FunSuite {
public:
  def this {
    test("converts at the given rate") {
      assertEquals(price(300, "USD", new FixedRates(150.0)), 2.0)
    }
  }
}

new PriceSuite().run()
```

Antarmuka dengan satu metode juga menerima lambda: `price(300, "USD", c -> 150.0)`.

<!-- en: d2ee6ec47c -->
## Server web

Jalankan di port 0. Sistem lalu memilih port yang kosong, jadi pengujian tidak pernah bertabrakan:

```onion
import {
  onion.Http
  onion.Server
  onion.test.FunSuite
}

class HelloSuite extends FunSuite {
  val server: Server.Instance = Server::start("localhost", 0)
public:
  override def beforeAll(): void {
    server.get("/hello/:name") { req -> Server::text("hello " + req.param("name")) }
  }
  override def afterAll(): void { server.stop() }

  def this {
    test("greets by name") {
      val answer = Http::request("GET", "http://localhost:#{server.port()}/hello/ann").sendOrThrow()
      assertEquals(answer.status(), 200)
      assertEquals(answer.body(), "hello ann")
    }
  }
}

new HelloSuite().run()
```

Letakkan rute Anda dalam fungsi yang menerima server, misalnya `def mount(server: Server.Instance)`. Program dan pengujian lalu memakainya bersama. `onion new --web` membuat proyek dengan susunan ini.

<!-- en: 03c066d435 -->
## Aturan yang berlaku untuk setiap nilai

`static def` yang mengembalikan `Boolean` dan menyatakan `ensures result` diperiksa saat program dikompilasi, dengan nilai yang dibuat oleh kompilator:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean ensures result =
    Pt::text().parse(Pt::text().print(p)).get() == p
}
```

Jika satu nilai melanggar aturan, build gagal dan menampilkannya. [Shape](shapes.md) memiliki lebih banyak contoh.

<!-- en: 30afb96b05 -->
## Pekerjaan di latar belakang

Tunggulah dengan batas waktu, supaya kekeliruan menggagalkan pengujian, bukan membuatnya macet:

```onion
val answer = Future::async { 21 * 2 }
println(answer.awaitTimeout(1000L))
```
```text
42
```

<!-- en: 7a7c8731d3 -->
## Melihat yang terlewat oleh pengujian

```bash
onion test --coverage
```

Perintah ini mencetak persentase baris di `src/` yang dijalankan, dan menulis `target/coverage/index.html`. Halaman itu menandai setiap baris yang tidak dicapai pengujian mana pun. Bacalah untuk mencari celah, jangan mengejar angka. [CLI Proyek](../tools/project-cli.md#onion-test-coverage) menjelaskan apa yang dihitung.

<!-- en: 702361d293 -->
## Pada setiap push

`onion test --report-xml target/junit.xml` menulis laporan yang dapat dibaca layanan CI. [Integrasi Berkelanjutan](../tools/github-actions.md) memiliki workflow untuk disalin.

<!-- en: b92d7eac7d -->
## Langkah Berikutnya

- [Debugging](debugging.md) - Jika pengujian gagal dan Anda tidak tahu sebabnya
- [CLI Proyek](../tools/project-cli.md#testing) - Semua aturan `onion test`
