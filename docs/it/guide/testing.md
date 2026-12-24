<!-- en: 5d810fdd78 -->
# Test

`onion test` esegue ogni file `tests/**/*_test.on` di un progetto. La libreria di test fa parte di Onion, quindi non c'è nulla da aggiungere.

<!-- en: 27ec686133 -->
## Un primo test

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

- Un test vede per nome le classi e le funzioni di `src/`.
- Un errore indica la riga, la mostra e non ferma gli altri test.
- `onion test cart` esegue solo i test il cui nome contiene `cart`.
- L'ultima riga, `new CartSuite().run()`, è necessaria. Senza, il file viene segnalato come errore.

<!-- en: 1b7fdeeca4 -->
## Verifiche

| Chiamata | Passa quando |
|---|---|
| `assertEquals(actual, expected)` | i valori sono uguali; liste, record e array per contenuto |
| `assertNotEquals(actual, other)` | non lo sono |
| `assert(condition)`, `assert(condition, "message")` | la condizione è vera |
| `intercept(SomeException::class) { ... }` | il blocco la lancia; restituisce l'eccezione |
| `fail("message")` | mai |

`assertEquals` prende prima il valore effettivo. `Assert::equals(expected, actual)`, per gli script, li prende nell'ordine inverso.

<!-- en: c5aa7f20ba -->
## Un test per ogni caso

`test` è una normale chiamata, quindi un ciclo ne crea molti:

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

Ogni nome deve essere diverso.

<!-- en: c21fb3cc83 -->
## Preparare e ripulire

Ridefinisci questi metodi. La pulizia viene eseguita anche quando un test fallisce:

| Metodo | Esecuzione |
|---|---|
| `beforeAll()`, `afterAll()` | una volta per la suite |
| `beforeEach()`, `afterEach()` | attorno a ogni test |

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
## Sostituire ciò che un test non può usare

Ricevi l'orologio, la rete o un servizio a pagamento come interfaccia. Il test passa la propria versione:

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

Un'interfaccia con un solo metodo accetta anche una lambda: `price(300, "USD", c -> 150.0)`.

<!-- en: d2ee6ec47c -->
## Un server web

Avvialo sulla porta 0. Il sistema sceglie allora una porta libera, così i test non entrano mai in conflitto:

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

Metti le route in una funzione che riceve il server, come `def mount(server: Server.Instance)`. Programma e test così le condividono. `onion new --web` crea un progetto organizzato in questo modo.

<!-- en: 03c066d435 -->
## Regole che valgono per ogni valore

Una `static def` che restituisce `Boolean` e dichiara `ensures result` viene controllata quando il programma è compilato, con valori inventati dal compilatore:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean ensures result =
    Pt::text().parse(Pt::text().print(p)).get() == p
}
```

Se un valore viola la regola, la build fallisce e lo mostra. [Shape](shapes.md) contiene altri esempi.

<!-- en: 30afb96b05 -->
## Lavoro in background

Attendi con un limite, così un errore fa fallire il test invece di bloccarlo:

```onion
val answer = Future::async { 21 * 2 }
println(answer.awaitTimeout(1000L))
```
```text
42
```

<!-- en: 7a7c8731d3 -->
## Vedere che cosa sfugge ai test

```bash
onion test --coverage
```

Stampa la percentuale di righe di `src/` che sono state eseguite e scrive `target/coverage/index.html`. La pagina segna ogni riga che nessun test ha raggiunto. Leggila per trovare le lacune, senza inseguire un numero. [CLI di progetto](../tools/project-cli.md#onion-test-coverage) spiega che cosa viene contato.

<!-- en: 702361d293 -->
## A ogni push

`onion test --report-xml target/junit.xml` scrive un report leggibile dai servizi di CI. [Integrazione continua](../tools/github-actions.md) ha un workflow da copiare.

<!-- en: b92d7eac7d -->
## Prossimi passi

- [Debug](debugging.md) - Quando un test fallisce e non capisci perché
- [CLI di progetto](../tools/project-cli.md#testing) - Tutte le regole di `onion test`
