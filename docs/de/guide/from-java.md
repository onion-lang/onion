<!-- en: ab924c8e2d -->
# Onion für Java-Entwickler

Onion kompiliert zu denselben Klassendateien wie Java und ruft Java-Bibliotheken direkt auf. Diese Seite zeigt, was man anders schreibt und was Sie überraschen wird.

<!-- en: 8fb0c7f463 -->
## Dasselbe Programm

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

Es gibt kein `public static void main`, kein Semikolon und keine Klasse drumherum. Speichern Sie es als `totals.on` und starten Sie es mit `onion totals.on`.

<!-- en: 642f8f234e -->
## Schreibweise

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
| `String::trim` als Funktion | `String::trim` |
| `"a" + x + "b"` | genauso, oder `"a#{x}b"` |
| `import java.util.*;` | `import { java.util.* }` |
| `catch (IOException e)` | `catch e: IOException` |
| `try (var in = open()) { ... }` | `try (val in = open()) { ... }` |
| `class A extends B implements C` | `class A extends B conforms C` |

<!-- en: 8b3cfff351 -->
## Klassen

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

- **Der Zugriff ist ein Abschnitt, kein Wort an jedem Mitglied.** Alles nach `public:` ist öffentlich. Mitglieder vor dem ersten Abschnitt sind privat.
- **Parameter nach dem Klassennamen** sind der Konstruktor. Einen weiteren Konstruktor schreiben Sie als `def this(...) { ... }`.
- **Es sind keine Getter zu schreiben.** `class Point(val x: Int)` macht `x` zu einem öffentlichen Feld. Für reine Daten nehmen Sie einen `record`.

<!-- en: 4ed66fb801 -->
## Was Sie überraschen wird

| In Java | In Onion |
|---|---|
| `==` vergleicht Referenzen | `==` vergleicht Werte und kommt mit `null` zurecht. `===` vergleicht Referenzen |
| Jede Referenz kann `null` sein | Nur `String?` kann das. Der Compiler verlangt, dass Sie es vorher prüfen |
| Geprüfte Ausnahmen müssen deklariert werden | Keine Ausnahme muss deklariert oder gefangen werden |
| `[1, 2]` ist kein Ausdruck | Es ist eine veränderbare `List[Int]`. `["a": 1]` ist eine `Map` |
| `list.get(0)`, `map.get("a")` | `list[0]`, `map["a"]` |
| `list.stream().map(f).toList()` | `list.map(f)` |
| `if` und `switch` wählen, was zu tun ist | `if`, `match` und `try` sind auch Werte |
| Ein Lambda braucht ein Interface, etwa `BiFunction` | `(Int, Int) -> Int` ist auch ein Typ |
| `? extends T` | Keine Wildcards. Eine `List[Dog]` ist keine `List[Animal]` |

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

`name` so zu verwenden, als könnte es nicht null sein, ist ein Kompilierfehler:

```onion
def lookup(id: Int): String? = if id == 1 { "ann" } else { null }
val name: String = lookup(2)
```

<!-- en: e08cb1f124 -->
## Java-Bibliotheken verwenden

Bibliothek nennen, Klasse importieren, aufrufen. Ein Wrapper ist nicht nötig:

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

Bei einem Wert, den eine Java-Methode zurückgibt, weiß Onion nicht, ob er null sein kann. Sie können ihn wie in Java sofort verwenden. Schreiben Sie den Typ mit `?`, wenn Sie wissen, dass er null sein kann.

<!-- en: cf5ff95241 -->
## Ihre Werkzeuge

| Sie verwenden | Hier |
|---|---|
| `javac`, `java` | `onionc`, `onion` |
| Maven oder Gradle | `onion.toml` mit `onion build`, `onion test`, `onion package` |
| `mvn dependency:tree`, ein Lock-Plugin | `onion.lock`, vom Build geschrieben |
| JUnit | `onion.test.FunSuite`. Siehe [Testen](testing.md) |
| Eine IDE | [Der Language Server](../tools/language-server.md) |
| Ein Debugger | Jeder JVM-Debugger. Siehe [Debuggen](debugging.md) |

<!-- en: 7b1485e12e -->
## Nächste Schritte

- [Null-Sicherheit](null-safety.md) und [Klassen und Objekte](classes-and-objects.md)
- [Shapes](shapes.md) - JSON, Logs und Einstellungen in Records lesen
- [Zusammenspiel mit Java](java-interop.md)
