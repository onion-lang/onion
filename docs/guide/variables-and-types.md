# Variables and Types

Onion is a statically-typed language, meaning every variable has a type determined at compile time.

## Type Annotations

Local and top-level `val` / `var` declarations can omit the type when they have an initializer. A field of a class can omit it only when the value names the type, as `new T(...)` or a literal does. A declaration without an initializer always needs it:

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val height: Double = 5.8
```

## Type System

### Primitive Types

Onion supports all JVM primitive types:

```onion
val byteVal: Byte = 127
val shortVal: Short = 32767
val intVal: Int = 2147483647
val longVal: Long = 9223372036854775807L
val floatVal: Float = 3.14f
val doubleVal: Double = 3.14159
val charVal: Char = 'A'
val boolVal: Boolean = true
```

### Reference Types

#### String Type

```onion
val message: String = "Hello, World!"
val empty: String = ""
val multiline: String = "Line 1\nLine 2"
```

#### Class Types

Any Java or Onion class can be used as a type:

```onion
import {
  java.util.ArrayList;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val file: File = new File("data.txt")
```

#### Interface Types

```onion
import {
  java.util.List;
  java.util.ArrayList;
}

val list: List[String] = new ArrayList[String]()  // Interface type
```

### List and Map Types

`List[T]` and `Map[K, V]` are what you reach for, and both have a literal form so you
rarely write the type at all:

```onion
val names = ["ann", "bo"]              // List[String], inferred
val ages  = ["ann": 30, "bo": 25]      // Map[String, Int], inferred

val empty: List[String] = []           // annotate when there is nothing to infer from
val blank: Map[String, Int] = [:]
```

The standard library takes and returns lists, so these are the types that flow through
your program.

### Array Types

Arrays are declared with `Type[]` and exist mainly for talking to Java — `main(args:
String[])`, `byte[]` for binary I/O, varargs:

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val n = buffer.length     // .length for an array, .size for a list
```

`args.toList` converts one into a list when you want the pipelines back.

### Null Type and Nullable Types

The `null` literal can be assigned to reference types. For better null safety, use nullable types (`T?`):

```onion
// Traditional (allows null implicitly)
val maybeString: String = null
val maybeObject: Object = null

// Recommended: Explicit nullable types
val safeName: String? = null        // Clearly nullable
val definite: String = "hello"      // Cannot be null
val upper: Object? = safeName?.toUpperCase()  // Safe call
```

See [Null Safety](null-safety.md) for detailed information about nullable types and the safe call operator (`?.`).

### Bottom Type (Nothing)

`Nothing` is the subtype of all types and is used for expressions that never return, such as `return`, `throw`, `break`, and `continue`.

Give it to a function that always throws, or that never ends. A call of it then stands where a value is expected:

```onion
def fail(message: String): Nothing { throw new IllegalArgumentException(message) }

def port(text: String): Int = text.toIntOrNull() ?: fail("not a port: #{text}")
println(port("8080"))   // 8080
```

- After `if x == null { fail("no x") }`, `x` is not null.
- A body that may reach its end is E0067.
- Only the result of a `def` has this type; a variable, a parameter and `() -> Nothing` do not.

## Type Casting

### Using the `as` Operator

Convert between types using the `as` cast operator:

```onion
// Numeric casting
val x: Double = 3.14
val y: Int = (x as Int)  // 3

// Object casting
val obj: Object = "Hello"
val str: String = (obj as String)

// Random number to Int
val random: Int = (Math::random() * 100) as Int
```

### Automatic Widening

Smaller numeric types automatically widen to larger ones:

```onion
val i: Int = 42
val l: Long = i  // Int → Long (automatic)
val d: Double = l  // Long → Double (automatic)

val xs = [1, 2]
val n: Long = xs[0]          // so does a number out of a list or a map
println(Math::sqrt(xs[1]))
```

### Explicit Narrowing

Narrowing conversions require explicit casting:

```onion
val d: Double = 3.14
val i: Int = (d as Int)  // Must use an explicit cast
```

## Type Compatibility

### Assignment Compatibility

A value can be assigned to a variable if:

1. Types are exactly the same
2. Value type is a subtype of variable type
3. Automatic widening applies (for primitives)

```onion
import { java.util.ArrayList; java.util.List; }

// Same type
val s1: String = "Hello"
val s2: String = s1  // OK

// Subtype
val arrayList: ArrayList[String] = new ArrayList[String]()
val list: List[String] = arrayList  // OK (ArrayList implements List)

// Widening
val i: Int = 42
val l: Long = i  // OK (Int → Long)
```

## Variable Scope

### Local Variables

Variables declared in methods or blocks:

```onion
def method: void {
  val local: Int = 10
  if true {
    val nested: Int = 20
    println(local)   // OK
    println(nested)  // OK
  }
  // println(nested)  // ERROR: nested not in scope
}
```

### Fields

Declare fields with `val` / `var` and access them via `this.field`:

```onion
class Counter {
  var count: Int

  public:
    def this {
      this.count = 0  // Initialize member
    }

    def increment: void {
      this.count = this.count + 1  // Access member
    }

    def getCount: Int = this.count  // Return member value
}
```

### Static Variables

Static members belong to the class, not instances:

```onion
class MathUtils {
  public:
    static val PI: Double = 3.14159

    static def square(x: Double): Double = x * x
}

// Access static members
val pi: Double = MathUtils::PI
val result: Double = MathUtils::square(5.0)
```

### Top-Level Values in Several Files

The files of a project see each other's top-level `val`s and `var`s by name, as they do
functions:

```onion
// src/config.on
val names = ["a", "b"]
def size(): Int = names.size
```

```onion
// src/main.on
println(names[0])   // a
println(size())     // 2
```

- **The file that runs** gives its values in order, among its other statements.
- **Any other file** gives all of its values at once, just before a function, method or class
  that reads one is used. Its other statements do not run, and `args` is empty there.
- A file's own name comes first. A name that two other files declare is E0002.
- A `var` can be set from another file of `src/`. A test in `tests/` can only read it.
- When two values in different files need each other's type, write the type of one:
  `val limit: Int = ...`.

A compiled library's functions and values arrive with its module. Its `var`s are read-only:

```onion
import { geo.* }          // the library has `module geo`

println(area(3, 2))       // a top-level function of geo
println(names.size)       // a top-level value of geo
```

- Your project's own names come first, and so do static imports. `max(1, 2)` stays `Math::max`,
  which every file imports; write `geoMain::max(1, 2)` for the library's.
- A name that two imported libraries have is not found. Write its class: `geoMain::area(3, 2)`
  for `area` in `geo.on`.
- `internal def` keeps a function inside its module.

## Type Inference

Onion infers the type of a local or top-level `val` / `var` from its initializer. A field of a class needs its type written, unless the value names it, as `new T(...)` or a literal does:

```onion
// With explicit type
val name: String = "Alice"

// Inferred from the initializer
val age = 30         // Int
var greeting = "Hi"  // String
```

## Destructuring Declarations

`val (a, b) = expr` binds names to the positional components of a record
(or a `Map.Entry` via getKey/getValue). `var` makes the bindings mutable.
The initializer is evaluated once; arity mismatches are compile errors.

```onion
record Point(x: Int, y: Int)

val (a, b) = new Point(1, 2)   // a = 1, b = 2
var (mx, my) = new Point(7, 8)
mx = mx + 1
```

A `List` and an array are taken apart by index. One that is shorter than the names throws:

```onion
val (key, value) = "name=Alice".split("=", 2)   // key = "name", value = "Alice"
```

The last name takes the elements that are left when `...` follows it:

```onion
val (command, args...) = "add milk eggs".split(" ")   // command = "add", args = ["milk", "eggs"]
```

A part can be taken apart in its turn:

```onion
record Line(from: Point, to: Point)

val ((x1, y1), (x2, _)) = new Line(new Point(1, 2), new Point(3, 4))   // x1 = 1, y1 = 2, x2 = 3
```

`_` ignores a value, as often as needed: `val (_, _, year) = date.split("/")`. A `foreach`
([Control Flow](control-flow.md)) and a [trailing lambda](lambda-expressions.md#trailing-lambdas)
take a value apart in the same way.

## Generic Types (Java Generics)

When using Java generic types, specify type parameters with `[]`:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
}

val list: ArrayList[String] = new ArrayList[String]
val map: HashMap[String, Int] = new HashMap[String, Int]
```

### Primitive Type Arguments

Type arguments may be primitive types (e.g., `Int`). Onion uses JVM erasure, so primitive type arguments are boxed/unboxed at call boundaries:

```onion
val list: ArrayList[Int] = new ArrayList[Int]
list.add(1)
val x: Int = list.get(0)
```

### Invariance of Type Arguments

Type arguments are **invariant**: `Box[Dog]` is *not* assignable to
`Box[Animal]` even though `Dog` is a subtype of `Animal`. This prevents heap
pollution (a `Box[Animal]` view could otherwise store a non-`Dog`). Only an
identical parameterization is compatible:

```onion
class Animal { public: def this {} }
class Dog extends Animal { public: def this {} }

class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}

val bd: Box[Dog] = new Box(new Dog())
val same: Box[Dog] = bd        // OK: identical parameterization
// val wide: Box[Animal] = bd  // ERROR E0000: Box[Dog] is not a Box[Animal]
```

Invariance applies to the type *arguments*; the generic class itself still
participates in normal subtyping (e.g., `ArrayList[String]` is a
`List[String]`).

Types that only hand out what they hold follow the subtyping of their arguments:
`Option`, `Result`, `Outcome`, `Future` and `Pair`. So does a function, for its result;
for its parameters it is the other way round.

```onion
sealed interface Refusal {}
record Overdrawn(by: Int) conforms Refusal

def withdraw(sum: Int): Result[Int, Overdrawn] = Result::err(new Overdrawn(sum))
def order(sum: Int): Result[Int, Refusal] = withdraw(sum)   // an Overdrawn is a Refusal

val make: Object -> Overdrawn = o -> new Overdrawn(1)
val wide: String -> Refusal = make
```

A `List`, a `Map` or a class of your own keeps its exact type.

## Function Types

Functions are represented by `Function0` through `Function10` interfaces:

```onion
val func: (Int) -> Int = (x: Int) -> { return x * 2; }
val result: Int = func(5)  // 10
```

When the target function type is known, lambda parameters can omit types. If no explicit function type is provided, the return type is inferred from the body.

- `Function0` - No parameters
- `Function1` - One parameter
- `Function2` - Two parameters
- ... up to `Function10`

## Next Steps

- [Null Safety](null-safety.md) - Nullable types and safe call operator
- [Control Flow](control-flow.md) - if, while, for, match
- [Functions](functions.md) - Function definitions and lambdas
- [Classes and Objects](classes-and-objects.md) - Object-oriented programming
