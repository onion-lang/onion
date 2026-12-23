# テスト

`onion test` は、プロジェクトの `tests/**/*_test.on` をすべて実行します。テスト用のライブラリは Onion に
含まれているので、何も追加しなくて構いません。

## 最初のテスト

**`src/cart.on`**

<!-- onion-example: compile -->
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

<!-- onion-example: fragment reason="Uses the functions of src/cart.on" -->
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

- テストからは、`src/` のクラスと関数を名前で使えます。
- 失敗すると、その行の番号と内容が出ます。ほかのテストは続きます。
- `onion test cart` は、名前に `cart` を含むテストだけを実行します。
- 最後の行 `new CartSuite().run()` は必要です。無いと、そのファイルはエラーになります。

## 検査

| 呼び出し | 通る条件 |
|---|---|
| `assertEquals(actual, expected)` | 値が等しい。リスト、レコード、配列は中身で比べます |
| `assertNotEquals(actual, other)` | 値が等しくない |
| `assert(condition)`、`assert(condition, "message")` | 条件が真 |
| `intercept(SomeException::class) { ... }` | ブロックがその例外を投げる。例外を返します |
| `fail("message")` | 通りません |

`assertEquals` は、実際の値を先に書きます。スクリプト用の `Assert::equals(expected, actual)` は順序が
逆です。

## 場合ごとに一つのテスト

`test` はふつうの呼び出しなので、ループでいくつも作れます。

<!-- onion-example: compile -->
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

名前は、それぞれ別にしてください。

## 準備と後始末

次のメソッドを上書きします。後始末は、テストが失敗しても動きます。

| メソッド | 動くとき |
|---|---|
| `beforeAll()`、`afterAll()` | スイート全体の前と後に一度ずつ |
| `beforeEach()`、`afterEach()` | 各テストの前と後 |

<!-- onion-example: compile -->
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

## テストで使えないものを差し替える

時計、ネットワーク、有料のサービスは、インタフェースとして受け取ります。テストでは別の実装を渡します。

<!-- onion-example: compile -->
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

メソッドが一つのインタフェースには、ラムダも渡せます: `price(300, "USD", c -> 150.0)`。

## Web サーバー

ポート 0 で起動します。空いているポートをシステムが選ぶので、テストどうしがぶつかりません。

<!-- onion-example: compile -->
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

ルートの登録は、`def mount(server: Server.Instance)` のように、サーバーを受け取る関数にまとめます。
プログラムとテストで同じものを使えます。`onion new --web` は、この形のプロジェクトを作ります。

## どの値でも成り立つ規則

`Boolean` を返し、`ensures result` と書いた `static def` は、コンパイル時に検査されます。値はコンパイラが
作ります。

<!-- onion-example: compile -->
```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean ensures result =
    Pt::text().parse(Pt::text().print(p)).get() == p
}
```

規則を破る値が見つかると、ビルドが失敗し、その値を表示します。例は [Shape](shapes.md) にもあります。

## 裏で動く処理

時間の上限を付けて待ちます。間違いがあっても、テストが止まったままにならず、失敗します。

<!-- onion-example: run -->
```onion
val answer = Future::async { 21 * 2 }
println(answer.awaitTimeout(1000L))
```
<!-- onion-output: stdout -->
```text
42
```

## テストが届いていない所を見る

```bash
onion test --coverage
```

`src/` のうち実行された行の割合を表示し、`target/coverage/index.html` を書きます。
この頁では、どのテストも通らなかった行に印が付きます。数字を追うのではなく、抜けを探すために読んでください。
数え方は[プロジェクトCLI](../tools/project-cli.md#onion-test-coverage)にあります。

## push のたびに

`onion test --report-xml target/junit.xml` は、CI サービスが読めるレポートを書きます。
[継続的インテグレーション](../tools/github-actions.md)に、写して使えるワークフローがあります。

## 次のステップ

- [デバッグ](debugging.md) - テストが失敗する理由が分からないとき
- [プロジェクトCLI](../tools/project-cli.md) - `onion test` のすべての規則
