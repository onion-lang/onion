<!-- en: 5d810fdd78 -->
# Testes

`onion test` executa todos os arquivos `tests/**/*_test.on` de um projeto. A biblioteca de testes faz parte do Onion, então não há nada a acrescentar.

<!-- en: 27ec686133 -->
## Um primeiro teste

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

- Um teste enxerga as classes e funções de `src/` pelo nome.
- Uma falha cita a linha, mostra-a e não interrompe os outros testes.
- `onion test cart` executa só os testes cujo nome contém `cart`.
- A última linha, `new CartSuite().run()`, é necessária. Sem ela, o arquivo é relatado como erro.

<!-- en: 1b7fdeeca4 -->
## Verificações

| Chamada | Passa quando |
|---|---|
| `assertEquals(actual, expected)` | os valores são iguais; listas, registros e arrays, pelo conteúdo |
| `assertNotEquals(actual, other)` | não são iguais |
| `assert(condition)`, `assert(condition, "message")` | a condição é verdadeira |
| `intercept(SomeException::class) { ... }` | o bloco a lança; devolve a exceção |
| `fail("message")` | nunca |

`assertEquals` recebe primeiro o valor obtido. `Assert::equals(expected, actual)`, para scripts, recebe na ordem inversa.

<!-- en: c5aa7f20ba -->
## Um teste para cada caso

`test` é uma chamada comum, então um laço cria vários:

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

Cada nome precisa ser diferente.

<!-- en: c21fb3cc83 -->
## Preparar e limpar

Sobrescreva estes métodos. A limpeza é executada mesmo quando um teste falha:

| Método | É executado |
|---|---|
| `beforeAll()`, `afterAll()` | uma vez para a suíte |
| `beforeEach()`, `afterEach()` | antes e depois de cada teste |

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
## Substituir o que um teste não pode usar

Receba o relógio, a rede ou um serviço pago como uma interface. O teste passa a dele:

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

Uma interface com um só método também aceita uma lambda: `price(300, "USD", c -> 150.0)`.

<!-- en: d2ee6ec47c -->
## Um servidor web

Inicie-o na porta 0. O sistema então escolhe uma porta livre, e os testes nunca entram em conflito:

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

Coloque suas rotas em uma função que recebe o servidor, como `def mount(server: Server.Instance)`. Assim, o programa e os testes as compartilham. `onion new --web` cria um projeto organizado desse jeito.

<!-- en: 03c066d435 -->
## Regras que valem para todos os valores

Um `static def` que devolve `Boolean` e declara `ensures result` é verificado quando o programa é compilado, com valores que o compilador inventa:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean ensures result =
    Pt::text().parse(Pt::text().print(p)).get() == p
}
```

Se um único valor quebrar a regra, a compilação falha e o mostra. [Shapes](shapes.md) tem mais exemplos.

<!-- en: 30afb96b05 -->
## Trabalho em segundo plano

Espere com um limite, para que um erro faça o teste falhar em vez de deixá-lo travado:

```onion
val answer = Future::async { 21 * 2 }
println(answer.awaitTimeout(1000L))
```
```text
42
```

<!-- en: 7a7c8731d3 -->
## Ver o que os testes não cobrem

```bash
onion test --coverage
```

Isso imprime a proporção de linhas de `src/` que foram executadas e grava `target/coverage/index.html`. A página marca cada linha que nenhum teste alcançou. Use-a para achar lacunas, não para perseguir um número. A [CLI de projetos](../tools/project-cli.md#onion-test-coverage) diz o que é contado.

<!-- en: 702361d293 -->
## A cada push

`onion test --report-xml target/junit.xml` grava um relatório que os serviços de CI leem. [Integração contínua](../tools/github-actions.md) tem um fluxo de trabalho pronto para copiar.

<!-- en: b92d7eac7d -->
## Próximos passos

- [Depuração](debugging.md) - Quando um teste falha e você não vê por quê
- [CLI de projetos](../tools/project-cli.md#testing) - Todas as regras de `onion test`
