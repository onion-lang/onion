<!-- en: 5d810fdd78 -->
# 测试

`onion test` 运行项目中所有的 `tests/**/*_test.on` 文件。测试库是 Onion 的一部分，所以不需要另外添加任何东西。

<!-- en: 27ec686133 -->
## 第一个测试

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

- 测试可以直接按名称使用 `src/` 中的类和函数。
- 测试失败时会指出并显示出错的那一行，而且不会中止其他测试。
- `onion test cart` 只运行名称中包含 `cart` 的测试。
- 最后一行 `new CartSuite().run()` 是必需的。没有它，这个文件会被报告为错误。

<!-- en: 1b7fdeeca4 -->
## 检查

| 调用 | 通过的条件 |
|---|---|
| `assertEquals(actual, expected)` | 两个值相等；列表、记录和数组按内容比较 |
| `assertNotEquals(actual, other)` | 两个值不相等 |
| `assert(condition)`, `assert(condition, "message")` | 条件为真 |
| `intercept(SomeException::class) { ... }` | 块抛出该异常；返回这个异常 |
| `fail("message")` | 从不通过 |

`assertEquals` 先写实际值。用于脚本的 `Assert::equals(expected, actual)` 则顺序相反。

<!-- en: c5aa7f20ba -->
## 每种情况一个测试

`test` 是普通的调用，所以用循环就能创建许多测试：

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

每个名称必须不同。

<!-- en: c21fb3cc83 -->
## 准备与清理

重写这些方法即可。即使测试失败，清理也会执行：

| 方法 | 执行时机 |
|---|---|
| `beforeAll()`, `afterAll()` | 整个套件一次 |
| `beforeEach()`, `afterEach()` | 每个测试的前后 |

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
## 替换测试中不能使用的东西

把时钟、网络或收费服务作为接口接收。测试传入自己的实现：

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

只有一个方法的接口也接受 lambda：`price(300, "USD", c -> 150.0)`。

<!-- en: d2ee6ec47c -->
## Web 服务器

在端口 0 上启动它。系统会选择一个空闲端口，所以测试之间绝不会冲突：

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

把路由放进一个接收服务器的函数中，例如 `def mount(server: Server.Instance)`，这样程序和测试就能共用它们。`onion new --web` 创建的项目就是这样组织的。

<!-- en: 03c066d435 -->
## 对所有值都成立的规则

返回 `Boolean` 并写明 `ensures result` 的 `static def`，会在编译程序时用编译器生成的值进行检查：

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean ensures result =
    Pt::text().parse(Pt::text().print(p)).get() == p
}
```

只要有一个值违反规则，构建就会失败并显示这个值。[Shape](shapes.md) 中有更多示例。

<!-- en: 30afb96b05 -->
## 后台的工作

等待时加上时限，这样出错时测试会失败，而不会一直挂起：

```onion
val answer = Future::async { 21 * 2 }
println(answer.awaitTimeout(1000L))
```
```text
42
```

<!-- en: 7a7c8731d3 -->
## 查看测试遗漏了什么

```bash
onion test --coverage
```

它会打印 `src/` 中被执行的行所占的比例，并写出 `target/coverage/index.html`。该页面会标出没有任何测试到达的每一行。请用它寻找空白，不要追求数字。统计的内容见[项目命令行](../tools/project-cli.md#onion-test-coverage)。

<!-- en: 702361d293 -->
## 每次推送时

`onion test --report-xml target/junit.xml` 写出 CI 服务能够读取的报告。[持续集成](../tools/github-actions.md)中有可以直接复制的工作流。

<!-- en: b92d7eac7d -->
## 下一步

- [调试](debugging.md) - 当测试失败而你不明白原因时
- [项目命令行](../tools/project-cli.md#testing) - `onion test` 的全部规则
