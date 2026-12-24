<!-- en: 5d810fdd78 -->
# Тестирование

`onion test` запускает все файлы `tests/**/*_test.on` проекта. Библиотека тестов входит в Onion, поэтому добавлять ничего не нужно.

<!-- en: 27ec686133 -->
## Первый тест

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

- Тест видит классы и функции из `src/` по имени.
- При неудаче указывается и показывается строка, а остальные тесты продолжаются.
- `onion test cart` запускает только тесты, в имени которых есть `cart`.
- Последняя строка, `new CartSuite().run()`, обязательна. Без неё файл считается ошибочным.

<!-- en: 1b7fdeeca4 -->
## Проверки

| Вызов | Проходит, когда |
|---|---|
| `assertEquals(actual, expected)` | значения равны; списки, записи и массивы сравниваются по содержимому |
| `assertNotEquals(actual, other)` | значения не равны |
| `assert(condition)`, `assert(condition, "message")` | условие истинно |
| `intercept(SomeException::class) { ... }` | блок выбрасывает это исключение; возвращает его |
| `fail("message")` | никогда |

`assertEquals` сначала принимает фактическое значение. У `Assert::equals(expected, actual)`, предназначенного для скриптов, порядок обратный.

<!-- en: c5aa7f20ba -->
## Отдельный тест для каждого случая

`test` — обычный вызов, поэтому в цикле можно создать много тестов:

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

Все имена должны различаться.

<!-- en: c21fb3cc83 -->
## Подготовка и уборка

Переопределите эти методы. Уборка выполняется, даже если тест не прошёл:

| Метод | Когда выполняется |
|---|---|
| `beforeAll()`, `afterAll()` | один раз на весь набор |
| `beforeEach()`, `afterEach()` | до и после каждого теста |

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
## Замена того, что нельзя использовать в тесте

Принимайте часы, сеть или платный сервис как интерфейс. Тест передаст собственную реализацию:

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

Интерфейс с одним методом принимает и лямбду: `price(300, "USD", c -> 150.0)`.

<!-- en: d2ee6ec47c -->
## Веб-сервер

Запускайте его на порту 0. Тогда система выберет свободный порт, и тесты никогда не помешают друг другу:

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

Поместите маршруты в функцию, которая принимает сервер, например `def mount(server: Server.Instance)`. Тогда они будут общими для программы и тестов. `onion new --web` создаёт проект именно с таким устройством.

<!-- en: 03c066d435 -->
## Правила, верные для любого значения

`static def`, который возвращает `Boolean` и содержит `ensures result`, проверяется при компиляции программы на значениях, придуманных компилятором:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean ensures result =
    Pt::text().parse(Pt::text().print(p)).get() == p
}
```

Если хотя бы одно значение нарушает правило, сборка завершается неудачей и показывает его. Другие примеры — в разделе [Shape](shapes.md).

<!-- en: 30afb96b05 -->
## Работа в фоне

Ждите с ограничением по времени, чтобы при ошибке тест не прошёл, а не завис:

```onion
val answer = Future::async { 21 * 2 }
println(answer.awaitTimeout(1000L))
```
```text
42
```

<!-- en: 7a7c8731d3 -->
## Что тесты пропускают

```bash
onion test --coverage
```

Команда печатает долю выполненных строк в `src/` и записывает `target/coverage/index.html`. На странице отмечена каждая строка, до которой не дошёл ни один тест. Ищите по ней пробелы, а не гонитесь за числом. Что именно считается, сказано в разделе [CLI для проектов](../tools/project-cli.md#onion-test-coverage).

<!-- en: 702361d293 -->
## При каждом push

`onion test --report-xml target/junit.xml` записывает отчёт, который читают сервисы CI. В разделе [Непрерывная интеграция](../tools/github-actions.md) есть готовый для копирования workflow.

<!-- en: b92d7eac7d -->
## Что дальше

- [Отладка](debugging.md) - если тест не проходит и непонятно почему
- [CLI для проектов](../tools/project-cli.md#testing) - все правила `onion test`
