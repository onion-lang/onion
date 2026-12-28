---
name: onion
description: How to write, check, run, test and debug Onion, a statically typed JVM language with .on source files. Use before writing or changing any .on file or onion.toml, and when an `onion` or `onionc` command fails. Onion looks like Scala, Kotlin and Java but differs from all three.
---

# Writing Onion

Do not guess from Java, Scala or Kotlin: ask the tools. Each answers in under a second or two.

1. **Look up** a method with `members` (such as `List[Int]`, or `Files` with `static`) and anything else
   with `docs`, before using a name you have not seen in this project.
2. **Check** after each edit. The plugin may do it for you: errors after an edit are from `onion check`.
   Fix them all in one edit; the hint in the message usually shows what to write.
3. **Run** with `run`, and test with `test`.
4. **A wrong result or an exception:** call `debug`, which shows the variables, instead of adding `println`.

| MCP tool | Command line |
|---|---|
| `check` | `onion check [path...]`; without a path, the whole project |
| `run` | `onion file.on [args]`; in a project `onion run [-- args]` |
| `test` | `onion test [name...]` |
| `debug` | `onion debug [--at 12] [--trace total] file.on` |
| `explain` | `onion explain E0000` |
| `members`, `docs` | none: read https://github.com/onion-lang/onion/tree/main/docs |

If `onion` is not installed, ask the user before installing it. It needs Java 17 or later:
`curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh`

## The language on one page

This program runs as it is. It shows the parts that differ most from Java, Scala and Kotlin.

```onion
import {
  java.time.LocalDate
  java.util.concurrent.ConcurrentHashMap as Table
}

// Values. Types are inferred; `var` can change.
val name: String = "Onion"
var count = 0
val big = 42L
val maybe: String? = System::getenv("HOME")       // `?`: may be null
val home = maybe ?: "/tmp"                        // a default instead of null
val length = maybe?.length()                      // null when maybe is null
println("#{name} has #{count + 1} user in #{home}, #{length}")

// Control flow: no parentheses around the condition. `if` and `match` are also expressions.
val size = if big > 10L { "large" } else if big > 5L { "medium" } else { "small" }
foreach i in 1..3 { count += i }
for var i: Int = 0; i < 3; i++ { if i == 1 { continue } }
while count > 0 { count -= 1 }

// Collections. A List and a Map read and write with [].
val xs = [3, 1, 2]
val ages = ["ann": 31, "bob": 25]
val none: Map[String, Int] = [:]
println(xs[0] + xs.size)
println(xs.map { x -> x * 2 }.filter { x -> x > 2 }.sorted())
foreach (person, age) in ages { println(person + " " + age) }
val table = new Table[String, Int]()

// Functions. The last expression of a body is its value; `return` gives one earlier.
def add(a: Int, b: Int = 1): Int = a + b
def sign(n: Int): String {
  if n < 0 { return "-" }
  "+"
}
val twice: Int -> Int = x -> x * 2
println(add(b = 5, a = twice(2)) + sign(-1))

// Types. A member section starts with `public:` or `private:`; before it, members are private.
interface Greeter { def greet(who: String): String }
class Polite(val prefix: String) conforms Greeter {
  var used: Int = 0
public:
  def greet(who: String): String {
    used += 1
    return prefix + ", " + who
  }
  static def standard(): Polite = new Polite("Hello")
}
println(Polite::standard().greet("Ann"))

// Records have accessor methods. An enum with `case`s is a closed set of records.
record Point(x: Int, y: Int)
println(new Point(1, 2).copy(y = 9).y())
enum Shape {
  case Circle(radius: Double)
  case Square(side: Double)
}
def area(s: Shape): Double = s match {
  case Circle(r) => 3.14 * r * r
  case q: Square => q.side() * q.side()
}
def word(n: Int): String = n match {
  case 1 | 2 => "few"
  case _ => "many"
}
def kind(v: Object?): String = v match {
  case s: String if s.isEmpty() => "empty"
  case s: String => s
  case _ => "other"
}
println(area(new Circle(1.0)) + kind("text") + word(2))

// Errors.
try {
  println(Integer::parseInt("x"))
} catch e: NumberFormatException {
  println("not a number: " + e.getMessage())
} finally { println(LocalDate::of(2026, 1, 2)) }

// JSON, read into a typed value.
record User(name: String, tags: List[String]) { shape doc = json }
User::doc().parse("{\"name\": \"ann\", \"tags\": [\"a\"]}") match {
  case ok: Outcome.Ok => println(ok.value().name())
  case bad: Outcome.Bad => println(bad.defects())
}

// Files. The other modules are listed in reference/stdlib.
if Files::exists("data.csv") { println(file"data.csv".csvRows()) }
```

### Contracts: let the compiler prove it

For logic that must be right, state it and compile with `onionc --contracts verify file.on`.
You write every clause; the message names the one that is missing, or values that break one.

```onion
@Verified                                   // each public method must settle its outcome
class Account {
  var held: Int = 0
  invariant held >= 0
public:
  def balance(): Int ensures result == held = held
  def add(n: Int): void
    requires 0 < n && n <= 1000000 - balance()
    ensures balance() == old(balance()) + n
  { held += n }
}
def root(n: Int): Int
  requires 0 <= n && n <= 1000000
  ensures 0 <= result && result <= 1000
  ensures result * result <= n && n < (result + 1) * (result + 1)
{
  var r = 0
  while (r + 1) * (r + 1) <= n
    invariant 0 <= r && r <= 1000 && r * r <= n
  { r++ }
  return r
}
def fill(xs: Int[], v: Int): void
  ensures (0..<xs.length).all { i -> xs[i] == v }
{
  for var i: Int = 0; i < xs.length; i++
    invariant (0..<i).all { j -> xs[j] == v }
  { xs[i] = v }
}
```

- A method that reorders an array promises to lose nothing: `ensures xs.toList.sorted() == old(xs.toList.sorted())`.
- State what a caller sees, through public methods. Do not copy the body into the clause.
- `Int` overflow counts: bound the inputs in `requires`, and no more tightly than needed.
- Never weaken a clause, or add `@Loose` or `@Trusted`, only to make an error go away. Tell the user.

### Common mistakes

| Wrong | Onion |
|---|---|
| `if (x > 0) { }`, `switch`, `x ? a : b` | `if x > 0 { }`, `x match { case ... => ... }`, `if x { a } else { b }` |
| `List<String>`, `int`, `String \| null` | `List[String]`, `Int`, `String?` |
| `Files.readText(p)`, `System.out` | `Files::readText(p)`, `System::out` |
| `(String) x`, `x as String.length()` | `(x as String).length()` |
| `x => x * 2` in a lambda | `x -> x * 2`; `=>` belongs to `case` |
| `list.stream().map(f).collect(...)` | `list.map(f)` |
| `"$name"`, `"${name}"` | `"#{name}"` |
| `class A : B`, `implements I` | `class A extends B conforms I` |
| `A(int x) { }` as a constructor | `def this(x: Int) { }` |
| `point.x` on a record | `point.x()` |
| `x ?? y` | `x ?: y` |
| `import java.util.*;` | `import { java.util.* }` |
