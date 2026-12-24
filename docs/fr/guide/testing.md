<!-- en: 5d810fdd78 -->
# Tests

`onion test` exécute tous les fichiers `tests/**/*_test.on` d'un projet. La bibliothèque de tests fait partie d'Onion ; il n'y a donc rien à ajouter.

<!-- en: 27ec686133 -->
## Un premier test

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

- Un test voit les classes et les fonctions de `src/` par leur nom.
- Un échec nomme la ligne, la montre et n'arrête pas les autres tests.
- `onion test cart` n'exécute que les tests dont le nom contient `cart`.
- La dernière ligne, `new CartSuite().run()`, est nécessaire. Sans elle, le fichier est signalé comme une erreur.

<!-- en: 1b7fdeeca4 -->
## Vérifications

| Appel | Réussit quand |
|---|---|
| `assertEquals(actual, expected)` | les valeurs sont égales ; listes, enregistrements et tableaux selon leur contenu |
| `assertNotEquals(actual, other)` | elles ne le sont pas |
| `assert(condition)`, `assert(condition, "message")` | la condition est vraie |
| `intercept(SomeException::class) { ... }` | le bloc la lève ; renvoie l'exception |
| `fail("message")` | jamais |

`assertEquals` prend d'abord la valeur obtenue. `Assert::equals(expected, actual)`, prévu pour les scripts, les prend dans l'autre sens.

<!-- en: c5aa7f20ba -->
## Un test pour chaque cas

`test` est un appel ordinaire ; une boucle en crée donc plusieurs :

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

Chaque nom doit être différent.

<!-- en: c21fb3cc83 -->
## Préparer et nettoyer

Redéfinissez ces méthodes. Le nettoyage a lieu même quand un test échoue :

| Méthode | S'exécute |
|---|---|
| `beforeAll()`, `afterAll()` | une fois pour la suite |
| `beforeEach()`, `afterEach()` | autour de chaque test |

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
## Remplacer ce qu'un test ne peut pas utiliser

Recevez l'horloge, le réseau ou un service payant sous forme d'interface. Le test passe la sienne :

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

Une interface à une seule méthode accepte aussi une lambda : `price(300, "USD", c -> 150.0)`.

<!-- en: d2ee6ec47c -->
## Un serveur web

Démarrez-le sur le port 0. Le système choisit alors un port libre, et les tests ne se gênent jamais :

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

Placez vos routes dans une fonction qui reçoit le serveur, comme `def mount(server: Server.Instance)`. Le programme et les tests les partagent alors. `onion new --web` crée un projet organisé ainsi.

<!-- en: 03c066d435 -->
## Des règles valables pour toutes les valeurs

Une `static def` qui renvoie `Boolean` et déclare `ensures result` est vérifiée à la compilation du programme, avec des valeurs inventées par le compilateur :

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean ensures result =
    Pt::text().parse(Pt::text().print(p)).get() == p
}
```

Si une seule valeur enfreint la règle, la compilation échoue et la montre. [Shapes](shapes.md) contient d'autres exemples.

<!-- en: 30afb96b05 -->
## Travail en arrière-plan

Attendez avec une limite, pour qu'une erreur fasse échouer le test au lieu de le bloquer :

```onion
val answer = Future::async { 21 * 2 }
println(answer.awaitTimeout(1000L))
```
```text
42
```

<!-- en: 7a7c8731d3 -->
## Voir ce que les tests oublient

```bash
onion test --coverage
```

Cette commande affiche la proportion de lignes de `src/` exécutées et écrit `target/coverage/index.html`. La page marque chaque ligne qu'aucun test n'a atteinte. Servez-vous-en pour trouver les manques, pas pour courir après un chiffre. La [CLI de projet](../tools/project-cli.md#onion-test-coverage) dit ce qui est compté.

<!-- en: 702361d293 -->
## À chaque push

`onion test --report-xml target/junit.xml` écrit un rapport que lisent les services de CI. [Intégration continue](../tools/github-actions.md) contient un workflow à copier.

<!-- en: b92d7eac7d -->
## Étapes suivantes

- [Débogage](debugging.md) - Quand un test échoue et que vous ne voyez pas pourquoi
- [CLI de projet](../tools/project-cli.md#testing) - Toutes les règles d'`onion test`
