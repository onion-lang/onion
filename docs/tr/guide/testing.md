<!-- en: 5d810fdd78 -->
# Test Etme

`onion test`, projenin tüm `tests/**/*_test.on` dosyalarını çalıştırır. Test kütüphanesi Onion'ın parçasıdır, bu yüzden eklenecek bir şey yoktur.

<!-- en: 27ec686133 -->
## İlk test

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

- Test, `src/` içindeki sınıfları ve fonksiyonları adıyla görür.
- Başarısızlık satırı belirtir, gösterir ve diğer testleri durdurmaz.
- `onion test cart` yalnızca adında `cart` geçen testleri çalıştırır.
- Son satır olan `new CartSuite().run()` gereklidir. Olmazsa dosya hata olarak bildirilir.

<!-- en: 1b7fdeeca4 -->
## Denetimler

| Çağrı | Geçme koşulu |
|---|---|
| `assertEquals(actual, expected)` | değerler eşittir; listeler, record'lar ve diziler içeriğe göre |
| `assertNotEquals(actual, other)` | eşit değildirler |
| `assert(condition)`, `assert(condition, "message")` | koşul doğrudur |
| `intercept(SomeException::class) { ... }` | blok onu fırlatır; istisnayı döndürür |
| `fail("message")` | hiçbir zaman |

`assertEquals` önce gerçek değeri alır. Betikler için olan `Assert::equals(expected, actual)` ise ters sıradadır.

<!-- en: c5aa7f20ba -->
## Her durum için bir test

`test` sıradan bir çağrıdır; bu yüzden bir döngü çok sayıda test oluşturur:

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

Her ad farklı olmalıdır.

<!-- en: c21fb3cc83 -->
## Hazırlama ve temizleme

Bu metotları geçersiz kılın. Test başarısız olsa bile temizlik çalışır:

| Metot | Çalışması |
|---|---|
| `beforeAll()`, `afterAll()` | test takımı için bir kez |
| `beforeEach()`, `afterEach()` | her testin çevresinde |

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
## Testin kullanamayacağını değiştirme

Saati, ağı veya ücretli bir hizmeti arayüz olarak alın. Test kendininkini geçirir:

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

Tek metotlu bir arayüz lambda da kabul eder: `price(300, "USD", c -> 150.0)`.

<!-- en: d2ee6ec47c -->
## Bir web sunucusu

Onu 0 portunda başlatın. Sistem o zaman boş bir port seçer; böylece testler asla çakışmaz:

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

Yollarınızı, `def mount(server: Server.Instance)` gibi sunucuyu alan bir fonksiyona koyun. Program ve testler böylece onları paylaşır. `onion new --web` bu düzende bir proje oluşturur.

<!-- en: 03c066d435 -->
## Her değer için geçerli kurallar

`Boolean` döndüren ve `ensures result` diyen bir `static def`, program derlenirken derleyicinin ürettiği değerlerle denetlenir:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean ensures result =
    Pt::text().parse(Pt::text().print(p)).get() == p
}
```

Bir değer kuralı bozarsa derleme başarısız olur ve o değeri gösterir. [Shape'ler](shapes.md) sayfasında daha çok örnek vardır.

<!-- en: 30afb96b05 -->
## Arka plandaki işler

Sınır koyarak bekleyin; böylece bir yanlış, testi kilitlemez, başarısız kılar:

```onion
val answer = Future::async { 21 * 2 }
println(answer.awaitTimeout(1000L))
```
```text
42
```

<!-- en: 7a7c8731d3 -->
## Testlerin neyi kaçırdığını görme

```bash
onion test --coverage
```

Bu, `src/` içinde çalışan satırların oranını yazdırır ve `target/coverage/index.html` dosyasını yazar. Sayfa, hiçbir testin ulaşmadığı her satırı işaretler. Onu boşlukları bulmak için okuyun, bir sayının peşinden koşmayın. [Proje CLI](../tools/project-cli.md#onion-test-coverage) neyin sayıldığını anlatır.

<!-- en: 702361d293 -->
## Her push'ta

`onion test --report-xml target/junit.xml`, CI hizmetlerinin okuduğu bir rapor yazar. [Sürekli Entegrasyon](../tools/github-actions.md) sayfasında kopyalanacak bir workflow vardır.

<!-- en: b92d7eac7d -->
## Sonraki Adımlar

- [Hata Ayıklama](debugging.md) - Bir test başarısız olup nedenini göremediğinizde
- [Proje CLI](../tools/project-cli.md#testing) - `onion test`'in tüm kuralları
