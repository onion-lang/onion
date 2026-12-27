# Onion for Java Programmers

Onion compiles to the same class files as Java and calls Java libraries directly. This page lists
what is spelled differently, and what will surprise you.

## The same program

<!-- onion-example: run -->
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
<!-- onion-output: stdout -->
```text
ann: 42
bob: 5
```

There is no `public static void main`, no semicolon and no class around it. Save it as `totals.on`
and start it with `onion totals.on`.

## Spelling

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
| `String.class`, `String[].class` | `String::class`, `String[]::class` |
| `String::trim` as a function | `String::trim` |
| `log::add`, `this::add` | `log::add`, `this::add` |
| `ArrayList::new`, `String[]::new` | `ArrayList::new`, `String[]::new` |
| `Named.super.hello()` | `Named.super.hello()` |
| `transient int cache;` | `transient var cache: Int = 0` |
| `"a" + x + "b"` | the same, or `"a#{x}b"` |
| `import java.util.*;` | `import { java.util.* }` |
| `catch (IOException e)` | `catch e: IOException` |
| `try (var in = open()) { ... }` | `try (val in = open()) { ... }` |
| `class A extends B implements C` | `class A extends B conforms C` |

## Classes

<!-- onion-example: run -->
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
<!-- onion-output: stdout -->
```text
Dear Dr. Ito (1)
Dear Dr. Sato (2)
```

- **Access is a section, not a word on each member.** Everything after `public:` is public. Members
  before the first section are private.
- **Parameters after the class name** are the constructor. For another constructor, write
  `def this(...) { ... }`.
- **There are no getters to write.** `class Point(val x: Int)` makes `x` a public field. For plain data,
  use a `record`.

## What will surprise you

| In Java | In Onion |
|---|---|
| `==` compares references | `==` compares values, and `null` is safe. `===` compares references |
| Any reference may be `null` | Only `String?` may. The compiler makes you check it first |
| Checked exceptions must be declared | No exception has to be declared or caught |
| `[1, 2]` is not an expression | It is a `List[Int]` you can change. `["a": 1]` is a `Map` |
| `list.get(0)`, `map.get("a")` | `list[0]`, `map["a"]` |
| `list.stream().map(f).toList()` | `list.map(f)` |
| `if` and `switch` choose what to do | `if`, `match` and `try` are also values |
| A lambda needs an interface, such as `BiFunction` | `(Int, Int) -> Int` is a type too |
| `? extends T` | No wildcards. A `List[Dog]` is not a `List[Animal]` |

<!-- onion-example: run -->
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
<!-- onion-output: stdout -->
```text
nobody
0
ANN
[APPLE, PEAR]
```

Using `name` as if it could not be null is an error at compile time:

<!-- onion-example: reject code=E0070 -->
```onion
def lookup(id: Int): String? = if id == 1 { "ann" } else { null }
val name: String = lookup(2)
```

## Using Java libraries

Name the library, import the class, and call it. There is no wrapper to write:

<!-- onion-example: run -->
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
<!-- onion-output: stdout -->
```text
2026-02-28
42
```

A Java method returns a value whose nullness Onion does not know. You can use it at once, as in
Java. Write the type with `?` when you know that it may be null.

## Your tools

| You use | Here |
|---|---|
| `javac`, `java` | `onionc`, `onion` |
| Maven or Gradle | `onion.toml` with `onion build`, `onion test`, `onion package` |
| `mvn dependency:tree`, a lock plugin | `onion.lock`, written by the build |
| JUnit | `onion.test.FunSuite`. See [Testing](testing.md) |
| An IDE | [The language server](../tools/language-server.md) |
| A debugger | Any JVM debugger. See [Debugging](debugging.md) |

## Next Steps

- [Null Safety](null-safety.md) and [Classes and Objects](classes-and-objects.md)
- [Shapes](shapes.md) - Reading JSON, logs and settings into records
- [Java Interoperability](java-interop.md)
