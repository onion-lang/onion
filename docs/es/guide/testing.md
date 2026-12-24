<!-- en: 5d810fdd78 -->
# Pruebas

`onion test` ejecuta todos los archivos `tests/**/*_test.on` de un proyecto. La biblioteca de pruebas forma parte de Onion, así que no hay nada que añadir.

<!-- en: 27ec686133 -->
## Una primera prueba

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

- Una prueba ve las clases y funciones de `src/` por su nombre.
- Un fallo nombra la línea, la muestra y no detiene las demás pruebas.
- `onion test cart` ejecuta solo las pruebas cuyo nombre contiene `cart`.
- La última línea, `new CartSuite().run()`, es necesaria. Sin ella, el archivo se notifica como error.

<!-- en: 1b7fdeeca4 -->
## Comprobaciones

| Llamada | Se supera cuando |
|---|---|
| `assertEquals(actual, expected)` | los valores son iguales; listas, registros y arrays, por contenido |
| `assertNotEquals(actual, other)` | no lo son |
| `assert(condition)`, `assert(condition, "message")` | la condición es verdadera |
| `intercept(SomeException::class) { ... }` | el bloque la lanza; devuelve la excepción |
| `fail("message")` | nunca |

`assertEquals` recibe primero el valor obtenido. `Assert::equals(expected, actual)`, pensado para scripts, los recibe al revés.

<!-- en: c5aa7f20ba -->
## Una prueba por cada caso

`test` es una llamada corriente, así que un bucle crea muchas:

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

Cada nombre debe ser distinto.

<!-- en: c21fb3cc83 -->
## Preparar y limpiar

Redefine estos métodos. La limpieza se ejecuta aunque falle una prueba:

| Método | Se ejecuta |
|---|---|
| `beforeAll()`, `afterAll()` | una vez para todo el conjunto |
| `beforeEach()`, `afterEach()` | antes y después de cada prueba |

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
## Sustituir lo que una prueba no puede usar

Recibe el reloj, la red o un servicio de pago como una interfaz. La prueba pasa la suya:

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

Una interfaz con un solo método también acepta una lambda: `price(300, "USD", c -> 150.0)`.

<!-- en: d2ee6ec47c -->
## Un servidor web

Arráncalo en el puerto 0. El sistema elige entonces un puerto libre, así que las pruebas nunca chocan:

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

Pon tus rutas en una función que reciba el servidor, como `def mount(server: Server.Instance)`. Así las comparten el programa y las pruebas. `onion new --web` crea un proyecto organizado de este modo.

<!-- en: 03c066d435 -->
## Reglas que se cumplen para todos los valores

Un `static def` que devuelve `Boolean` y declara `ensures result` se comprueba al compilar el programa, con valores que inventa el compilador:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean ensures result =
    Pt::text().parse(Pt::text().print(p)).get() == p
}
```

Si un solo valor rompe la regla, la compilación falla y lo muestra. [Shapes](shapes.md) tiene más ejemplos.

<!-- en: 30afb96b05 -->
## Trabajo en segundo plano

Espera con un límite, para que un error haga fallar la prueba y no la deje colgada:

```onion
val answer = Future::async { 21 * 2 }
println(answer.awaitTimeout(1000L))
```
```text
42
```

<!-- en: 7a7c8731d3 -->
## Ver lo que las pruebas no cubren

```bash
onion test --coverage
```

Esto imprime la proporción de líneas de `src/` que se ejecutaron y escribe `target/coverage/index.html`. La página marca cada línea a la que no llegó ninguna prueba. Úsala para encontrar huecos, no para perseguir una cifra. La [CLI de proyectos](../tools/project-cli.md#onion-test-coverage) explica qué se cuenta.

<!-- en: 702361d293 -->
## En cada push

`onion test --report-xml target/junit.xml` escribe un informe que leen los servicios de CI. [Integración continua](../tools/github-actions.md) tiene un flujo de trabajo listo para copiar.

<!-- en: b92d7eac7d -->
## Próximos pasos

- [Depuración](debugging.md) - Cuando una prueba falla y no ves por qué
- [CLI de proyectos](../tools/project-cli.md#testing) - Todas las reglas de `onion test`
