<!-- en: ab924c8e2d -->
# Onion para quem programa em Java

Onion compila para os mesmos arquivos de classe que Java e chama bibliotecas Java diretamente. Esta página lista o que se escreve de outro jeito e o que vai surpreender você.

<!-- en: 8fb0c7f463 -->
## O mesmo programa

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

Não há `public static void main`, nem ponto e vírgula, nem uma classe em volta. Salve como `totals.on` e execute com `onion totals.on`.

<!-- en: 642f8f234e -->
## Escrita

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
| `String::trim` como função | `String::trim` |
| `"a" + x + "b"` | igual, ou `"a#{x}b"` |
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

- **O acesso é uma seção, não uma palavra em cada membro.** Tudo depois de `public:` é público. Os membros antes da primeira seção são privados.
- **Os parâmetros depois do nome da classe** são o construtor. Para outro construtor, escreva `def this(...) { ... }`.
- **Não há getters para escrever.** `class Point(val x: Int)` faz de `x` um campo público. Para dados simples, use um `record`.

<!-- en: 4ed66fb801 -->
## O que vai surpreender você

| Em Java | Em Onion |
|---|---|
| `==` compara referências | `==` compara valores e aceita `null` com segurança. `===` compara referências |
| Qualquer referência pode ser `null` | Só `String?` pode. O compilador obriga você a verificar antes |
| Exceções verificadas precisam ser declaradas | Nenhuma exceção precisa ser declarada ou capturada |
| `[1, 2]` não é uma expressão | É uma `List[Int]` que você pode alterar. `["a": 1]` é um `Map` |
| `list.get(0)`, `map.get("a")` | `list[0]`, `map["a"]` |
| `list.stream().map(f).toList()` | `list.map(f)` |
| `if` e `switch` decidem o que fazer | `if`, `match` e `try` também são valores |
| Uma lambda precisa de uma interface, como `BiFunction` | `(Int, Int) -> Int` também é um tipo |
| `? extends T` | Não há curingas. Uma `List[Dog]` não é uma `List[Animal]` |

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

Usar `name` como se não pudesse ser null é um erro de compilação:

```onion
def lookup(id: Int): String? = if id == 1 { "ann" } else { null }
val name: String = lookup(2)
```

<!-- en: e08cb1f124 -->
## Usando bibliotecas Java

Nomeie a biblioteca, importe a classe e chame. Não há nenhum adaptador a escrever:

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

O Onion não sabe se o valor devolvido por um método Java pode ser null. Você pode usá-lo na hora, como em Java. Escreva o tipo com `?` quando souber que ele pode ser null.

<!-- en: cf5ff95241 -->
## Suas ferramentas

| Você usa | Aqui |
|---|---|
| `javac`, `java` | `onionc`, `onion` |
| Maven ou Gradle | `onion.toml` com `onion build`, `onion test`, `onion package` |
| `mvn dependency:tree`, um plugin de lock | `onion.lock`, escrito pelo build |
| JUnit | `onion.test.FunSuite`. Veja [Testes](testing.md) |
| Uma IDE | [O servidor de linguagem](../tools/language-server.md) |
| Um depurador | Qualquer depurador da JVM. Veja [Depuração](debugging.md) |

<!-- en: 7b1485e12e -->
## Próximos passos

- [Segurança contra null](null-safety.md) e [Classes e objetos](classes-and-objects.md)
- [Shapes](shapes.md) - Ler JSON, logs e configurações como registros
- [Interoperabilidade com Java](java-interop.md)
