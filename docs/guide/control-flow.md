# Control Flow

Onion provides several control flow constructs for conditionals, loops, and pattern matching.

## Conditional Statements

### Control Flow as Expressions

Control-flow forms are expressions. Blocks evaluate to the last expression, and `return`/`throw`/`break`/`continue` are typed as bottom (they never produce a value). Loops evaluate to `void`.

```onion
val label: String = if age >= 18 { "Adult" } else { "Minor" }
val fare: Int = 100 + if age >= 18 { 50 } else { 0 }   // an operand too; in a condition, parenthesize it

val word: String = {
  val base = "a"
  base + "!"
}
```

### If-Else

Basic conditional execution:

```onion
val age: Int = 18

if age >= 18 {
  println("Adult")
} else {
  println("Minor")
}
```

### If-Else If-Else

Multiple conditions:

```onion
val score: Int = 85

if score >= 90 {
  println("Grade: A")
} else if score >= 80 {
  println("Grade: B")
} else if score >= 70 {
  println("Grade: C")
} else if score >= 60 {
  println("Grade: D")
} else {
  println("Grade: F")
}
```

### Assignment in Conditions

You can assign and test in one expression:

```onion
import {
  java.io.BufferedReader;
  java.io.InputStreamReader;
}

val reader: BufferedReader = new BufferedReader(
  new InputStreamReader(System::in)
)

var line: String? = null
while (line = reader.readLine()) != null {
  println("Read: " + line)
}
```

## Loops

### While Loop

Execute while a condition is true:

```onion
var count: Int = 0
while count < 5 {
  println("Count: " + count)
  count = count + 1
}
```

Output:
```
Count: 0
Count: 1
Count: 2
Count: 3
Count: 4
```

### For Loop

Traditional C-style for loop:

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println(i)
}
```

Syntax: `for init; condition; update { body }`

### Do-While Loop

Executes the body at least once, checking the condition afterwards.
`continue` jumps to the check, `break` exits:

```onion
var i = 0
do {
  i = i + 1
} while i < 3
```

### Foreach Loop

Walk a list, an array, the characters of a String, or anything with an `iterator()`:

```onion
val fruits = ["apple", "banana", "cherry"]

foreach fruit: String in fruits {
  println("Fruit: " + fruit)
}
```

With collections:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "First"
list << "Second"
list << "Third"

foreach item: Object in list {
  println((item as String))
}
```

Ranges iterate without building an array — `a..b` is inclusive,
`a..<b` exclusive — and maps destructure into key/value pairs:

```onion
foreach i: Int in 0..<5 { println("" + i) }     // 0 1 2 3 4

val ages = ["alice": 30, "bob": 25]
foreach (name, age) in ages {
  println(name + " is " + age)
}
```

Dates, `Long`s and characters have ranges as well, and `in` asks whether a value lies in one:

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 2026-01-31, 2026-02-01
foreach c in 'a'..'e' { print(c) }                       // abcde
println(0.5 in 0.0..<1.0)                                // true
```

Other elements are taken apart too, when they are records, entries, lists or arrays:

```onion
record Point(x: Int, y: Int, z: Int)
foreach (x, y, z) in [new Point(1, 2, 3)] { println(x + y + z) }   // 6
foreach (key, value) in ["a=1", "b=2"].map { s -> s.split("=") } { println(key) }
foreach (i, (key, value)) in ["a": 1, "b": 2].toList.withIndex { println("#{i} #{key}") }
```

## Pattern Matching

### Match

Switch-style pattern matching with multiple values per case:

```onion
val day: Int = 3

day match {
  case 1 =>
    println("Monday")
  case 2 =>
    println("Tuesday")
  case 3 =>
    println("Wednesday")
  case 4 =>
    println("Thursday")
  case 5 =>
    println("Friday")
  case 6 | 7 =>
    println("Weekend")
  case _ =>
    println("Invalid day")
}
```

`match` can also produce a value:

```onion
val grade: String = score match {
  case 90..100 =>
    "A"
  case 80..<90 =>
    "B"
  case _ =>
    "F"
}
```

### Ranges

`case 90..100 =>` takes every value between the bounds, both included. `80..<90` leaves the end out.

```onion
def kind(c: Char): String = c match {
  case 'a'..'z' | 'A'..'Z' => "letter"
  case '0'..'9' => "digit"
  case _ => "other"
}

def level(load: Double): String = load match {
  case 0.0..<0.5 => "low"
  case 0.5..<0.9 => "busy"
  case _ => "full"
}
```

- The bounds are compared as `<=` and `<` do, so a `String` or a `LocalDate` works too: `case start..end =>`.
- A `null` is in no range.
- Ranges cover no type completely, so a `match` used as a value still needs `case _ =>`.

### Values That May Be Null

`case null =>` takes the null of a `T?`. The other cases have to cover the rest, as for a `T`:

```onion
def label(n: Int?): String = n match {
  case null => "none"
  case 0 => "zero"
  case k => "#{k + 1}"      // k is an Int here, not an Int?
}

def show(p: Pair[Int, String]?): String = p match {
  case null => "none"
  case Pair(id, name) => "#{id}: #{name.trim()}"
}
```

The same holds inside a record, once an earlier case without a guard has taken the null there:

```onion
def order(p: Pair[String?, String?]): Int = p match {
  case Pair(null, null) => 0
  case Pair(null, _) => -1
  case Pair(_, null) => 1
  case Pair(a, b) => a.compareTo(b)      // both are String, not String?
}
```

Without `case null =>` or `case _ =>`, a `match` on a `T?` is E0070.

### Multiple Values Per Case

Group multiple values in a single case:

```onion
val num: Int = (Math::random() * 10) as Int

num match {
  case 0 | 1 | 2 | 3 =>
    println("Low")
  case 4 | 5 | 6 =>
    println("Medium")
  case 7 | 8 | 9 =>
    println("High")
  case _ =>
    println("Other")
}
```

### Match with Expressions

```onion
val score: Int = 85
var grade: String? = null

score match {
  case 90..100 =>
    grade = "A"
  case 80..<90 =>
    grade = "B"
  case 70..<80 =>
    grade = "C"
  case _ =>
    grade = "F"
}

println("Grade: " + grade)
```

### Type Patterns, Destructuring and Guards

`match` also matches on types and record structure. A type pattern
binds a new name with the narrowed type in its branch:

```onion
o match {
  case s: String => println("string of length " + s.length())
  case i: Integer => println("int " + i)
  case _ => println("something else")
}
```

Records destructure positionally (`_` ignores a component), and `if`
adds a guard to any pattern:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Rect(w: Int, h: Int) conforms Shape

val shape: Shape = new Circle(12)
shape match {
  case Circle(r) if r > 10 => println("big circle")
  case Circle(r) => println("circle " + r)
  case Rect(w, _) => println("rect of width " + w)
}
```

Patterns nest, including type patterns, so a component can be narrowed in
place and used at the narrowed type:

```onion
sealed interface E {}
record Num(v: Int) conforms E
record Add(l: E, r: E) conforms E
record Wrap(x: Object)

e match {
  case Add(l, n: Num) => println("added " + n.v())  // n is a Num here
  case Add(l, r) => println("added something else")
  case n: Num => println("just " + n.v())
}

// Works for a component whose declared type is not a record, which a
// nested constructor pattern cannot express:
w match {
  case Wrap(s: String) => println(s.toUpperCase())
  case Wrap(o) => println("not a string")
}
```

A primitive works the same way, and the type of a component may be written for the reader:

```onion
record Line(name: String, count: Int)

def show(line: Line): String = line match {
  case Line(_, 0) => "none"
  case Line(name: String, n: Int) => name + " x" + n
}
```

A type that can never match, such as `n: Long` for an `Int`, is E0000.

A component can also be a value, compared with `==`: a literal, `null`,
`Color::RED`, or an expression such as `limit + 1`:

```onion
sealed interface Expr {}
record Lit(n: Int) conforms Expr
record Bin(op: String, l: Expr, r: Expr) conforms Expr

def eval(e: Expr): Int = e match {
  case Lit(n) => n
  case Bin("+", l, r) => eval(l) + eval(r)
  case Bin("*", l, r) => eval(l) * eval(r)
  case Bin(op, _, _) => throw new Exception("unknown operator: " + op)
}
```

- Such a case does not cover its record: without the last `case`, this `match` is E0042.
- Cases may cover a record together: `F(true, _)`, `F(false, true)` and `F(false, false)` need no `case _`.
- Give several values for one part with `|`: `case Bin("+" | "-", l, r) =>`. A choice binds no name.
- Name the value a pattern takes with `@`: `case all @ Bin(_, l, _) =>`. `all` is a `Bin` there. Put several choices in
  parentheses: `case Bin(op @ ("+" | "-"), l, r) =>`.
- Join whole patterns with `|` when they bind the same names: `case Add(l, r) | Sub(l, r) => [l, r]`.
- A name with a capital letter is compared too, when a constant, a value or a case has it: `case Paint(RED, n) =>`.
  A name that starts with a small letter, or that nothing has, is a new variable.

When the matched value's type is a `sealed` interface, the compiler
checks exhaustiveness (E0042) and lists any uncovered subtypes — a
`case _` is unnecessary once every case is handled.

A Map without the key, or a Java method, can still give `null` there. Such a `match` then throws a
`NullPointerException` when its value is used. Write `case null =>` where a value may be missing:

```onion
sealed interface Shape { record Circle(r: Int) conforms Shape; record Square(s: Int) conforms Shape }
val shapes: Map[String, Shape] = ["a": new Shape.Circle(1)]

def width(name: String): Int = shapes[name] match {
  case null => 0
  case Circle(r) => r * 2
  case Square(s) => s
}
```

### Matching Nested Java Types

A type pattern can name a nested Java class with dots, the way Java source
does: `Result.Ok`, `onion.Result.Ok`, `Map.Entry`. That is how the standard
library's own sum types are matched by case: `onion.Result` (`Ok`/`Err`),
`onion.Outcome` (`Ok`/`Bad`) and `onion.Option` (`Some`/`None`):

```onion
def describe(r: Result[Int, String]): String = r match {
  case o: Result.Ok => "ok " + (o.value() + 1)    // o: Result.Ok[Int, String]
  case e: Result.Err => "failed: " + e.error()
}
```

The binding recovers the scrutinee's type arguments, just as it does for an
Onion `enum`, so `o.value()` is an `Int` and `e.error()` a `String`. The three
interfaces are `sealed` Java interfaces, and the exhaustiveness check reads a
Java class's `permits` list too: leave out `Result.Err` above and the match is
E0042, with no `case _` needed once both cases are there. The same holds for a
sealed hierarchy in a jar of your own.

A nested class can also be imported by its dotted name, with or without an
alias, and then used by its simple name:

<!-- onion-example: fragment reason="Only the imports" -->
```onion
import {
  onion.Result.Ok
  onion.Result.Err as Failed
}
```

A dotted name is read the way Java reads it: the longest prefix that names a
top-level class wins, and the rest are member classes inside it, so
`a.b.C.D` is `D` inside class `a.b.C` before it is `C.D` inside class `a.b`.
An unknown member (`Result.Okk`) is E0003 with a suggestion from the outer
class's members (`did you mean: Result.Ok`).

Destructuring takes any record, including one from a compiled library, written with its
dotted name: `case Result.Ok(v) => v`.

In a `match`, the matched type says which `Ok` is meant, so its own cases need no qualifier:

```onion
def show(r: Result[Option[Int], String]): String = r match {
  case Ok(Some(n)) => "found " + n
  case Ok(None) => "nothing"
  case Err(message) => message
}
```

- This works for the types nested in the matched type, and for the fields of a record pattern.
- A type of that name in scope is taken instead when it is a case of the matched type.
- A case without fields may stand alone, also inside a record pattern: `case None =>`, `case Ok(None) =>`.
  Its full name works too: `case Option.None =>`.

### List Patterns

`[...]` takes a list or an array apart. `rest...` holds the elements that are left, as a new list:

```onion
def run(words: List[String]): String = words match {
  case [] => "nothing to do"
  case ["add", name] => "adding " + name
  case ["remove", names...] => "removing " + names.size
  case [command, _...] => "unknown command: " + command
}

println(run("add milk".split(" ").toList))  // adding milk

def sum(xs: List[Int]): Int = xs match {
  case [] => 0
  case [first, rest...] => first + sum(rest)
}
```

- Without `...` the number of elements has to fit.
- `...` may stand once, anywhere: `case [first, middle..., last] =>`. Write `_...` for elements you do not need.
- An element is any pattern: a value, `_`, `n: Int`, a record, a regex, another list. A name with a small letter is a new
  variable; `` `limit` `` compares.
- A regex names its groups there too: `case ["get", re"id=(\d+)" (id)] =>`.
- The compiler knows which lengths are left out. `[]` and `[_, _...]` together need no `case _`.
- To match on two values at once, put them in a list: `[a, b] match { case [true, _] => ...; case [_, _] => ... }`. Only that
  length counts. Use `new Pair(a, b)` with `case Pair(x, y) =>` when their types differ.
- For an `Object`, the case holds when the value is a list or an array.

### Regex Patterns

A regex literal is a first-class pattern: `case re"..." (g1, g2)` matches a
`String` subject against an **anchored** regex (the whole string must match)
and binds its capture groups as `String` locals. Guards can use the bound
groups:

```onion
request match {
  case re"GET (\S+) HTTP/(\S+)" (path, ver) => handleGet(path, ver)
  case re"POST (\S+)" (path) => handlePost(path)
  case re"(\d+)-(\d+)" (lo, hi) if Integer::parseInt(lo) < 20 => low(lo, hi)
  case re"PING" => pong()   // exact-match test
  case _ => bad()
}
```

Because the pattern is a literal, it is validated at compile time: a
malformed regex is E0059 and a capture-group / binding count mismatch is
E0060. The body is raw — `\d` needs no double escaping.

## Do Notation (Monadic Composition)

Do notation provides a clean syntax for chaining operations on monadic types like `Option`, `Result`, and `Future`. It desugars to `flatMap`/`map` calls.

### Basic Syntax

```onion
do[MonadType] {
  x <- expr1   // Bind: extract value from monad
  y <- expr2   // Chain multiple bindings
  yield result   // Return: wrap result in monad
}
```

### With Option

Chain operations that might fail:

```onion
def findUser(id: Int): Option[User] { /* ... */ }
def getEmail(user: User): Option[String] { /* ... */ }

val email: Option[String] = do[Option] {
  user <- findUser(42)
  email <- getEmail(user)
  yield email
}

// Equivalent to:
// findUser(42).flatMap((user) -> getEmail(user).map((email) -> email))
```

### With Result

Handle errors elegantly:

```onion
def parseNumber(s: String): Result[Int, String] { /* ... */ }
def divide(a: Int, b: Int): Result[Int, String] { /* ... */ }

val result: Result[Int, String] = do[Result] {
  x <- parseNumber("10")
  y <- parseNumber("2")
  z <- divide(x, y)
  yield z
}
```

### With Future

Compose async operations:

```onion
def fetchUser(id: Int): Future[User] { /* ... */ }
def fetchPosts(user: User): Future[List[String]] { /* ... */ }

val posts: Future[List[String]] = do[Future] {
  user <- fetchUser(42)
  posts <- fetchPosts(user)
  yield posts
}
```

### With List (Comprehensions)

`do[List]` iterates every combination of its bindings — a list
comprehension:

```onion
val pairs = do[List] {
  x <- [1, 2]
  y <- ["a", "b"]
  yield x + y
}
// [1a, 1b, 2a, 2b]
```

### Intermediate Values and Side Effects

A do block holds only `x <- expr` binds and a final `yield`. It has no `val`/`var` and no bare statements.

- To name an intermediate value, bind it: `doubled <- Option::some(x * 2)`.
- In `do[Result]`, `y <- Result::ok(e)` (or `Result::successful(e)`) is the same as `val y = e`; the block's error type then comes from its other binds. This applies only to `onion.Result`, not to a class of your own named `Result`.
- To run a side effect, put it in the `yield` block, before the result.

```onion
def parseNumber(s: String): Option[Int] = Option::some(JInteger::parseInt(s))
def validateRange(n: Int): Option[Int] = if n < 100 { Option::some(n) } else { Option::none() }

val result: Option[Int] = do[Option] {
  x <- parseNumber("21")
  doubled <- Option::some(x * 2)   // an intermediate value
  y <- validateRange(doubled)
  yield {
    println("Valid: " + y)         // a side effect
    y
  }
}
println(result.get())
```

Output:
```
Valid: 42
42
```

### Error Short-Circuiting

If any step fails, the entire do block short-circuits:

```onion
val result: Option[Int] = do[Option] {
  x <- Option::some(10)    // Success
  y <- Option::none()      // Fails here - short circuits
  z <- Option::some(30)    // Never executed
  yield x + y + z
}
// result is Option::none()
```

## Break and Continue

### Break Statement

Exit a loop early:

```onion
var i: Int = 0
while true {
  if i >= 5 {
    break
  }
  println(i)
  i = i + 1
}
```

### Continue Statement

Skip to the next iteration:

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  if i % 2 == 0 {
    continue  // Skip even numbers
  }
  println(i)  // Print odd numbers only
}
```

Output: `1 3 5 7 9`

### Labeled Break and Continue

A loop can carry a label — `name: while ...`, `name: for ...`,
`name: foreach ...`, or `name: do { ... } while ...` — and `break name` /
`continue name` (the label must be on the same line as `break`/`continue`)
targets that specific enclosing loop instead of the innermost one. This is
the only way to break out of, or continue, an outer loop from inside a
nested one. Referencing a label that isn't bound to any enclosing loop is
`[E0058]`.

`break name` exits the labeled loop entirely:

```onion
outer: for var i: Int = 0; i < 3; i = i + 1 {
  for var j: Int = 0; j < 3; j = j + 1 {
    if i == 1 && j == 1 {
      break outer
    }
    println(i + "," + j)
  }
}
```

Output:
```
0,0
0,1
0,2
1,0
```

`continue name` skips the rest of both loop bodies and goes straight to the
labeled loop's next iteration:

```onion
outer: for var i: Int = 0; i < 3; i = i + 1 {
  for var j: Int = 0; j < 3; j = j + 1 {
    if j == 1 {
      continue outer
    }
    println(i + "," + j)
  }
}
```

Output:
```
0,0
1,0
2,0
```

A labeled `break`/`continue` also unwinds correctly through any
`synchronized` blocks and `try` (including try-with-resources) that lie
between it and the labeled loop — monitors are exited and resources are
closed exactly as if control had left them normally.

## Exception Handling

### Try-Catch

Handle exceptions with try-catch blocks:

```onion
import { java.lang.NumberFormatException; }

val input: String = "not a number"

try {
  val number: Int = JInteger::parseInt(input)
  println("Parsed: " + number)
} catch e: NumberFormatException {
  println("Invalid number: " + e.getMessage())
}
```

### Multiple Catch Blocks

```onion
import {
  java.io.FileReader;
  java.io.FileNotFoundException;
  java.io.IOException;
}

try {
  val reader: FileReader = new FileReader("file.txt")
  // Use reader...
} catch e: FileNotFoundException {
  println("File not found: " + e.getMessage())
} catch e: IOException {
  println("IO error: " + e.getMessage())
}
```

### Multi-Catch

One handler for several exception types:

```onion
try {
  risky()
} catch e: IllegalArgumentException | IllegalStateException {
  println("bad state or argument: " + e.getMessage())
} catch e: Exception {
  println("anything else")
}
```

### Try-With-Resources

Resources declared in parentheses after `try` are closed automatically
when the block exits — normally or by exception. Multiple resources
close in reverse declaration order; `catch`/`finally` combine as usual:

```onion
import { java.io.* }

try (val reader = new BufferedReader(new FileReader("file.txt"))) {
  println(reader.readLine())
} catch e: IOException {
  println("IO error: " + e.getMessage())
}

try (val a = openA(); val b = openB()) {
  // b closes first, then a
}
```

The resource type needs a `close(): void` method (`AutoCloseable` /
`Closeable` from Java interop work directly).

### Accessing Exception Information

```onion
try {
  val result: Int = 10 / 0
} catch e: ArithmeticException {
  println("Error: " + e.getMessage())
  println("Type: " + e.getClass().getName())
}
```

## Control Flow Best Practices

### Early Return

Use early returns to reduce nesting:

```onion
def processData(data: String): Int {
  if data == null {
    return 0
  }

  if data.length() == 0 {
    return 0
  }

  // Process data...
  return data.length()
}
```

### Guard Clauses

Validate preconditions early:

```onion
def divide(a: Int, b: Int): Int {
  if b == 0 {
    println("Error: Division by zero")
    return 0
  }

  return a / b
}
```

### Avoid Deep Nesting

Prefer flat code over deeply nested conditions:

```onion
// Bad: Deep nesting
if condition1 {
  if condition2 {
    if condition3 {
      // Code here
    }
  }
}

// Good: Early returns or guard clauses
if !condition1 { return }
if !condition2 { return }
if !condition3 { return }
// Code here
```

## Next Steps

- [Functions](functions.md) - Function definitions and lambdas
- [Classes and Objects](classes-and-objects.md) - OOP in Onion
- [Examples](../examples/basic.md) - See control flow in action
