# Lambda Expressions

Lambda expressions provide a concise way to create anonymous functions in Onion.

## Lambda Syntax

Lambdas are written `(parameters) -> body`, where the body is either an
expression or a block:

```onion
// Expression body
val double = (x: Int) -> x * 2

// Bare single parameter (type inferred from the expected function type)
val triple: Int -> Int = x -> x * 3

// Multiple parameters
val add = (a: Int, b: Int) -> a + b

// Block body for multiple statements
val greet: () -> String = () -> { println("Hello!"); return "done"; }
```

### Trailing Lambdas

When a lambda is the last argument of a call, it can follow the call as a
brace block. Parameters go before `->` inside the braces, and a lambda with no
parameters needs no arrow at all: the block's last expression is its value.
This works on instance, static and unqualified calls, with or without an
argument list in between:

```onion
list.map { x -> x * 2 }
list.fold(0) { acc, x -> acc + x }
val f: Future[Int] = Future::async { compute() }
val g: Future[Int] = Future::async { -> compute() }   // same, with an explicit arrow
Timing::measure("step") { expensiveOperation() }
```

Parameters with defaults may be left out before the lambda, and arguments before it may be named:

```onion
def retry(times: Int, wait: Int = 100, body: () -> Int): Int = body()

retry(3) { 5 }               // retry(3, body = () -> 5)
retry(times = 3) { 5 }
```

An overload that takes the arguments in their written order comes first.

A parameter that is a record, a `Map.Entry`, a list or an array can be taken apart on the spot.
Parentheses mark the parts, and `_` ignores one:

```onion
val prices = ["tea", "milk"].zip([300, 200])
println(prices.map { (name, yen) -> "#{name}: #{yen}" })       // [tea: 300, milk: 200]
println(prices.fold(0) { total, (_, yen) -> total + yen })     // 500
println([1, 2].zip(prices).map { (n, (name, _)) -> "#{n}. #{name}" })   // [1. tea, 2. milk]
```

- `{ (a, b) -> ... }` takes **one** value of two parts. `{ a, b -> ... }` takes **two** values, as
  a map's own methods give: `ages.filter { name, age -> age > 20 }`.
- Using one where the other is needed is E0101, with a hint that shows the right form.
- `_` also stands for a whole parameter, as often as you like: `pages.map { _, _ -> 1 }`.

In a condition position -- the condition of `if`, `while` and `do ... while`,
the collection of `foreach ... in`, the scrutinee of `match`, the `for`
header -- a bare `{` is the statement block, so `if flag { ... }` and
`foreach x in xs { ... }` mean what they always did. Only the arrow form is a
lambda there; to pass an arrow-less lambda inside a condition, parenthesize
the call:

```onion
if xs.any { x -> x > 0 } { println("positive") }   // arrow form: a lambda
if (once { 1 }) == 1 { println("one") }             // parenthesized: a lambda
if ready { println("go") }                          // block of the if
```

Inside an argument list, or anywhere else a value is expected, a brace lambda
needs its arrow. `{ -> body }` is a zero-parameter lambda there, so a call
that takes two lambdas can still use the brace form for both. Without the
arrow, `{ "c" }` is a block whose value is `"c"`, not a lambda:

```onion
opt.fold({ -> "none" }, { s -> s.toUpperCase() })
val h: () -> Int = { -> 7 }
twice({ "c" })     // E0005: the argument is the String "c"
```

## Type Inference

When the target function type is known, parameter types can be omitted:

```onion
val add: (Int, Int) -> Int = (x, y) -> { return x + y; }
```

A collection's element type counts as the target too, in `m[key] = ...`, `xs[i] = ...` and `xs << ...`:

```onion
val commands: Map[String, (Int) -> Int] = [:]
commands["square"] = x -> x * x
val steps: List[(Int) -> Int] = []
steps << (x -> x + 1)
steps << { x -> x * 2 }     // the same, in braces
```

So does a list or a map of lambdas in a call, also beside another lambda:

```onion
def run(steps: List[(Int) -> Int], last: (Int) -> Int): Int =
  last(steps.fold(1) { n, step -> step(n) })

run([x -> x + 1, x -> x * 5], x -> x * 2)   // 20
```

A lambda also takes its parameter types from a function value beside it, after `?:`, in the other branch of an `if` or a
`match`, or in the same literal:

```onion
val filters: Map[String, (String) -> String] = ["upper": s -> s.toUpperCase()]
val filter = filters["trim"] ?: s -> s
println(filter("ok"))   // ok
```

Two lambdas that give the same type parameter are joined as the branches of an `if` are:

```onion
val r: Result[List[Int], String] = Result::ok([1, 2])
val xs = r.fold(e -> [], xs -> xs)              // List[Int]
val first = r.fold(e -> null, xs -> xs[0])      // Int?
val mean = r.fold(e -> 0, xs -> xs.sum() / 2.0) // Double
```

If the lambda has no explicit function type, the return type is inferred from its body:

```onion
val upper = (s: String) -> { return s.toUpperCase(); }
```

When no target function type is available, parameter types must be explicit.

A lambda also takes its parameter types from the other arguments, wherever they stand:

```onion
def check[T](test: T -> Boolean, make: () -> T): Boolean = test.call(make.call())
def chain[T, U](x: T, f: T -> U, g: U -> Boolean): Boolean = g.call(f.call(x))

check((n) -> n > 2) { 3 }                  // `make` gives an Int, so `n` is an Int
chain(3, (x) -> "n" + x) { s -> s.length() == 2 }   // `f` gives a String, so `s` is a String
```

The arguments still run in the order they are written.

## Calling Lambdas

Function values are called directly with function-call syntax:

```onion
val double = (x: Int) -> x * 2
println(double(21))   // 42
```

Under the hood a function value is an object implementing `onion.Function0` ..
`onion.Function10`, whose single method is `call`; `double(21)` compiles to
`double.call(21)`. Java code calls it by that name.

`andThen` and `compose` make one function out of two:

```onion
val trim: String -> String = s -> s.trim()
val size: String -> Int = s -> s.length()

println(trim.andThen(size)("  ab "))   // 2: trim first, then size
println(size.compose(trim)("  ab "))   // 2: the same, written the other way round
```

A parameter or local that holds a function comes before a function or method of the same name.
In a class, `this.f()` still calls the method.

Any value that is a function is called the same way, with the `(` on the same line:

```onion
def adder(n: Int): Int -> Int = x -> x + n
val steps: List[Int -> Int] = [adder(1), adder(10)]

println(adder(1)(2))             // 3
println(steps[1](5))             // 15
println(((x: Int) -> x * x)(7))  // 49

val table: Map[String, Int -> Int] = ["inc": adder(1)]
val name = "inc"
println(table[name](5))          // 6
```

So is a field that holds a function. A method or an extension method of that name comes first:

```onion
class Rule(val check: Int -> Boolean) { }

val even = new Rule(n -> n % 2 == 0)
println(even.check(4))           // true
```

A record's component that is a function is called as `task.run(3)` too. Use `?.` on a value that may be null:

```onion
record Task(name: String, run: Int -> Int)

def ask(task: Task?): Int? = task?.run(3)
println(ask(new Task("double", n -> n * 2)))   // 6
println(ask(null))                             // null
```

## Function Types

Lambdas can be typed using the arrow type syntax `(A, B) -> R`. For a single parameter, parentheses are optional (`A -> R`):

```onion
// Function with 0 parameters
val func0: () -> Int = () -> { return 42; }
val value: Int = func0()

// Function with 1 parameter
val func1: Int -> Int = (x: Int) -> { return x * 2; }
val doubled: Int = func1(10)

// Function with 2 parameters
val func2: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val sum: Int = func2(3, 7)
```

A function type may be put in parentheses. `(Int -> Int)` is `Int -> Int`, which reads better
after `as`:

```onion
val stored: Object = (x: Int) -> x * 2
val twice = stored as (Int -> Int)
println(twice(21))   // 42
```

### Void-Returning Functions

For side-effect-only lambdas, the return type can be written as `void` or `Unit`. At runtime these erase to `Object`, so the lambda body returns `null`:

```onion
def repeat(n: Int, block: () -> Unit): void {
  for var i: Int = 0; i < n; i = i + 1 {
    block()
  }
}

repeat(3, () -> { println("tick") })
```

Nothing takes the value of such a lambda, so the branches of a last `try`, `if` or `match`
need no common type. The same holds for a Java interface whose method returns `void`:

<!-- onion-example: fragment reason="Uses the function defined above" -->
```onion
repeat(1) { try { Integer::parseInt("x") } catch e: Exception { println("not a number") } }
```

Where the result is used, every branch must still give a value (`E0000`).

## Passing a Function or Method

Where a function is expected, its name is enough:

```onion
def twice(n: Int): Int = n * 2

println([1, 2].map(twice))        // [2, 4]
val f: Int -> Int = twice
[1, 2].forEach(println)
```

The name may be a function of this file, of another file or of an imported library, a method of the
class you are in, or a static method that you import. A variable of the same name comes first.

For a method of another class, write `Type::method`:

```onion
val nums = ["1", "2"].map(Json::parse)       // s -> Json::parse(s)
val names = [" a ", "b "].map(String::trim)  // (s: String) -> s.trim()
val ages = ["31", "7"].map(String::toInt)    // built-in and your own extension methods too
["x", "y"].forEach(IO::println)
val larger: (Int, Int) -> Int = Math::max
```

For a method of one object, write the object's name, or `this`, before `::`:

```onion
val seen: List[Int] = []
[1, 2, 3].forEach(seen::add)                 // n -> seen.add(n)

class Greeter(val greeting: String) {
public:
  def greet(name: String): String = greeting + ", " + name
  def all(names: List[String]): List[String] = names.map(this::greet)
}
```

`Type::new` makes an object, and `Type[]::new` an array:

```onion
import { java.util.*; java.util.stream.Collectors }

record User(name: String)

val users = ["ann", "bob"].map(User::new)                      // s -> new User(s)
val sorted = ["b", "a"].stream().collect(Collectors::toCollection(TreeSet::new))
val array: String[] = ["b", "a"].stream().toArray(String[]::new)
```

- A static method takes the function's arguments. An instance or extension method takes its receiver first.
- A static method is chosen when both kinds have the name.
- As a call's argument, the overload with the fewest parameters is used. Write a lambda for another one.
- The object must be in a `val`, a parameter or a field that never changes. For a `var`, write a lambda.
- A static field is still its value.
- A function without parameters is called where its value fits, and passed where a function is wanted:
  `retry(3, load)`, `val f: () -> Int = load`.
- `val f = String::trim` is E0004 and `val f = twice` is E0002, because nothing says which function
  type is meant.

## Java Functional Interfaces (SAM Conversion)

Lambdas convert to any Java interface with a single abstract method:

```onion
val r: Runnable = () -> println("ran")
new Thread(r).start()

val cmp: Comparator[Integer] = (a, b) -> (b as Int) - (a as Int)
Collections::sort(xs, cmp)

// Argument position works too
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

A variable that holds a function converts too:

```onion
val size: String -> Int = s -> s.length()
val sizes: Map[String, Int] = [:]
sizes.computeIfAbsent("abc", size)
val asJava: java.util.function.Function[String, Int] = size
```

The variable must be a `val`, or a parameter that is never assigned. Write `s -> f(s)` for a `var`.

### A Lambda in a Call That Is an Argument

A call such as `Comparator::comparing(p -> p.age())` does not know what `p` is. The method it is
passed to does, so no type is needed:

```onion
import { java.util.Comparator; java.util.stream.Collectors }

record Person(name: String, age: Int)

val people = [new Person("Ann", 41), new Person("Bob", 29)]
val oldest = Collections::max(people, Comparator::comparing(p -> p.age()))
val names = people.stream().collect(
  Collectors::groupingBy(p -> p.age() / 10, Collectors::mapping(p -> p.name(), Collectors::toList())))
```

A call without arguments takes its types from the call around it, too:
`val evens = [1, 2].stream().collect(Collectors::toList())` is a `List[Int]`.

A function's name says its types itself, so it works anywhere in such a call:
`Collectors::toMap(Person::name, Person::age, (a, b) -> a + b)`.

Java may pass null for a number. Ask for it as usual:
`counts.compute(word, (key, n) -> (n ?: 0) + 1)`.

In a chain nothing follows the first call to say it, so write the type once:
`Comparator::comparing((p: Person) -> p.age()).thenComparing(p -> p.name())`.

### Primitive Type Arguments

Onion boxes primitive type arguments at the generic-interface level, so
`Comparator[Int]` is represented as `Comparator[Integer]` internally. You can
still write the lambda parameters with their primitive types:

```onion
import { java.util.Comparator }

val cmp: Comparator[Int] = (a: Int, b: Int) -> a - b
Collections::sort(xs, cmp)

// The same lambda can be written directly at argument position.
Collections::sort(xs, (a: Int, b: Int) -> a - b)
```

The compiler matches the primitive parameter types against the boxed interface
signature and generates the necessary bridge method automatically. This also
works for primitive return types:

```onion
import { java.util.function.Supplier }

val s: Supplier[Int] = () -> 42
```

## Closures

Lambdas can capture variables from their enclosing scope:

### Simple Closure

```onion
val multiplier: Int = 10
val multiply: (Int) -> Int = (x: Int) -> { return x * multiplier; }

println(multiply(5))  // 50
```

### Mutable Closures

Closures can modify captured variables:

```onion
var count: Int = 0
val increment: () -> Int = () -> {
  count = count + 1
  return count;
}

println(increment())  // 1
println(increment())  // 2
println(increment())  // 3
```

### Counter Factory

```onion
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1
    return count;
  };
}

val counter1: () -> Int = makeCounter()
val counter2: () -> Int = makeCounter()

println(counter1())  // 1
println(counter1())  // 2
println(counter2())  // 1
println(counter1())  // 3
```

## Higher-Order Functions

Functions that accept lambdas as parameters:

### Filter Function

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def filter(items: List[String], predicate: (String) -> Boolean): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach item: String in items {
    if predicate(item) {
      result << item
    }
  }

  return result
}

val lines: List[String] = [
  "INFO: System started",
  "ERROR: Connection failed",
  "INFO: Processing data",
  "ERROR: Timeout"
]

val isError: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

val errors: List[String] = filter(lines, isError)
foreach error: String in errors {
  println(error)
}
// Output:
// ERROR: Connection failed
// ERROR: Timeout
```

### Map Function

```onion
import {
  java.util.ArrayList;
  java.util.List;
}

def map(items: List[String], transform: (String) -> String): List[String] {
  val result: ArrayList[String] = new ArrayList[String]()

  foreach item: String in items {
    result << transform(item)
  }

  return result
}

val words: List[String] = ["hello", "world", "onion"]
val toUpper: (String) -> String = (s: String) -> { return s.toUpperCase(); }

val upper: List[String] = map(words, toUpper)
foreach word: String in upper {
  println(word)
}
// Output:
// HELLO
// WORLD
// ONION
```

### Reduce Function

```onion
import { java.util.List; }

def reduce(items: List[Int], operation: (Int, Int) -> Int, initial: Int): Int {
  var accumulator: Int = initial

  foreach item: Int in items {
    accumulator = operation(accumulator, item)
  }

  return accumulator
}

val numbers: List[Int] = [1, 2, 3, 4, 5]
val sum: (Int, Int) -> Int = (acc: Int, n: Int) -> { return acc + n; }

val total: Int = reduce(numbers, sum, 0)
println(total)  // 15
```

## Practical Examples

### Line Filtering

```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

def filterFile(filename: String, predicate: (String) -> Boolean): void {
  val reader: BufferedReader = new BufferedReader(
    new FileReader(filename)
  )

  var line: String? = null
  while (line = reader.readLine()) != null {
    if predicate(line) {
      println(line)
    }
  }

  reader.close()
}

// Filter lines starting with ERROR
val errorFilter: (String) -> Boolean = (line: String) -> { return line.startsWith("ERROR"); }

filterFile("logfile.txt", errorFilter)
```

### Custom Sort Comparator

```onion
import {
  java.util.ArrayList;
  java.util.Collections;
  java.util.Comparator;
}

class LambdaComparator conforms Comparator[Object] {
  val compareFunc: (Object, Object) -> Int

  public:
    def this(func: (Object, Object) -> Int) {
      this.compareFunc = func
    }

    def compare(a: Object, b: Object): Int = compareFunc(a, b)
}

val list: ArrayList[String] = new ArrayList[String]()
list << "banana"
list << "apple"
list << "cherry"

val alphabetical: (Object, Object) -> Int = (a: Object, b: Object) -> {
  val s1: String = (a as String)
  val s2: String = (b as String)
  return s1.compareTo(s2);
}

val comparator: LambdaComparator = new LambdaComparator(alphabetical)
Collections::sort(list, comparator)

foreach item: Object in list {
  println((item as String))
}
// Output:
// apple
// banana
// cherry
```

### Event Handlers

```onion
import {
  javax.swing.JButton;
  java.awt.event.ActionListener;
  java.awt.event.ActionEvent;
}

class LambdaActionListener conforms ActionListener {
  val handler: (ActionEvent) -> Int

  public:
    def this(h: (ActionEvent) -> Int) {
      this.handler = h
    }

    def actionPerformed(event: ActionEvent): void {
      handler(event)
    }
}

val button: JButton = new JButton("Click me")

val onClick: (ActionEvent) -> Int = (event: ActionEvent) -> {
  println("Button was clicked!")
  return 0
}

val listener: LambdaActionListener = new LambdaActionListener(onClick)
button.addActionListener(listener)
```

## Lambda Best Practices

### Keep Lambdas Short

```onion
// Good: Simple, focused lambda
val isEven: (Int) -> Boolean = (n: Int) -> { return n % 2 == 0; }

// Bad: Complex lambda (use named function instead)
val complex: (Int) -> Int = (n: Int) -> {
  val temp: Int = n * 2
  val result: Int = temp + 10
  if result > 100 {
    return result / 2;
  } else {
    return result * 3;
  }
}
```

### Use Descriptive Variable Names

```onion
// Good
val filterErrors: (String) -> Boolean = (logLine: String) -> { return logLine.startsWith("ERROR"); }

// Bad
val f: (String) -> Boolean = (x: String) -> { return x.startsWith("ERROR"); }
```

### Avoid Side Effects When Possible

```onion
// Good: Pure function
val double: (Int) -> Int = (x: Int) -> { return x * 2; }

// Less ideal: Side effect
var count: Int = 0
val incrementCounter: () -> Int = () -> {
  count = count + 1  // Modifies external state
  return count
}
```

## Next Steps

- [Functions](functions.md) - Named functions and methods
- [Classes and Objects](classes-and-objects.md) - Object-oriented programming
- [Examples](../examples/functional.md) - Functional programming examples
