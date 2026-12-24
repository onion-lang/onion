<!-- en: ab924c8e2d -->
# Onion pour les programmeurs Java

Onion compile vers les mêmes fichiers de classe que Java et appelle directement les bibliothèques Java. Cette page présente ce qui s'écrit autrement et ce qui vous surprendra.

<!-- en: 8fb0c7f463 -->
## Le même programme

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

Il n'y a ni `public static void main`, ni point-virgule, ni classe autour. Enregistrez-le sous `totals.on` et lancez-le avec `onion totals.on`.

<!-- en: 642f8f234e -->
## Écriture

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
| `String::trim` comme fonction | `String::trim` |
| `"a" + x + "b"` | pareil, ou `"a#{x}b"` |
| `import java.util.*;` | `import { java.util.* }` |
| `catch (IOException e)` | `catch e: IOException` |
| `try (var in = open()) { ... }` | `try (val in = open()) { ... }` |
| `class A extends B implements C` | `class A extends B conforms C` |

<!-- en: 8b3cfff351 -->
## Classes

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

- **L'accès est une section, pas un mot devant chaque membre.** Tout ce qui suit `public:` est public. Les membres placés avant la première section sont privés.
- **Les paramètres après le nom de la classe** forment le constructeur. Pour un autre constructeur, écrivez `def this(...) { ... }`.
- **Il n'y a pas de getters à écrire.** `class Point(val x: Int)` fait de `x` un champ public. Pour de simples données, utilisez un `record`.

<!-- en: 4ed66fb801 -->
## Ce qui vous surprendra

| En Java | En Onion |
|---|---|
| `==` compare les références | `==` compare les valeurs, sans risque avec `null`. `===` compare les références |
| Toute référence peut être `null` | Seul `String?` le peut. Le compilateur vous oblige à vérifier d'abord |
| Les exceptions vérifiées doivent être déclarées | Aucune exception n'a besoin d'être déclarée ou attrapée |
| `[1, 2]` n'est pas une expression | C'est une `List[Int]` modifiable. `["a": 1]` est une `Map` |
| `list.get(0)`, `map.get("a")` | `list[0]`, `map["a"]` |
| `list.stream().map(f).toList()` | `list.map(f)` |
| `if` et `switch` choisissent quoi faire | `if`, `match` et `try` sont aussi des valeurs |
| Une lambda a besoin d'une interface, comme `BiFunction` | `(Int, Int) -> Int` est aussi un type |
| `? extends T` | Pas de jokers. Une `List[Dog]` n'est pas une `List[Animal]` |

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

Utiliser `name` comme s'il ne pouvait pas être null est une erreur de compilation :

```onion
def lookup(id: Int): String? = if id == 1 { "ann" } else { null }
val name: String = lookup(2)
```

<!-- en: e08cb1f124 -->
## Utiliser des bibliothèques Java

Nommez la bibliothèque, importez la classe et appelez-la. Il n'y a aucun adaptateur à écrire :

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

Onion ne sait pas si la valeur renvoyée par une méthode Java peut être null. Vous pouvez l'utiliser tout de suite, comme en Java. Écrivez le type avec `?` quand vous savez qu'elle peut être null.

<!-- en: cf5ff95241 -->
## Vos outils

| Vous utilisez | Ici |
|---|---|
| `javac`, `java` | `onionc`, `onion` |
| Maven ou Gradle | `onion.toml` avec `onion build`, `onion test`, `onion package` |
| `mvn dependency:tree`, un plugin de verrouillage | `onion.lock`, écrit par le build |
| JUnit | `onion.test.FunSuite`. Voir [Tests](testing.md) |
| Un IDE | [Le serveur de langage](../tools/language-server.md) |
| Un débogueur | N'importe quel débogueur JVM. Voir [Débogage](debugging.md) |

<!-- en: 7b1485e12e -->
## Étapes suivantes

- [Sûreté face à null](null-safety.md) et [Classes et objets](classes-and-objects.md)
- [Shapes](shapes.md) - Lire du JSON, des journaux et des réglages dans des enregistrements
- [Interopérabilité avec Java](java-interop.md)
