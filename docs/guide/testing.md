# Testing

`onion test` runs every `tests/**/*_test.on` file of a project. The test library is part of Onion, so
there is nothing to add.

## A first test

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

- A test sees the classes and functions of `src/` by name.
- A failure names the line, shows it, and does not stop the other tests.
- `onion test cart` runs only the tests whose name contains `cart`.
- The last line, `new CartSuite().run()`, is needed. Without it the file is reported as an error.

## Checks

| Call | Passes when |
|---|---|
| `assertEquals(actual, expected)` | the values are equal; lists, records and arrays by content |
| `assertNotEquals(actual, other)` | they are not |
| `assert(condition)`, `assert(condition, "message")` | the condition is true |
| `intercept(SomeException::class) { ... }` | the block throws it; returns the exception |
| `fail("message")` | never |

`assertEquals` takes the actual value first. `Assert::equals(expected, actual)`, for scripts, has them
the other way round.

## One test for each case

`test` is an ordinary call, so a loop makes many:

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

Each name must be different.

## Set up and clean up

Override these methods. The cleanup runs even when a test fails:

| Method | Runs |
|---|---|
| `beforeAll()`, `afterAll()` | once for the suite |
| `beforeEach()`, `afterEach()` | around every test |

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

## Replace what a test cannot use

Take the clock, the network or a paid service as an interface. The test passes its own:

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

An interface with one method also accepts a lambda: `price(300, "USD", c -> 150.0)`.

## A web server

Start it on port 0. The system then picks a free port, so tests never collide:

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

Put your routes in a function that takes the server, such as `def mount(server: Server.Instance)`. The
program and the tests then share them. `onion new --web` makes a project laid out this way.

## Rules that hold for every value

A `static def` that returns `Boolean` and says `ensures result` is checked when the program is
compiled, against values the compiler makes up:

<!-- onion-example: compile -->
```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean ensures result =
    Pt::text().parse(Pt::text().print(p)).get() == p
}
```

If one value breaks the rule, the build fails and shows it. [Shapes](shapes.md) has more examples.

## Work in the background

Wait with a limit, so that a mistake fails the test and does not hang it:

<!-- onion-example: run -->
```onion
val answer = Future::async { 21 * 2 }
println(answer.awaitTimeout(1000L))
```
<!-- onion-output: stdout -->
```text
42
```

## See what the tests miss

```bash
onion test --coverage
```

This prints the share of lines in `src/` that ran, and writes `target/coverage/index.html`. The page
marks each line that no test reached. Read it for gaps, and do not chase a number.
[Project CLI](../tools/project-cli.md#onion-test-coverage) says what it counts.

## On every push

`onion test --report-xml target/junit.xml` writes a report that CI services read.
[Continuous Integration](../tools/github-actions.md) has a workflow to copy.

## Next Steps

- [Debugging](debugging.md) - When a test fails and you do not see why
- [Project CLI](../tools/project-cli.md#testing) - Every rule of `onion test`
