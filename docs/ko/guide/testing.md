<!-- en: 5d810fdd78 -->
# 테스트

`onion test`는 프로젝트의 모든 `tests/**/*_test.on` 파일을 실행합니다. 테스트 라이브러리는 Onion에 포함되어 있으므로 따로 추가할 것이 없습니다.

<!-- en: 27ec686133 -->
## 첫 번째 테스트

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

- 테스트에서는 `src/`의 클래스와 함수를 이름으로 바로 쓸 수 있습니다.
- 실패하면 해당 줄을 알려 주고 보여 주며, 다른 테스트를 멈추지 않습니다.
- `onion test cart`는 이름에 `cart`가 들어 있는 테스트만 실행합니다.
- 마지막 줄 `new CartSuite().run()`은 꼭 필요합니다. 없으면 그 파일은 오류로 보고됩니다.

<!-- en: 1b7fdeeca4 -->
## 검사

| 호출 | 통과하는 조건 |
|---|---|
| `assertEquals(actual, expected)` | 두 값이 같을 때. 리스트, 레코드, 배열은 내용으로 비교합니다 |
| `assertNotEquals(actual, other)` | 두 값이 다를 때 |
| `assert(condition)`, `assert(condition, "message")` | 조건이 참일 때 |
| `intercept(SomeException::class) { ... }` | 블록이 그 예외를 던질 때. 예외를 반환합니다 |
| `fail("message")` | 통과하지 않습니다 |

`assertEquals`는 실제 값을 먼저 받습니다. 스크립트용 `Assert::equals(expected, actual)`은 순서가 반대입니다.

<!-- en: c5aa7f20ba -->
## 경우마다 테스트 하나씩

`test`는 평범한 호출이므로 반복문으로 여러 개를 만들 수 있습니다.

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

이름은 서로 달라야 합니다.

<!-- en: c21fb3cc83 -->
## 준비와 정리

다음 메서드를 재정의하세요. 테스트가 실패해도 정리는 실행됩니다.

| 메서드 | 실행 시점 |
|---|---|
| `beforeAll()`, `afterAll()` | 테스트 모음 전체에서 한 번 |
| `beforeEach()`, `afterEach()` | 테스트마다 앞뒤로 |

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
## 테스트에서 쓸 수 없는 것 바꾸기

시계, 네트워크, 유료 서비스는 인터페이스로 받으세요. 테스트는 자신의 구현을 넘깁니다.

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

메서드가 하나인 인터페이스에는 람다도 넘길 수 있습니다: `price(300, "USD", c -> 150.0)`.

<!-- en: d2ee6ec47c -->
## 웹 서버

포트 0에서 시작하세요. 시스템이 빈 포트를 고르므로 테스트끼리 충돌하지 않습니다.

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

라우트를 `def mount(server: Server.Instance)`처럼 서버를 받는 함수에 넣으세요. 그러면 프로그램과 테스트가 함께 쓸 수 있습니다. `onion new --web`은 이런 구조의 프로젝트를 만듭니다.

<!-- en: 03c066d435 -->
## 모든 값에 대해 성립하는 규칙

`Boolean`을 반환하고 `ensures result`라고 쓴 `static def`는 프로그램을 컴파일할 때, 컴파일러가 만들어 낸 값으로 검사합니다.

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean ensures result =
    Pt::text().parse(Pt::text().print(p)).get() == p
}
```

값 하나라도 규칙을 어기면 빌드가 실패하고 그 값을 보여 줍니다. [Shape](shapes.md)에 예제가 더 있습니다.

<!-- en: 30afb96b05 -->
## 백그라운드 작업

시간 제한을 두고 기다리세요. 그러면 실수가 있을 때 테스트가 멈춰 있지 않고 실패합니다.

```onion
val answer = Future::async { 21 * 2 }
println(answer.awaitTimeout(1000L))
```
```text
42
```

<!-- en: 7a7c8731d3 -->
## 테스트가 놓친 것 보기

```bash
onion test --coverage
```

`src/`에서 실행된 줄의 비율을 출력하고 `target/coverage/index.html`을 씁니다. 이 페이지에는 어떤 테스트도 도달하지 못한 줄이 표시됩니다. 빈틈을 찾는 데 쓰고, 숫자를 좇지는 마세요. 무엇을 세는지는 [프로젝트 CLI](../tools/project-cli.md#onion-test-coverage)에 있습니다.

<!-- en: 702361d293 -->
## 푸시할 때마다

`onion test --report-xml target/junit.xml`은 CI 서비스가 읽는 보고서를 씁니다. [지속적 통합](../tools/github-actions.md)에 복사해 쓸 수 있는 워크플로가 있습니다.

<!-- en: b92d7eac7d -->
## 다음 단계

- [디버깅](debugging.md) - 테스트가 실패하는데 이유를 모를 때
- [프로젝트 CLI](../tools/project-cli.md#testing) - `onion test`의 모든 규칙
