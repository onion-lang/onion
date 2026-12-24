<!-- en: ab924c8e2d -->
# Onion para programadores de Java

Onion compila a los mismos archivos de clase que Java y llama directamente a las bibliotecas de Java. Esta página recoge lo que se escribe de otra forma y lo que te sorprenderá.

<!-- en: 8fb0c7f463 -->
## El mismo programa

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

No hay `public static void main`, ni punto y coma, ni una clase alrededor. Guárdalo como `totals.on` y ejecútalo con `onion totals.on`.

<!-- en: 642f8f234e -->
## Escritura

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
| `String::trim` como función | `String::trim` |
| `"a" + x + "b"` | igual, o `"a#{x}b"` |
| `import java.util.*;` | `import { java.util.* }` |
| `catch (IOException e)` | `catch e: IOException` |
| `try (var in = open()) { ... }` | `try (val in = open()) { ... }` |
| `class A extends B implements C` | `class A extends B conforms C` |

<!-- en: 8b3cfff351 -->
## Clases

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

- **El acceso es una sección, no una palabra en cada miembro.** Todo lo que sigue a `public:` es público. Los miembros anteriores a la primera sección son privados.
- **Los parámetros tras el nombre de la clase** son el constructor. Para otro constructor, escribe `def this(...) { ... }`.
- **No hay getters que escribir.** `class Point(val x: Int)` convierte `x` en un campo público. Para datos simples, usa un `record`.

<!-- en: 4ed66fb801 -->
## Lo que te sorprenderá

| En Java | En Onion |
|---|---|
| `==` compara referencias | `==` compara valores y admite `null` sin riesgo. `===` compara referencias |
| Cualquier referencia puede ser `null` | Solo `String?` puede serlo. El compilador te obliga a comprobarlo antes |
| Las excepciones comprobadas deben declararse | No hace falta declarar ni capturar ninguna excepción |
| `[1, 2]` no es una expresión | Es una `List[Int]` que puedes modificar. `["a": 1]` es un `Map` |
| `list.get(0)`, `map.get("a")` | `list[0]`, `map["a"]` |
| `list.stream().map(f).toList()` | `list.map(f)` |
| `if` y `switch` deciden qué hacer | `if`, `match` y `try` también son valores |
| Una lambda necesita una interfaz, como `BiFunction` | `(Int, Int) -> Int` también es un tipo |
| `? extends T` | No hay comodines. Una `List[Dog]` no es una `List[Animal]` |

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

Usar `name` como si no pudiera ser null es un error de compilación:

```onion
def lookup(id: Int): String? = if id == 1 { "ann" } else { null }
val name: String = lookup(2)
```

<!-- en: e08cb1f124 -->
## Usar bibliotecas de Java

Nombra la biblioteca, importa la clase y llámala. No hay que escribir ningún adaptador:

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

Onion no sabe si el valor que devuelve un método de Java puede ser null. Puedes usarlo enseguida, como en Java. Escribe el tipo con `?` cuando sepas que puede ser null.

<!-- en: cf5ff95241 -->
## Tus herramientas

| Usas | Aquí |
|---|---|
| `javac`, `java` | `onionc`, `onion` |
| Maven o Gradle | `onion.toml` con `onion build`, `onion test`, `onion package` |
| `mvn dependency:tree`, un plugin de bloqueo | `onion.lock`, que escribe la compilación |
| JUnit | `onion.test.FunSuite`. Consulta [Pruebas](testing.md) |
| Un IDE | [El servidor de lenguaje](../tools/language-server.md) |
| Un depurador | Cualquier depurador de la JVM. Consulta [Depuración](debugging.md) |

<!-- en: 7b1485e12e -->
## Siguientes pasos

- [Seguridad ante null](null-safety.md) y [Clases y objetos](classes-and-objects.md)
- [Shapes](shapes.md) - Leer JSON, registros de log y configuración como registros
- [Interoperabilidad con Java](java-interop.md)
