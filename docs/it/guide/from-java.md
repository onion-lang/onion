<!-- en: ab924c8e2d -->
# Onion per chi programma in Java

Onion produce gli stessi file di classe di Java e chiama direttamente le librerie Java. Questa pagina elenca che cosa si scrive in modo diverso e che cosa ti sorprenderà.

<!-- en: 8fb0c7f463 -->
## Lo stesso programma

```onion
record Order(customer: String, amount: Int)

def totals(orders: List[Order]): Map[String, Int] {
  val result: Map[String, Int] = [:]
  foreach o in orders {
    result[o.customer()] = result.getOrDefault(o.customer(), 0) + o.amount()
  }
  return result
}

val orders = [new Order("ann", 30), new Order("bob", 5), new Order("ann", 12)]
foreach (name, total) in totals(orders) { println("#{name}: #{total}") }
```
```text
ann: 42
bob: 5
```

Non c'è `public static void main`, non ci sono punti e virgola né una classe attorno. Salvalo come `totals.on` e avvialo con `onion totals.on`.

<!-- en: 642f8f234e -->
## Come si scrive

| Java | Onion |
|---|---|
| `final int n = 1;` / `int n = 1;` | `val n = 1` / `var n = 1` |
| `int`, `long`, `boolean` | `Int`, `Long`, `Boolean` |
| `List<String>` | `List[String]` |
| `String[] a = new String[3]` | `val a: String[] = new String[3]` |
| `int add(int a, int b) { return a + b; }` | `def add(a: Int, b: Int): Int = a + b` |
| `if (x > 0) { ... }` | `if x > 0 { ... }` |
| `for (var x : xs) { ... }` | `foreach x in xs { ... }` |
| `switch (v) { case 1 -> ...; default -> ... }` | `v match { case 1 => ... case _ => ... }` |
| `cond ? a : b` | `if cond { a } else { b }` |
| `(Dog) animal` | `animal as Dog` |
| `animal instanceof Dog` | `animal is Dog` |
| `Math.max(1, 2)`, `System.out` | `Math::max(1, 2)`, `System::out` |
| `String.class` | `String::class` |
| `String::trim` come funzione | `String::trim` |
| `"a" + x + "b"` | lo stesso, oppure `"a#{x}b"` |
| `import java.util.*;` | `import { java.util.* }` |
| `catch (IOException e)` | `catch e: IOException` |
| `try (var in = open()) { ... }` | `try (val in = open()) { ... }` |
| `class A extends B implements C` | `class A extends B conforms C` |

<!-- en: 8b3cfff351 -->
## Classi

```onion
interface Greeter {
  def greet(name: String): String
}

class Polite(title: String) conforms Greeter {
  val prefix: String = "Dear " + title
  var count: Int = 0
public:
  def greet(name: String): String {
    count += 1
    return "#{prefix} #{name} (#{count})"
  }
  static def formal(): Polite = new Polite("Dr.")
}

val g = Polite::formal()
println(g.greet("Ito"))
println(g.greet("Sato"))
```
```text
Dear Dr. Ito (1)
Dear Dr. Sato (2)
```

- **L'accesso è una sezione, non una parola su ogni membro.** Tutto ciò che segue `public:` è pubblico. I membri prima della prima sezione sono privati.
- **I parametri dopo il nome della classe** sono il costruttore. Per un altro costruttore, scrivi `def this(...) { ... }`.
- **Non ci sono getter da scrivere.** `class Point(val x: Int)` rende `x` un campo pubblico. Per semplici dati, usa un `record`.

<!-- en: 4ed66fb801 -->
## Che cosa ti sorprenderà

| In Java | In Onion |
|---|---|
| `==` confronta i riferimenti | `==` confronta i valori, e `null` non crea problemi. `===` confronta i riferimenti |
| Qualsiasi riferimento può essere `null` | Solo `String?` può esserlo. Il compilatore ti obbliga a controllarlo prima |
| Le eccezioni controllate vanno dichiarate | Nessuna eccezione va dichiarata o catturata per forza |
| `[1, 2]` non è un'espressione | È una `List[Int]` che puoi modificare. `["a": 1]` è una `Map` |
| `list.get(0)`, `map.get("a")` | `list[0]`, `map["a"]` |
| `list.stream().map(f).toList()` | `list.map(f)` |
| `if` e `switch` scelgono che cosa fare | `if`, `match` e `try` sono anche valori |
| Una lambda ha bisogno di un'interfaccia, come `BiFunction` | Anche `(Int, Int) -> Int` è un tipo |
| `? extends T` | Niente wildcard. Una `List[Dog]` non è una `List[Animal]` |

```onion
def lookup(id: Int): String? = if id == 1 { "ann" } else { null }

val name = lookup(2)
println(name ?: "nobody")            // a default
println(name?.length() ?: 0)         // a call only when it is there

val found = lookup(1)
if found != null { println(found.toUpperCase()) }   // found is a String in here

val words = ["pear", "fig", "apple"]
println(words.filter { w -> w.length > 3 }.map(String::toUpperCase).sorted())
```
```text
nobody
0
ANN
[APPLE, PEAR]
```

Usare `name` come se non potesse essere null è un errore di compilazione:

```onion
def lookup(id: Int): String? = if id == 1 { "ann" } else { null }
val name: String = lookup(2)
```

<!-- en: e08cb1f124 -->
## Usare le librerie Java

Indica la libreria, importa la classe e chiamala. Non c'è nessun wrapper da scrivere:

```onion
import {
  java.time.LocalDate
  java.util.concurrent.Executors
}

println(LocalDate::of(2026, 1, 31).plusMonths(1L))

val pool = Executors::newFixedThreadPool(2)
val answer = pool.submit(() -> 6 * 7)     // a lambda is a Callable where Java wants one
println(answer.get())
pool.shutdown()
```
```text
2026-02-28
42
```

Quando un metodo Java restituisce un valore, Onion non sa se può essere null. Puoi usarlo subito, come in Java. Se sai che può essere null, scrivi il tipo con `?`.

<!-- en: cf5ff95241 -->
## I tuoi strumenti

| Usi | Qui |
|---|---|
| `javac`, `java` | `onionc`, `onion` |
| Maven o Gradle | `onion.toml` con `onion build`, `onion test`, `onion package` |
| `mvn dependency:tree`, un plugin per bloccare le versioni | `onion.lock`, scritto dalla build |
| JUnit | `onion.test.FunSuite`. Vedi [Test](testing.md) |
| Un IDE | [Il language server](../tools/language-server.md) |
| Un debugger | Qualsiasi debugger per la JVM. Vedi [Debug](debugging.md) |

<!-- en: 7b1485e12e -->
## Passi successivi

- [Sicurezza rispetto a null](null-safety.md) e [Classi e oggetti](classes-and-objects.md)
- [Shape](shapes.md) - Leggere JSON, log e impostazioni in record
- [Interoperabilità con Java](java-interop.md)
