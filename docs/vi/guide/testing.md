<!-- en: 5d810fdd78 -->
# Kiểm thử

`onion test` chạy mọi tệp `tests/**/*_test.on` của dự án. Thư viện kiểm thử là một phần của Onion, nên không cần thêm gì.

<!-- en: 27ec686133 -->
## Bài kiểm thử đầu tiên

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

- Bài kiểm thử thấy các lớp và hàm trong `src/` theo tên.
- Khi thất bại, nó nêu và hiện dòng đó, và không dừng các bài khác.
- `onion test cart` chỉ chạy những bài có tên chứa `cart`.
- Dòng cuối, `new CartSuite().run()`, là bắt buộc. Thiếu nó, tệp bị báo là lỗi.

<!-- en: 1b7fdeeca4 -->
## Các phép kiểm tra

| Lời gọi | Đạt khi |
|---|---|
| `assertEquals(actual, expected)` | các giá trị bằng nhau; list, record và mảng so theo nội dung |
| `assertNotEquals(actual, other)` | chúng không bằng nhau |
| `assert(condition)`, `assert(condition, "message")` | điều kiện đúng |
| `intercept(SomeException::class) { ... }` | khối ném ra ngoại lệ đó; trả về ngoại lệ |
| `fail("message")` | không bao giờ |

`assertEquals` nhận giá trị thực tế trước. `Assert::equals(expected, actual)`, dùng cho script, thì ngược lại.

<!-- en: c5aa7f20ba -->
## Mỗi trường hợp một bài kiểm thử

`test` là lời gọi bình thường, nên một vòng lặp tạo được nhiều bài:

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

Mỗi tên phải khác nhau.

<!-- en: c21fb3cc83 -->
## Chuẩn bị và dọn dẹp

Ghi đè các phương thức này. Phần dọn dẹp vẫn chạy khi bài kiểm thử thất bại:

| Phương thức | Chạy |
|---|---|
| `beforeAll()`, `afterAll()` | một lần cho cả bộ |
| `beforeEach()`, `afterEach()` | quanh mỗi bài kiểm thử |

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
## Thay thế những gì bài kiểm thử không dùng được

Nhận đồng hồ, mạng hoặc dịch vụ trả phí dưới dạng interface. Bài kiểm thử truyền vào bản của riêng nó:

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

Interface có một phương thức cũng nhận lambda: `price(300, "USD", c -> 150.0)`.

<!-- en: d2ee6ec47c -->
## Máy chủ web

Khởi động nó ở cổng 0. Hệ thống sẽ chọn một cổng trống, nên các bài kiểm thử không bao giờ đụng nhau:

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

Đặt các route trong một hàm nhận máy chủ, chẳng hạn `def mount(server: Server.Instance)`. Chương trình và bài kiểm thử nhờ vậy dùng chung chúng. `onion new --web` tạo dự án được bố trí theo cách này.

<!-- en: 03c066d435 -->
## Quy tắc đúng với mọi giá trị

`static def` trả về `Boolean` và có ghi `ensures result` được kiểm tra khi biên dịch chương trình, với các giá trị do trình biên dịch tự tạo:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean ensures result =
    Pt::text().parse(Pt::text().print(p)).get() == p
}
```

Nếu một giá trị vi phạm quy tắc, bản build thất bại và hiện giá trị đó. [Shape](shapes.md) có thêm ví dụ.

<!-- en: 30afb96b05 -->
## Công việc chạy nền

Hãy chờ có giới hạn, để sai sót làm bài kiểm thử thất bại chứ không treo:

```onion
val answer = Future::async { 21 * 2 }
println(answer.awaitTimeout(1000L))
```
```text
42
```

<!-- en: 7a7c8731d3 -->
## Xem bài kiểm thử bỏ sót gì

```bash
onion test --coverage
```

Lệnh này in tỷ lệ các dòng trong `src/` đã chạy, và ghi `target/coverage/index.html`. Trang đó đánh dấu mỗi dòng mà không bài nào chạm tới. Hãy đọc để tìm lỗ hổng, đừng chạy theo con số. [CLI dự án](../tools/project-cli.md#onion-test-coverage) nói rõ những gì được đếm.

<!-- en: 702361d293 -->
## Mỗi lần push

`onion test --report-xml target/junit.xml` ghi báo cáo mà các dịch vụ CI đọc được. [Tích hợp liên tục](../tools/github-actions.md) có một workflow để sao chép.

<!-- en: b92d7eac7d -->
## Bước tiếp theo

- [Gỡ lỗi](debugging.md) - Khi bài kiểm thử thất bại mà bạn không hiểu vì sao
- [CLI dự án](../tools/project-cli.md#testing) - Mọi quy tắc của `onion test`
