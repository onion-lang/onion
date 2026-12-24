<!-- en: 5d810fdd78 -->
# 測試

`onion test` 會執行專案中所有的 `tests/**/*_test.on` 檔案。測試函式庫是 Onion 的一部分，因此不需要另外加入任何東西。

<!-- en: 27ec686133 -->
## 第一個測試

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

- 測試可以用名稱直接使用 `src/` 中的類別與函式。
- 失敗時會指出並顯示那一行，而且不會中斷其他測試。
- `onion test cart` 只執行名稱含有 `cart` 的測試。
- 最後一行 `new CartSuite().run()` 是必要的。沒有它，該檔案會被回報為錯誤。

<!-- en: 1b7fdeeca4 -->
## 檢查

| 呼叫 | 通過條件 |
|---|---|
| `assertEquals(actual, expected)` | 值相等；清單、記錄與陣列依內容比較 |
| `assertNotEquals(actual, other)` | 值不相等 |
| `assert(condition)`, `assert(condition, "message")` | 條件為 true |
| `intercept(SomeException::class) { ... }` | 區塊擲出該例外；會回傳該例外 |
| `fail("message")` | 永不通過 |

`assertEquals` 先接受實際值。供腳本使用的 `Assert::equals(expected, actual)` 則順序相反。

<!-- en: c5aa7f20ba -->
## 每種情況一個測試

`test` 是一般的呼叫，因此用迴圈就能建立許多測試：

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

每個名稱都必須不同。

<!-- en: c21fb3cc83 -->
## 準備與清理

請覆寫這些方法。即使測試失敗，清理也會執行：

| 方法 | 執行時機 |
|---|---|
| `beforeAll()`, `afterAll()` | 整個測試套件一次 |
| `beforeEach()`, `afterEach()` | 每個測試的前後 |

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
## 替換測試不能使用的東西

以介面的形式接受時鐘、網路或付費服務，測試就能傳入自己的版本：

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

只有一個方法的介面也接受 Lambda：`price(300, "USD", c -> 150.0)`。

<!-- en: d2ee6ec47c -->
## 網頁伺服器

以連接埠 0 啟動。系統會選擇空閒的連接埠，因此測試之間絕不會衝突：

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

把路由放進接受伺服器的函式，例如 `def mount(server: Server.Instance)`，程式與測試就能共用。`onion new --web` 會建立以這種方式安排的專案。

<!-- en: 03c066d435 -->
## 對每個值都成立的規則

回傳 `Boolean` 並寫有 `ensures result` 的 `static def`，會在編譯程式時以編譯器產生的值檢查：

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean ensures result =
    Pt::text().parse(Pt::text().print(p)).get() == p
}
```

只要有一個值違反規則，建置就會失敗並顯示該值。[Shape](shapes.md) 中有更多範例。

<!-- en: 30afb96b05 -->
## 背景工作

等待時請設定上限，這樣錯誤會讓測試失敗，而不是卡住：

```onion
val answer = Future::async { 21 * 2 }
println(answer.awaitTimeout(1000L))
```
```text
42
```

<!-- en: 7a7c8731d3 -->
## 查看測試遺漏了什麼

```bash
onion test --coverage
```

這會印出 `src/` 中執行過的行所占的比例，並寫出 `target/coverage/index.html`。該頁面會標示測試沒有到達的每一行。請用它尋找缺口，不要追求數字。[專案 CLI](../tools/project-cli.md#onion-test-coverage) 說明了計算的範圍。

<!-- en: 702361d293 -->
## 每次推送時

`onion test --report-xml target/junit.xml` 會寫出 CI 服務可以讀取的報告。[持續整合](../tools/github-actions.md)中有可以複製的 workflow。

<!-- en: b92d7eac7d -->
## 下一步

- [除錯](debugging.md) - 測試失敗卻看不出原因時
- [專案 CLI](../tools/project-cli.md#testing) - `onion test` 的所有規則
