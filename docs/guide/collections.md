# Collections

Onion uses the Java collection classes directly and adds literals,
pipelines and range iteration on top.

## List Literals

```onion
val xs = [1, 2, 3]          // java.util.List (mutable ArrayList)
val empty = []
xs[0]                        // indexed read
xs[1] = 42                   // indexed write
xs[2] += 1                   // compound assignment
xs + [4, 5]                  // a new list; xs itself stays as it is
[0] * 9                      // a new list of nine zeros
xs << 6 << 7                 // adds both to xs itself
```

`+` also takes a list of a subtype: a `List[Shape]` and a `List[Circle]` make a `List[Shape]`.
A `List[Circle]` and a `List[Square]` make a list of what both are, again a `List[Shape]`.

A literal that mixes types you declared holds what they share: `[new Circle(1), new Square(2)]` is a
`List[Shape]`. When they share only `Object` or a Java type, as in `["a", 1]`, it is a `List[Object]`.

Literals side by side share one element type: `[["a", 1], ["b", null]]` is a `List[List[Object?]]`, so
`xs[1].size` works. A list in a variable keeps its own type.

A declared type also widens the numbers inside: `val xs: List[Double] = [1, 2.5]` holds `1.0` and `2.5`,
and `xs.add(3)` adds `3.0`. Without a declaration:

- A whole-number literal takes the type of the numbers beside it: `[1, 2.5]` is a `List[Double]`.
- A variable keeps its own type: with `val n = 1`, `[n, 2.5]` is a `List[Object]`. So do the values of a
  map, such as `["lines": 1, "total": 2.5]`.
- A `Result[Int, String]` beside a `Result[User, String]` makes a `List[Result[Object, String]]`. The same goes for
  `Option`, `Outcome`, `Future` and `Pair`.

A comma may stand after the last element. Over several lines, each line then has the same form, and
adding one changes only one line. Arguments, parameters, record components, map entries and type
arguments take it too:

```onion
record Server(
  host: String,
  port: Int = 80,
)

val servers = [
  new Server("a"),
  new Server("b", port = 8080),
]
println(servers.size)   // 2
```

## Map Literals

```onion
val ages = ["alice": 12, "bob": 34]   // insertion-ordered LinkedHashMap
val none = [:]                        // empty map
ages.get("alice")                     // 12
ages["alice"]                         // 12  — index read (same as get)
ages["carol"] = 9                     // index assignment (compiles to put)
ages["alice"] += 1                    // compound assignment through the index
foreach k: String in ages.keySet() { println(k) }
```

## Sets

A set is written as a list with `toSet`. Its elements take the type that is expected of the set:

```onion
val primes = [2, 3, 5].toSet          // Set[Int], in this order
val ids: Set[Long] = [1, 2].toSet
val seen: Set[String] = [].toSet      // empty, and you can add to it
seen << "a"
println(3 in primes)                  // true
```

## Empty Literals

`[]` and `[:]` have no element types of their own, so the compiler takes
the type from the surrounding context — `val` declarations, returns, field
initializers, and **argument position**, where the expected parameter type
supplies the element types:

```onion
import {
  java.util.List
  java.util.Map
}

def size(xs: List[String]): Int = xs.size()
def count(m: Map[String, Integer]): Int = m.size()

size([])      // 0  - [] takes the List[String] parameter type
count([:])    // 0  - [:] takes the Map[String, Integer] parameter type
```

The expected type also reaches into **branch and operand positions**, so an
empty literal in an `if`/`else` or `match` branch, a `try`/`catch` branch, the
right operand of `?:`, or a `do` block's `yield` infers its element type instead
of failing:

```onion
def pick(b: Boolean): List[Int] = if b { [] } else { [1] }   // [] is List[Int]
def orEmpty(o: List[Int]?): List[Int] = o ?: []              // [] is List[Int]
```

A `fold` may start from an empty literal, too. The lambda says what it holds:

```onion
val doubled = [1, 2].fold([]) { acc, x -> acc + [x * 2] }                 // List[Int]
val sizes = ["a", "bc"].fold([:]) { acc, w -> acc + [w: w.length()] }    // Map[String, Int]
```

It may also start from one case of a sealed type. The result has the type the lambda gives:

```onion
sealed interface State { record Empty() conforms State; record Total(n: Int) conforms State }
def add(s: State, n: Int): State = s match {
  case State.Empty() => new State.Total(n)
  case State.Total(k) => new State.Total(k + n)
}
val end = [1, 2].fold(new State.Empty()) { s, n -> add(s, n) }    // State
```

A start such as `Result::ok(0)` does not say what its error is. Declare the result, and that type fills the gap:

```onion
def digit(s: String): Result[Int, String] =
  if s.matches("[0-9]") { Result::ok(s.toInt()) } else { Result::err("not a digit: " + s) }

val sum: Result[Int, String] = ["1", "2"].fold(Result::ok(0)) { acc, s ->
  acc.flatMap { n -> digit(s).map { d -> n + d } }
}
```

A lambda that only calls methods on `acc`, such as `acc.add(x)`, does not say it: declare the type then.

## Pipelines

`java.util.List` and `java.lang.Iterable` are extended with helper methods
(built in, no import), so transformations chain with
trailing lambdas:

```onion
val lines = ["alpha beta", "gamma", "alpha delta"]

val lengths = lines
  .filter { s -> s.contains("alpha") }
  .map { s -> s.length() }       // [10, 11]
```

Batching and windowing helpers chain the same way:

```onion
val nums = [1, 2, 3, 4, 5, 6, 7]
nums.chunked(3)      // [[1,2,3], [4,5,6], [7]]  — fixed-size batches
nums.windowed(3)     // [[1,2,3], [2,3,4], ...]  — sliding windows
nums.slice(1, 4)     // [2, 3, 4]                — bounds-clamping sublist
```

## Is It In There?

`x in xs` is true when `xs` contains `x`, and `x !in xs` when it does not:

```onion
val fruits = ["apple", "fig"]
val prices = ["apple": 120]

println("fig" in fruits)       // true
println("pear" !in fruits)     // true
println("apple" in prices)     // true: a map is asked for its keys
println(5 in 1..10)            // true
println('e' in "hello")        // true
```

It means `xs.contains(x)`, so it works on your own class once that has a `contains` method.

## Ranges

`a..b` (inclusive) and `a..<b` (exclusive) create iterable integer ranges:

```onion
foreach i: Int in 1..5 { println(i) }          // 1 2 3 4 5
foreach i: Int in 0..<xs.size() { use(xs[i]) }     // index iteration

val r = 2..4
r.size()        // 3
r.contains(3)   // true
```

A range as an index takes a part of a `String`, a `List` or an array:

```onion
val s = "hello"
s[1..3]              // "ell"
s[0..<2]             // "he"
s[2..]               // "llo": to the end
s[..1]               // "he": from the start
[10, 20, 30][1..2]   // [20, 30], a new List
s.getBytes()[0..3]   // a new Byte[] of four
```

`a + b` joins two arrays of one type into a new array, as it does two lists.

A position outside throws `IndexOutOfBoundsException`, as `s[9]` does. To clamp instead, use
`xs.slice(from, to)` or `Strings::substring(s, from, to)`.

## Sorting

Pass a lambda where a `Comparator` is expected:

```onion
val xs = [3, 1, 2]
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

## Map Iteration

Nested class names work in type positions:

```onion
foreach (name, age) in ages {            // entry destructuring
  println(name + " is " + age)
}

foreach e: Map.Entry[String, Integer] in ages.entrySet() { // explicit entry form
  println(e.getKey() + " is " + e.getValue())
}
```
