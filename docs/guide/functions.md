# Functions

Functions in Onion allow you to encapsulate reusable code. Onion supports both named functions (methods) and anonymous functions (lambdas).

## Function Definitions

### Basic Function

Define functions with the `def` keyword:

```onion
def greet(name: String): String = "Hello, " + name + "!"

val message: String = greet("Alice")
println(message)  // "Hello, Alice!"
```

### Function with a Body of Several Lines

The last expression of the body is the value of the function, as in a lambda. `return` gives one earlier:

```onion
def grade(points: Int): String {
  if points < 0 { return "invalid" }
  val percent = points * 100 / 40
  if percent >= 80 { "good" } else { "fair" }
}

println(grade(35))  // good
```

- An `if` with an `else`, a `match` and a `try` give the last expression of the block that ran.
- A path that ends without a value, such as an `if` without an `else`, is E0067.

### Function with Multiple Parameters

```onion
def add(a: Int, b: Int): Int = a + b

val sum: Int = add(5, 3)
println(sum)  // 8
```

A long parameter list may break across lines: after `(`, after a `,` and before `)`.

```onion
def volume(
  width: Int,
  height: Int,
  depth: Int
): Int = width * height * depth

println(volume(2, 3, 4))  // 24
```

### Function with No Parameters

```onion
def getCurrentTime: String = "#{System::currentTimeMillis()}"

println(getCurrentTime())
```

### Function with No Return Value

A function that returns no value has the return type `void`:

```onion
def printMessage(msg: String): void {
  println("Message: " + msg)
}

printMessage("Hello")
```

### Default Parameter Values and Named Arguments

Parameters can declare defaults; call sites may omit them or pass
arguments by name (in any order). Both work for methods and
constructors:

```onion
def greet(name: String, greeting: String = "Hello"): String {
  return greeting + ", " + name
}

greet("kota")                  // Hello, kota
greet("kota", "Yo")            // Yo, kota
greet(greeting = "Hi", name = "kota")
```

A default is evaluated in the called method, each time an argument is omitted. It can use:
- the parameters declared before it: `def range(from: Int, to: Int = from + 10)`
- the receiver's fields and methods, including private ones: `def f(n: Int, m: Int = this.limit)`

A default that names its own or a later parameter is `E0002`.

A default belongs to the method the call resolves to when it compiles, not to the object's
class at run time:

```onion
class A {
public:
  def this {}
  def f(n: Int = 5): Int = n
}
class B extends A {
public:
  def this {}
  override def f(n: Int = 9): Int = n * 100
}

val b = new B()
val a: A = b
a.f()   // 500: A's default (5), then B's f
b.f()   // 900: B's default (9)
```

A subclass method with the same name never replaces an inherited default.

### Varargs

A trailing `Type...` parameter collects extra arguments into an array.
`xs...` hands over the elements of a list you already have:

```onion
def join(parts: String...): String {
  var r = ""
  foreach p: String in parts { r = r + p }
  return r
}

val rest = ["b", "c"]
join("a", "b", "c")   // "abc"
join("a", rest...)    // "abc"
```

- `xs...` is the last argument. `xs` is a `List`, a `Set`, a range, any other `Iterable`, or an array.
- It works with every `T...` parameter: a constructor's, an extension method's, or a Java method's, such as
  `String::format("%s-%s", parts...)`.
- Where there is no `T...` parameter, it is E0133.

A parameter before the `T...` may have a default. It is used when the call ends before it:

```onion
def log(text: String, level: Int = 1, tags: String...): String = "#{level} #{text} #{tags.length}"

log("up")                  // "1 up 0"
log("up", 2, "net", "db")  // "2 up 2"
```

A lambda in a varargs position converts to the element type, as anywhere else:

```onion
def runAll(tasks: Runnable...): void {
  foreach t: Runnable in tasks { t.run() }
}

runAll(() -> println("first"), () -> println("second"))
```

### Extension Methods

`extension` blocks add methods to existing types — including Java
classes — resolved statically at the call site:

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}

println("hello".shout())   // HELLO!
```

`this.` may be left out: `toUpperCase() + "!"` means the same. A local variable or a function of that name comes first.

A block declares its own type parameters after the keyword. They are in scope for the
receiver type and for every method, and a call infers them from the receiver:

```onion
extension[K, V] Map[K, V] {
  def firstKey(): K? {
    foreach e in this.entrySet() { return e.getKey() }
    return null
  }
}

val ages: Map[String, Int] = ["ann": 31]
val name: String? = ages.firstKey()   // K is String
```

- A bound is written as in a class: `extension[T extends Comparable[T]] List[T]`.
- A method may add its own: `def pairWith[U](u: U): Map[T, U]`.
- `extension[T] List[T]` beside `extension List[Int]` makes a call on a `List[Int]`
  ambiguous (E0006), as `extension List` beside it does.
- A library's extensions arrive with its module: `import { geo.text.* }`. A project's tests see
  those of its `src/` without an import, unless `src/` declares a module.

A receiver that is a type parameter stands for every value. One written with `?` also takes a null:

```onion
extension[T] T {
  def also(act: (T) -> void): T { act(this); return this }
}
extension String? {
  def orText(text: String): String = if this == null { text } else { "" + this }
}

val sorted = [3, 1].also { xs -> xs.sort() }.size   // still a List[Int] after `also`
val nick: String? = null
println(nick.orText("none"))                        // none
```

- A bound narrows the values: `extension[C extends Comparable[C]] C`. With `[T extends Object]`, a
  value that may be null needs its check first.
- A method that the class has itself wins, and still needs the null check.

A method named like an operator (`plus`, `minus`, `times`, `div`, `rem`) backs that operator, also for
a number on the left:

```onion
record Vec(x: Double, y: Double) {
public:
  def times(k: Double): Vec = new Vec(x * k, y * k)
}
extension Double {
  def times(v: Vec): Vec = v * this
}

println(2.0 * new Vec(1.0, 3.0))   // Vec(x=2.0, y=6.0)
```

`2 * v` finds the same method, as an `Int` is taken for a `Double`.

These extension methods ship with Onion and need no import. They are written in Onion
(`src/main/onion/onion/prelude/Prelude.on`):

| Call | Result |
|---|---|
| `(0..<10).step(3)` | `[0, 3, 6, 9]`: every n-th value of a range |
| `m.toList` on a `Map[K, V]` | `List[Map.Entry[K, V]]`, in the map's order |
| `arr.toList` on an `Int[]`, `Double[]`, ... | `List[Int]`, `List[Double]`, ... |
| `m.mapValues { ... }`, `m.filter { k, v -> ... }`, ... on a `Map[K, V]` | see [Map Methods](../reference/stdlib.md#map-methods) |
| `xs.groupBy { ... }`, `xs.countBy { ... }` on a `List[T]` | a `Map` from each key to its elements, or to their count |
| `a.union(b)`, `a.filter { ... }`, ... on a `Set[T]` | see [Set Methods](../reference/stdlib.md#set-methods) |
| `(1..5).map { ... }`, `it.foldl(0) { acc, x -> ... }`, ... on an `Iterable[T]` | see [Iterable Methods](../reference/stdlib.md#iterable-methods) |

An `extension` of your own with the same name takes precedence over them.

## Return Statements

### Explicit Return

Use `return` to exit a function early:

```onion
def max(a: Int, b: Int): Int {
  if a > b {
    return a
  }
  return b
}
```

### Expression Body

For concise functions, prefer an expression body using `=`:

```onion
def square(x: Int): Int = x * x
```

## Local Functions

A `def` inside a method, or inside any block, declares a function that only that block sees:

```onion
def total(xs: List[Int]): Int {
  var sum = 0
  def add(x: Int): void { sum += x }
  def fact(k: Int): Int {
    if k <= 1 { return 1 }
    return k * fact(k - 1)
  }
  foreach x in xs { add(fact(x)) }
  return sum
}
```

- It reads and assigns the locals around it (`sum` above).
- It may call itself. It is visible from its declaration to the end of the block.
- Functions declared one right after the other may call each other in any order
  ([example](#local-functions-that-call-each-other)).
- Inside the block it hides any function or method of the same name. Arguments it
  cannot take are a compile error; the outer function is not tried.
- It is a function value, so it can be passed on: `val f: (Int) -> Int = fact`.
- The parentheses are required, also with no parameters: `def now(): Long = ...`.
- Its last parameters may have default values: `def log(text: String, level: Int = 1): void { ... }`.
  A default value is computed at each call that leaves it out.
- Its arguments are given in order, not by name. It takes no varargs and no type parameters, but
  the enclosing method's type parameters are in scope.
- A self-call in return position is [a loop](#tail-recursion), as in a
  method: it does not grow the stack.

### Local functions that call each other

`sum` calls `atom`, which is declared after it:

```onion
def value(s: String): Int {
  var at = 0
  def sum(): Int {
    var n = atom()
    while at < s.length() && s[at] == '+' { at++; n += atom() }
    return n
  }
  def atom(): Int {
    if s[at] == '(' { at++; val n = sum(); at++; return n }
    at++
    return s[at - 1] - '0'
  }
  return sum()
}

println(value("1+(2+3)+4"))   // 10
```

This works for functions declared one right after the other. Another statement in between, such as
a `val`, ends the group: a function above it does not see one below it.

## Lambda Expressions

### Lambda Syntax

Anonymous functions use the `(params) -> { body }` syntax. Call a function value like any function, with `f(args)`:

```onion
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

val result: Int = double(5)  // 10
```

If the target function type is known, parameter types can be omitted:

```onion
val double: (Int) -> Int = (x) -> { return x * 2; }
```

When no explicit function type is provided, the return type is inferred:

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

### Lambda with Multiple Parameters

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

val sum: Int = add(3, 7)  // 10
```

### Lambda with No Parameters

```onion
val sayHello: () -> String = () -> { println("Hello!"); return "done"; }

sayHello()
```

### Lambda That Calls Itself

A `val` with a function type may use its own name inside the lambda:

```onion
val fact: (Int) -> Int = n -> if n <= 1 { 1 } else { n * fact(n - 1) }

println(fact(5))  // 120
```

The type is required. When a function named `fact` is already in reach, the call goes to that one.

## Closures

Lambdas can capture variables from their enclosing scope:

```onion
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1
    return count;
  };
}

val counter: () -> Int = makeCounter()
println(counter())  // 1
println(counter())  // 2
println(counter())  // 3
```

### Capturing Loop Variables

```onion
var i: Int = 0
val filter: (String) -> String = (line: String) -> {
  i = i + 1
  return line + " (line " + i + ")";
}

println(filter("First"))   // "First (line 1)"
println(filter("Second"))  // "Second (line 2)"
```

## Function Types

You can either use the `Function0` through `Function10` interfaces, or the arrow type syntax `(A, B) -> R` (for a single parameter, parentheses are optional: `A -> R`):

```onion
// Function with 1 parameter
val func1: Int -> Int = (x: Int) -> { return x * 2; }

// Function with 2 parameters
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }

// Function with no parameters
val func0: () -> Int = () -> { return 42; }
```

The number indicates the parameter count:
- `Function0` - No parameters
- `Function1` - One parameter
- `Function2` - Two parameters
- ... up to `Function10` - Ten parameters

## Higher-Order Functions

Functions that accept or return other functions:

```onion
def applyTwice(f: (Int) -> Int, value: Int): Int {
  val temp: Int = f(value)
  return f(temp)
}

val increment: (Int) -> Int = (x: Int) -> { return x + 1; }
val result: Int = applyTwice(increment, 5)  // 7
```

## Recursive Functions

Functions can call themselves:

```onion
def factorial(n: Int): Int {
  if n <= 1 {
    return 1
  }
  return n * factorial(n - 1)
}

println(factorial(5))  // 120
```

### Tail Recursion

**Tail Call Optimization:** Onion automatically optimizes tail-recursive functions by converting them to loops. This prevents stack overflow for deep recursion.

When compiling with `--verbose`, the compiler will log which methods are being optimized for tail recursion.

Tail-recursive functions can handle large recursion depths without stack overflow:

```onion
// Tail-recursive factorial with accumulator
def factorialTail(n: Int, acc: Int): Int {
  if (n <= 1) {
    return acc
  }
  return factorialTail(n - 1, n * acc)  // Tail call - optimized to loop
}

def factorial(n: Int): Int {
  return factorialTail(n, 1)
}

println(factorial(5))     // 120
println(factorial(1000))  // Works without stack overflow!
```

**What is tail recursion?** A recursive call is in "tail position" when it's the last operation before returning. The compiler automatically detects this pattern and converts the recursion to an efficient loop.

**Benefits:**
- Prevents `StackOverflowError` for deep recursion
- Constant stack space usage
- Performance equivalent to loops

**Limitations:**
- Direct self-recursion is optimized automatically; mutual recursion (two or more methods calling each other in tail position) is *not* detected automatically
- The recursive call must be in return position (no operations after the call)
- A [local function](#local-functions) is optimized too, and so is a [lambda that calls itself](#lambda-that-calls-itself)

### Mutual Recursion

Two methods that tail-call each other aren't picked up by the automatic detection above — each call targets a *different* method, so it never looks like "a method calling itself". Mark every method in the group `@TailRecursive` to opt in; the compiler merges them into a single state-machine method instead of a loop:

```onion
class Parity {
private:
  @TailRecursive
  def isEven(n: Int): Boolean {
    if n == 0 { return true }
    return isOdd(n - 1)
  }

  @TailRecursive
  def isOdd(n: Int): Boolean {
    if n == 0 { return false }
    return isEven(n - 1)
  }
public:
  def check(n: Int): Boolean = isEven(n)
}

println(new Parity().check(100000))  // true, no stack overflow
```

The group is only optimized when every member is `private`, shares the same return type and parameter types, and every tail call inside the group targets another member of the group. An annotated group that fails these requirements is not an error — the annotation is simply ineffective, and the compiler emits warning `W0016` to flag it at compile time instead of an eventual `StackOverflowError`. See [Tail Call Optimization](../compiler/tail-call-optimization.md#mutual-recursion-with-tailrecursive) for the full requirements.

## Method Overloading

Classes can have multiple methods with the same name but different parameter types:

```onion
class Calculator {
  public:
    def add(a: Int, b: Int): Int = a + b

    def add(a: Double, b: Double): Double = a + b

    def add(a: String, b: String): String = a + b
}

val calc: Calculator = new Calculator
println(calc.add(5, 3))           // 8
println(calc.add(2.5, 3.7))       // 6.2
println(calc.add("Hello", "!"))   // "Hello!"
```

Of several that fit, the most specific one is called, as in Java. `of(xs: List[E])` comes before a `of(x: T)` that takes anything:

```onion
class Sizes {
  public:
    static def of[T](x: T): String = "one value"
    static def of[E](xs: List[E]): String = "a list of #{xs.size}"
}

println(Sizes::of([1, 2]))   // a list of 2
println(Sizes::of("a"))      // one value
```

One that takes just the given arguments comes before one that fills in a default:

```onion
def pick(a: Int): String = "one"
def pick(a: Int, b: Int = 2): String = "two"

println(pick(1))      // one
println(pick(1, 3))   // two
```

A lambda goes to a parameter that is a function or a Java interface before one that is an `Object`:

```onion
import { java.util.function.Supplier }

class Cache {
  public:
    static def add(x: Object): String = "kept"
    static def add(x: Supplier[String]): String = "asked: " + x.get()
}

println(Cache::add(() -> "a"))   // asked: a
```

## Static Methods

Methods can be static (class-level) rather than instance-level:

```onion
class MathUtils {
  public:
    static def square(x: Int): Int = x * x

    static def cube(x: Int): Int = x * x * x
}

// Call static methods with ::
println(MathUtils::square(5))  // 25
println(MathUtils::cube(3))    // 27
```

## Function Examples

### Filter Function

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def filterLines(lines: List[String], predicate: (String) -> Boolean): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach line: String in lines {
    if predicate(line) {
      result << line
    }
  }

  return result
}

val startsWithError: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

val lines: List[String] = ["INFO: OK", "ERROR: Failed", "ERROR: Timeout"]
val errors: List[String] = filterLines(lines, startsWithError)
```

### Map Function

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def mapLines(lines: List[String], transform: (String) -> String): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach line: String in lines {
    result << transform(line)
  }

  return result
}

val toUpper: (String) -> String = (s: String) -> { return s.toUpperCase(); }

val lines: List[String] = ["hello", "world"]
val upper: List[String] = mapLines(lines, toUpper)
```

## Best Practices

### Single Responsibility

Each function should do one thing well:

```onion
// Good: Each function has a single purpose
def readFile(path: String): String { ... }
def parseData(content: String): Data { ... }
def validateData(data: Data): Boolean { ... }

// Bad: Function does too much
def processFile(path: String): Boolean {
  // Reads, parses, validates, and saves
  ...
}
```

### Descriptive Names

Use clear, descriptive function names:

```onion
// Good
def calculateTotalPrice(items: Item[]): Double { ... }
def isValidEmail(email: String): Boolean { ... }

// Bad
def calc(arr: Item[]): Double { ... }
def check(s: String): Boolean { ... }
```

### Keep Functions Short

Aim for functions that fit on one screen:

```onion
def processOrder(order: Order): Boolean {
  if !validateOrder(order) {
    return false
  }

  if !chargePayment(order) {
    return false
  }

  if !shipOrder(order) {
    return false
  }

  true
}
```

## Next Steps

- [Classes and Objects](classes-and-objects.md) - Methods in classes
- [Lambda Expressions](lambda-expressions.md) - Deep dive into lambdas
- [Examples](../examples/functional.md) - Functional programming examples
