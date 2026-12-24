<!-- en: 5d810fdd78 -->
# Testen

`onion test` führt alle Dateien `tests/**/*_test.on` eines Projekts aus. Die Testbibliothek ist Teil von Onion, es ist also nichts hinzuzufügen.

<!-- en: 27ec686133 -->
## Ein erster Test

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

- Ein Test sieht die Klassen und Funktionen aus `src/` unter ihrem Namen.
- Ein Fehlschlag nennt die Zeile, zeigt sie und hält die anderen Tests nicht auf.
- `onion test cart` führt nur die Tests aus, deren Name `cart` enthält.
- Die letzte Zeile, `new CartSuite().run()`, ist nötig. Ohne sie wird die Datei als Fehler gemeldet.

<!-- en: 1b7fdeeca4 -->
## Prüfungen

| Aufruf | Besteht, wenn |
|---|---|
| `assertEquals(actual, expected)` | die Werte gleich sind; Listen, Records und Arrays nach Inhalt |
| `assertNotEquals(actual, other)` | sie es nicht sind |
| `assert(condition)`, `assert(condition, "message")` | die Bedingung wahr ist |
| `intercept(SomeException::class) { ... }` | der Block sie wirft; liefert die Exception |
| `fail("message")` | nie |

`assertEquals` nimmt zuerst den tatsächlichen Wert. Bei `Assert::equals(expected, actual)` für Skripte ist es umgekehrt.

<!-- en: c5aa7f20ba -->
## Ein Test für jeden Fall

`test` ist ein gewöhnlicher Aufruf, daher erzeugt eine Schleife viele Tests:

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

Jeder Name muss anders sein.

<!-- en: c21fb3cc83 -->
## Vorbereiten und aufräumen

Überschreiben Sie diese Methoden. Aufgeräumt wird auch dann, wenn ein Test fehlschlägt:

| Methode | Läuft |
|---|---|
| `beforeAll()`, `afterAll()` | einmal für die ganze Suite |
| `beforeEach()`, `afterEach()` | vor und nach jedem Test |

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
## Ersetzen, was ein Test nicht verwenden kann

Nehmen Sie die Uhr, das Netz oder einen kostenpflichtigen Dienst als Interface entgegen. Der Test übergibt sein eigenes:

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

Ein Interface mit einer einzigen Methode nimmt auch ein Lambda an: `price(300, "USD", c -> 150.0)`.

<!-- en: d2ee6ec47c -->
## Ein Webserver

Starten Sie ihn auf Port 0. Das System wählt dann einen freien Port, und Tests kommen sich nie in die Quere:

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

Legen Sie Ihre Routen in eine Funktion, die den Server entgegennimmt, etwa `def mount(server: Server.Instance)`. Dann teilen sich Programm und Tests die Routen. `onion new --web` legt ein so aufgebautes Projekt an.

<!-- en: 03c066d435 -->
## Regeln, die für jeden Wert gelten

Ein `static def`, das `Boolean` liefert und `ensures result` angibt, wird beim Kompilieren des Programms geprüft, mit Werten, die sich der Compiler ausdenkt:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean ensures result =
    Pt::text().parse(Pt::text().print(p)).get() == p
}
```

Verletzt ein einziger Wert die Regel, schlägt der Build fehl und zeigt ihn. Weitere Beispiele stehen unter [Shapes](shapes.md).

<!-- en: 30afb96b05 -->
## Arbeit im Hintergrund

Warten Sie mit einer Frist, damit ein Fehler den Test scheitern lässt und nicht aufhängt:

```onion
val answer = Future::async { 21 * 2 }
println(answer.awaitTimeout(1000L))
```
```text
42
```

<!-- en: 7a7c8731d3 -->
## Sehen, was die Tests auslassen

```bash
onion test --coverage
```

Das gibt den Anteil der ausgeführten Zeilen in `src/` aus und schreibt `target/coverage/index.html`. Die Seite markiert jede Zeile, die kein Test erreicht hat. Suchen Sie darin nach Lücken, und jagen Sie keiner Zahl nach. Was gezählt wird, steht unter [Projekt-CLI](../tools/project-cli.md#onion-test-coverage).

<!-- en: 702361d293 -->
## Bei jedem Push

`onion test --report-xml target/junit.xml` schreibt einen Bericht, den CI-Dienste lesen. Unter [Continuous Integration](../tools/github-actions.md) steht ein Workflow zum Kopieren.

<!-- en: b92d7eac7d -->
## Nächste Schritte

- [Debuggen](debugging.md) - Wenn ein Test fehlschlägt und Sie nicht sehen, warum
- [Projekt-CLI](../tools/project-cli.md#testing) - Alle Regeln von `onion test`
