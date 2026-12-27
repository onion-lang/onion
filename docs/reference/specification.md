# Language Specification

This page summarizes the syntax and semantics of Onion as implemented by the
current compiler. The authority on syntax is the parser, `OnionFastParser.on`.

## Lexical Structure

### Keywords

```
abstract     and          as           break        case         catch
class        const        continue     def          do           else
enum         extends      extension    false        final        finally
for          foreach      forward      goto         if           import
instance     interface    internal     is           module       new
null         or           override     private      protected    public
record       return       sealed       self         static       super
synchronized this         throw        throws       trait        true
try          type         val          var          volatile     while
yield
```

Keywords can be used as identifiers by escaping with backticks: `` `class` ``.

Two groups need no backticks where they cannot be keywords:

- `type`, `record`, `instance` and `forward` are names unless a declaration follows: `val type = 1`,
  `record Token(type: Kind)`, `foreach record in rows { }`.
- Any keyword but `class`, `this`, `super` and `new` is a name after `.`, `?.` or `::`, and after `def` with a
  signature: `p.or(q)`, `token.type()`, `Thread::yield()`, `def is(kind: Kind): Boolean`.

`self` is reserved but retired: it is error E0117. Write `this` for the current instance.

### Identifiers

- Start with a letter or underscore, followed by letters, digits, underscores
- Case-sensitive

### Literals

**Integer literals** (underscores may group digits in any numeric literal):
- Decimal: `42`, `1_000_000`
- Hexadecimal: `0xFF`, `0xFF_FF`
- Binary: `0b1010`, `0b1010_1010`
- A leading zero changes nothing: `077` is 77, with warning W0039. For octal write `"77".toInt(8)`

Suffixes select the type: `B` (Byte), `S` (Short), `L` (Long); unsuffixed
integers are `Int`.

**Floating point:** `3.14`, `1.23e10`, `1_234.5` — `Double` by default,
`f`/`F` for `Float`, `D` for explicit `Double`.

**Strings:** `"text"` with the usual escapes, `\u00e9` and `\u{1F600}` among them; `"""..."""` for multi-line.
A triple-quoted string may end with a quote of its own: `"""say "hi""""`.
String interpolation embeds expressions with `#{expr}` (nested string
literals inside the interpolation are allowed). `#{expr,8}` pads the value to
8 columns, right-aligned; `#{expr,-8}` left-aligns it. `#{expr:.2f}` formats a
number and `#{day:yyyy-MM-dd}` a date: see [Format](stdlib.md#format-module).

**Characters:** `'A'`, `'\n'`. **Booleans:** `true`, `false`. **Null:** `null`.

**Collection literals:** `[1, 2, 3]` builds a `List`; `["a": 1, "b": 2]`
builds an insertion-ordered `Map`; `[:]` is the empty map.

**Ranges:** `a..b` (inclusive) and `a..<b` (exclusive) — iterable in
`foreach` without materializing a collection. Two `Int`s make an `onion.Range`; `Long`, `Char` and
`LocalDate` bounds are iterable too, and bounds of any other ordered type only answer `in`:
see [ranges of other values](stdlib.md#ranges-of-other-values).

## Type System

### Primitive Types

| Type | Size |
|------|------|
| `Byte` / `Short` / `Int` / `Long` | 8/16/32/64-bit integers |
| `Float` / `Double` | IEEE 754 |
| `Char` | 16-bit Unicode |
| `Boolean` | `true`/`false` |

Capitalized names denote the primitives; the boxed wrapper classes are
available as `JByte`, `JInteger`, `JDouble`, etc. Boxing into `Object`/
`Number` contexts is automatic.

### Reference Types

- **Class / interface types**, including applied generics: `List[String]`,
  `Box[T]`
- **Array types**: `T[]`, `T?[]` (nullable elements), multi-dimensional `T[][]`
- **Function types**: `Int -> Int`, `(Int, Int) -> String`
- **Nullable types**: `T?` — see below
- **Null type** (type of `null`) and **bottom type** (non-returning
  expressions such as `return`/`throw`/`break`/`continue`)

### Nullable Types and Null Safety

`T` cannot hold `null`; `T?` can. `T → T?` widens implicitly; `T? → T`
requires unwrapping:

- `x?.member` — safe call, result widened to nullable
- `xs?[i]`, `xs?[1..3]` — safe indexing
- `x ?: default` — Elvis; when the fallback cannot be null the result type
  loses its nullability. The fallback may be a block, `x ?: { ... }`,
  whose last expression is the value
- `x!!` — non-null assertion (throws `NullPointerException` when null)
- Smart casts: `if x != null { ... }` narrows immutable locals and
  never-assigned parameters; `is`-checks narrow similarly, and `!(cond)`
  swaps which branch narrows. After `if x is Closeable`, an `x: Shape` may
  still be used as a `Shape` too, and `x is Node` on a `Tree[Int]` gives a
  `Node[Int]`
- A `var` is narrowed by a null check, by `is`, or by assigning it a non-null value, until
  something may assign it again. After an `if`, what holds at the end of every
  branch still holds. What holds before a loop that assigns the variable holds in the
  loop, too, when it holds again on every way back to its top
- The same holds for a path that gives one value each time, such as
  `task.due()`: record components and `val` fields, from an immutable local,
  `this` or a static `val`. Inside the record `due()` is `this.due()`, and is
  narrowed too. `a?.b() != null` narrows both `a` and `a.b()`
- Assigning the `null` literal to a non-nullable type warns (W0012)
- `Object` accepts any nullable value (it is the top type, like Scala's `Any`)

### Generics

Erasure-based generics with `[]` syntax: `class Box[T]`, `def first[T](xs: List[T]): T`,
`record Pair[A, B](first: A, second: B)`. Wildcards `?` (or `_`), `? extends T`,
`? super T` are accepted in type arguments.

Type arguments are invariant, with two exceptions. An `Option`, `Result`, `Outcome`, `Future` or
`Pair` is assignable when each argument is a subtype of the one wanted. A function type is
assignable when its result is a subtype and each parameter a supertype. No number is converted:
an `Option[Int]` is not an `Option[Long]`.

Primitive types can be used as type arguments. They are boxed internally
(`Int` -> `Integer`), so Onion code can implement Java generic interfaces such as
`Comparator[Int]` using primitive parameter types. The compiler generates the
necessary bridges between the erased boxed contract and the primitive implementation.

```onion
class IntComparator conforms Comparator[Int] {
public:
  def compare(a: Int, b: Int): Int {
    return a - b
  }
}

val nums: List[Int] = [5, 1, 3]
Collections::sort(nums, new IntComparator())
```

Type-parameter nullability follows Kotlin:

- Bare `[T]` accepts nullable type arguments (`Box[String?]`); values of
  type `T` inside the generic body cannot be dereferenced directly (E0057)
  until narrowed with `?.`, `?:`, `!!` or a null check
- `[T extends B]` restricts `T` to non-null types and permits direct
  dereference; `[T extends B?]` opts back into nullable with bound `B`
- Type variables from Java classes are *platform*: permissive in both
  directions

### Type Conversions

Widening (`Byte → Short → Int → Long → Float → Double`, `Char → Int`) is
automatic. Narrowing requires `as`:

```onion
val i: Int = (3.14 as Int)
```

`as` is also the reference cast: `(obj as JButton).getText()`.
`expr is Type` tests the runtime type.

## Declarations

### Variables

```onion
val name: Type = expr     // immutable
var name: Type = expr     // mutable
val inferred = expr       // local type inference
val (a, b) = recordValue  // destructuring (records / Map.Entry / a List or array by index)
val (first, rest...) = xs // the last name takes what is left of a List or an array
val (a, (b, c)) = nested  // a part taken apart in its turn; also in foreach and a trailing lambda
```

### Functions

```onion
def name(param: Type, opt: Type = default): ReturnType { body }
def name(param: Type): ReturnType = expression      // expression body
def vararg(parts: String...): String { ... }        // varargs
def generic[T](x: T): T { ... }                     // method type params
```

Call sites may pass arguments by name (`f(b = 2, a = 1)`); omitted
parameters fill from defaults, also those before a `T...`. Methods, constructors and records all
support named arguments and defaults.
The last argument may be `xs...`, an `Iterable` or an array whose elements fill a `T...` parameter (E0133 where
there is none).
Arguments run in the order they are written.

### Classes

<!-- onion-example: fragment reason="A template of the syntax" -->
```onion
class Name [TypeParams] [(primary params)] [extends Super[(args)]] [conforms I1, I2] {
  sections
}
```

**Primary constructors:** `val`/`var` parameters declare public
(final/mutable) fields assigned automatically, or fields of the access written
before them (`private val key: String`); plain parameters exist only
in the constructor: `extends Super(args)` and instance field initializers read
them, methods do not (E0002). Class bodies are optional.

```onion
class Point(val x: Int, val y: Int)
class Dog(name: String, val breed: String) extends Animal(name)
```

**Secondary constructors** are declared with `def this` and delegate to a sibling
constructor with `: this(...)`. In a class that has a primary constructor -- a
parameter list, or arguments on `extends`, or both -- every secondary must
delegate to it (E0087), except one `def this { ... }` without parameters, which
runs after the field initializers on every construction; the primary alone calls the superclass constructor and
stores the `val`/`var` parameter fields. A class with no primary may declare
`def this` constructors that call the superclass no-arg constructor implicitly.

<!-- onion-example: fragment reason="A template of the syntax" -->
```onion
def this(params) : this(args) { body }   // delegate to a sibling constructor
def this(params) { body }                // only in a class with no primary
def this(params) throws E1, E2 { body }  // `throws` as on a method, after any `: this(args)`
```

Members default to private; `public:` / `protected:` / `private:` sections
set accessibility. An `internal` member takes no section access: it is visible
in its module only and is package-private on the JVM, as an `internal` type is.
A Java member or class with no access modifier is likewise used only from the
module that has its package's name. `static def` declares static methods; `static val`
constants. Field initializers run in declaration order, after the primary
constructor has stored its parameters, and only in the primary constructor.
Neither `this` nor a field may be read inside `: this(...)` or `extends B(...)`
arguments (E0090); a delegation cycle is rejected (E0088); records and enums
cannot declare another constructor (E0089). A record may declare one `def this { ... }`
without parameters or `return`: it runs in the canonical constructor, over the components,
before they are stored.

### Interfaces

```onion
interface Greeter {
  def name(): String                                  // abstract
  def greet(): String { return "Hello, " + this.name() }  // default method
  def shout(): String = "HEY " + this.name()          // expression body
  static def polite(name: String): String = "Dear " + name  // Greeter::polite("Ann")
}
```

Methods with bodies compile to JVM default methods. `sealed interface`
restricts implementations to the compilation unit and enables
exhaustiveness checking in `match`. The class file lists the subtypes, as
Java's does. So a `match` in another module is checked too, and a class or
lambda there cannot implement the interface (E0018).

### Annotation Types

```onion
annotation Route(path: String, method: String = "GET") on METHOD, TYPE retention RUNTIME
```

This declares an annotation type for Java code and reflection to use.

- A component is a primitive, `String`, `Class`, an enum, another annotation, or
  a one-dimensional array of these.
- A default is a constant, or a list of constants for an array. Constants are the
  same as in [a use of an annotation](#using-annotations).
- `on` lists `java.lang.annotation.ElementType` names. Leave it out to allow
  every declaration.
- `retention` is `SOURCE`, `CLASS` or `RUNTIME` (the default).

Anything else is E0120.

### Using Annotations {#using-annotations}

`@Name` or `@Name(...)` stands before what it describes. The type may be declared in
Onion or in Java, and may be written with its package (`@jakarta.persistence.Id`).

```onion
annotation Route(path: String, method: String = "GET") on METHOD
annotation Param(value: String) on PARAMETER

class Users {
public:
  static val BASE: String = "/users"

  @Route(path = BASE + "/find", method = "POST")
  def find(@Param("id") id: Long): String = "user #{id}"
}
```

It may stand before a class, record, interface, enum, enum constant, method,
constructor, field, parameter, top-level function or another `annotation` declaration.
It goes before the modifiers (`@Route("/") static def index()`).

| Component | Value |
|---|---|
| a number, `Boolean`, `Char`, `String` | a literal, or constants joined by `+`, `-` or `*` |
| any of these | a `static val` or a Java constant: `Users::BASE`, or `BASE` in its own class |
| an enum | `RetentionPolicy::RUNTIME`, or just `RUNTIME` |
| `Class` | `User::class` |
| another annotation | `@Column(name = "id")` |
| an array | a list, `["a", "b"]`; one value stands for a list of one |

- A value without a name is given to `value`, and may stand beside named ones: `@Get("/", codes = 200)`.
- A component without a default must be given.
- On a `val` parameter of a class or a component of a record, the annotation goes on
  each of the parameter, the field, the accessor and the `RECORD_COMPONENT` that its `on` allows.
- A `@Repeatable` annotation may be written more than once.
- An annotation that breaks these rules is E0134. A bare `@Name` on a method is the
  exception: it is the warning W0043, and has no effect.

### Nested Types

A class, record or enum body may declare `class`, `record`, `interface` and
`enum` types, in any access section. An interface or trait body may too; its
nested types are public:

```onion
class Parser {
public:
  record Result(n: Int)
  static def run(): Result = new Result(1)
}
val r: Parser.Result = Parser::run()
```

A nested type is static: it holds no instance of its host and does not see
the host's type parameters. Inside the host (and inside the types nested in
it) its simple name resolves first; outside it is `Host.Name`. It compiles
to the member class `Host$Name`. A nested type written in a `private:`
section, or before the first section, is named only inside the outermost
type that encloses it (E0015). The cases of a nested `case` enum are nested
in the same host as the enum.

### Records

```onion
record Point(x: Int, y: Int)
record Pair[A, B](first: A, second: B) conforms SomeInterface
```

Components become private final fields with public accessor *methods*
(`p.x()`); `equals`/`hashCode`/`toString`/`copy` are generated. `copy`
supports full clones, positional and named partial copies
(`p.copy(y = 9)`). Records destructure in `val (a, b) = p` and in `match`
patterns.

A record is a `java.lang.Record` on the JVM, so Java code and Java libraries
such as Jackson treat it as one of theirs.

A record may also carry a `{ ... }` body of methods — instance
methods, static factories, private helpers, and operator methods — just like a
class or enum. A member before the first access section is private, as in a class.
The methods see the generated component accessors:

```onion
record Fraction(num: Int, den: Int) {
public:
  static def of(n: Int, d: Int): Fraction { ... }
  def plus(o: Fraction): Fraction =            // backs the `+` operator
    Fraction::of(num() * o.den() + o.num() * den(), den() * o.den())
}
```

The body may declare fields too. A `static val` is a constant of the record
type (`Fraction::ZERO`). An instance field is initialized after the components
are stored, on every construction, `copy` included. It is not a component:
`equals`, `hashCode`, `toString`, `copy` and patterns ignore it, and a field
named like a component is E0009.

#### Pattern-attached records (`from re"..."`)

A record can derive a typed parser from its shape by attaching a regex
literal right after the component list (before any `conforms` supertypes). `from`
is a soft keyword, recognized only when immediately followed by a regex
literal, so it stays usable as an ordinary identifier:

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"
```

Two static methods are synthesized:

- `Access::parse(s: String): Access?` — ANCHORED match of the whole string.
  Each capture group is converted to its component's declared type; the
  record is returned on success. On no-match **or** a conversion failure
  (e.g. a non-numeric `status`), it returns `null` — which composes with
  smart casts and the elvis operator.
- `Access::parseAll(text: String): List[Access]` — splits `text` into lines,
  parses each, drops the `null`s, and returns the matches.

Supported component types are the scalars `String`, `Int`, `Long`, `Double`, `Float`,
`Boolean`, `Short`, `Byte`, an enum, a `java.time` value, `BigDecimal`, `BigInteger`, `UUID`, `URI`,
and `T?` of any of these.
The capture-group count must equal the component count and the regex must be
valid — both are checked at compile time (group/count mismatch is **E0060**,
a malformed regex is **E0059**), and an unsupported component type is
**E0061**.

#### `shape` — a named boundary for a record

A `shape name = re"..."` clause, written inside a record's brace-enclosed
body, synthesizes a static method returning a `Shape[R]` — a first-class,
potentially bidirectional correspondence between text and the record. `shape`
is a soft keyword, recognized only in this position, so it stays usable as an
ordinary identifier.

```onion
record Access(time: String, method: String, path: String, status: Int) {
  shape v1 = re"(\S+) (\w+) (\S+) (\d+)"
  shape v2 = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
}

val rows = Access::v1().eachLine(logText)
```

A shape may also read a structured document instead of a line, by naming a
format rather than a pattern:

```onion
record Person(name: String, age: Int) {
  shape doc = json
  shape cfg = yaml
}
```

Here the component names are the document keys. A missing key and a value of the wrong type are
defects, and a malformed document reports the line it failed on. An unknown format name is
**E0076**.

A `json`, `yaml` or `toml` shape's components may go beyond the scalars: an enum, a
`java.time` value, `BigDecimal`, `BigInteger`, `UUID` or `URI`, a record
or `case` enum that declares such a shape of its own (read through its first json shape, or else its first yaml or toml one),
`List[T]`, `Set[T]` and `Map[String, T]` of these, and `T?` of any of these, meaning the key may be absent or `null`. An absent
key takes the component's default if it has one, also in `config`. A defect
inside a structure carries its path (`actions[2].owner`), and `jsonSchema()` describes the
documents a `json` shape reads as a JSON Schema. A `config` or regex shape has no lists, maps or nested
records (**E0061**, naming the clause).

A record may carry **several** shapes, of any formats. For a regex shape, the component types, the
group count (**E0060**) and the regex (**E0059**) are checked as for `from`.

What a shape gives that `from` does not:

- **A failure is a value with a position.** `parse` returns `Outcome[R]`, and every defect says
  where it came from. When the whole text does not match, the defect's `path` is empty.
  `from`'s `parse` returns `null` for every failure.
- **Every bad field at once.** Reading `"abc,def"` as two `Int`s reports two defects.
- **No lost lines.** `eachLine` returns one `Outcome` per line. `Outcome::values` gives the rows,
  and `Outcome::defects` the lines that failed, with their numbers. `parseAll` drops those lines.
- **It says whether it can print.** `canPrint()` is `false` when the pattern has no single
  rendering, as with a `\s+` separator.

The shape is rebuilt on each call, so bind it to a `val` when reading many
inputs. `onion.Shapes::regex` is the same construction as ordinary API, for a
shape over a type you did not declare.

#### `derive!` — record serde derivation

`derive!(Format, ...)` after a record's component list makes the compiler write its serialization
methods. `from re"..."`, `derive!` and `conforms` may stand in any order.

```onion
record User(name: String, age: Int) derive!(Json)
record Config(host: String, port: Int, debug: Boolean) derive!(Json, Yaml)
record Point(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json, Yaml)
  conforms Printable
```

Supported markers are **`Json`** and **`Yaml`**; an unrecognized marker is
**E0063**. For each marker the compiler synthesizes two static methods on the
record:

| Marker | Synthesized method | Synthesized method |
|--------|-------------------|-------------------|
| `Json` | `R::fromJson(s: String): R?` | `R::toJson(v: R): String` |
| `Yaml` | `R::fromYaml(s: String): R?` | `R::toYaml(v: R): String` |

The derived methods are static. A call on the value, `v.toJson()`, runs `R::toJson(v)`, and so for
`toYaml` and `toMap`. A method, a component or an extension of that name comes first. In
`record P(toJson: Int, n: Int) derive!(Json)`, `p.toJson()` is the component's accessor
and `P::toJson(p)` is the serializer.

`Json` also gives `R::fromJsonList(s: String): List[R]`, and `Yaml` gives
`R::fromYamlList(s: String): List[R]`. Each reads a top-level list. An element that does not fit
is skipped. Malformed text, or a top level that is not a list, gives an empty list.

- `fromJson` and `fromYaml` return `null` when the text does not parse or a value does not
  convert. They never throw.
- For a NaN or infinite component, `toYaml` throws `IllegalArgumentException`, because YAML cannot
  read it back. `toJson` writes `null` there, and `fromJson` of the result returns `null`.
- For finite values, a round trip gives the same value: `fromJson(toJson(v)) == v`.

Supported component types are the scalars `String`, `Int`, `Long`, `Double`, `Float`,
`Boolean`, `Short`, `Byte`, an enum, a `java.time` value, `BigDecimal`, `BigInteger`, `UUID`, `URI`,
and `T?` of any of these. A date or an enum is written as a string, a
`BigDecimal` as a number with every digit. A component of any
other type is **E0062**. `derive!` may coexist with `from re"..."` on the
same record; the two features are independent.

#### Contract predicates — compile-time specification checks

A `static def` that returns `Boolean` and states `ensures result` is a **contract predicate**.
The compiler runs it at build time (after type-checking, with `--contracts check`, the default).
A failing predicate is a **compile error**, not a runtime error. At the top level the same
predicate is a plain `def`.

```onion
record Pt(x: Int, y: Int) from re"(-?\d+),(-?\d+)" {
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::parse(Pt::format(p)) == p
  static def parsesThreeFour(): Boolean
    ensures result
    = Pt::parse("3,4") == new Pt(3, 4)
}
```

**Without parameters** — a concrete assertion. The compiler evaluates it and requires `true`.
If it is `false`, or throws, compilation fails with **E0113**.

**With parameters** — a property. The compiler generates a set of sample values for each
parameter (boundary values, negatives and random cases) and runs the predicate on them. If
any sample falsifies it, compilation fails with **E0113** and a report that includes the
counterexample and the `--contract-seed` / `--contract-samples` that reproduce it. Parameters
may be the scalar types supported by `derive!` (`String`, `Int`, `Long`, `Double`, `Float`,
`Boolean`, `Short`, `Byte`) or the record type itself. A parameter type that cannot be
sampled is also E0113, never a silent skip.

Only `ensures result` itself marks a predicate. A `Boolean` function with another
postcondition, such as `ensures result == (x > 0)`, describes the function and is not run.

The last expression of a block body is its value, and `return` gives one earlier; an expression body uses `= expr`:

```onion
record R(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json) {
public:
  static def textRoundtrip(r: R): Boolean
    ensures result
    = R::parse(R::format(r)) == r
  static def jsonRoundtrip(r: R): Boolean
    ensures result
    = R::fromJson(R::toJson(r)) == r
}
```

The property is checked on every compile. A change to the pattern that breaks the round trip
fails the build.

### Enums

```onion
enum Color { RED, GREEN, BLUE }

enum Planet(mass: Double) {
  MERCURY(3.3e23),
  EARTH(5.97e24)
public:
  def heavierThan(other: Planet): Boolean = this.mass() > other.mass()
}
```

Enums compile to JVM enums: `name()`, `ordinal()`, `values()`,
`valueOf(String)` work. Record-style parameters become final fields with
accessors. Members after the constant list declare methods and fields; those before
the first access section are private. A `static val` is initialized after the
constants, and one of the enum's own type (`static val first: Color = Color::RED`)
is not a constant: `values()` and `match` leave it out.
A parameter may declare a default (`enum Level(code: Int, tag: String = "")`);
a constant that omits the argument gets it (`LOW(1)`), as a record does.
Arguments may be named, as in `new R(...)`: `HIGH(9, tag = "!")`.
`match` over an enum checks exhaustiveness when there is no `case _`.

#### Algebraic data types (`case` cases)

When the cases use the `case` keyword, each case declares its own fields, so an
`enum` becomes a sum-of-products (a Scala 3-style ADT) instead of a homogeneous
`java.lang.Enum`:

```onion
enum Shape {
  case Circle(radius: Double)
  case Square(side: Double)
  case Origin
public:
  def area(): Double = this match {
    case c: Circle => c.radius() * c.radius() * 3.14
    case s: Square => s.side() * s.side()
    case o: Origin => 0.0
  }
}
```

A `case`-style enum desugars to a `sealed interface` with one `record` per case
(the enum body methods become interface default methods), so exhaustiveness
(`E0042`) and `match` pattern matching apply. Product cases carry typed fields
with accessors; a singleton case (`case Origin`) is a zero-field record used via
`new Origin()`. `Shape.Circle` names the same record as `Circle`; when another
type of the module is called `Circle`, only `Shape.Circle` does, and its JVM name is `Shape$Circle`.
A `match` on a `Shape` takes `case Circle(r) =>` and `case Origin =>` either way. Such an enum is a sealed hierarchy, not a `java.lang.Enum`, so it
has no `values()`/`valueOf()`/`ordinal()`. Mixing enum-level shared parameters
with `case` cases is a compile error (E0098), and so is a field or a `def this`
in its body (E0121).

Before its first case, such an enum may declare a JSON shape. The key `type` holds the name of
the case, and the case's fields stand beside it:

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Closed
}

Event::doc().print(new Renamed("Plan"))      // {"type":"Renamed","title":"Plan"}
Event::doc().parse("{\"type\":\"Closed\"}")    // Ok(value=Closed())
```

- Each case follows the rules of a record with a `json` shape, and gets that shape too.
- A record's `json` shape may contain the enum, a list of it, or `Event?`.
- A record that joins the enum from outside its body (`conforms Event`) is not in the shape:
  `printable` is `false` for it, and `print` throws.
- Other formats, generic enums, enums without cases and a field named `type` are **E0122**.

### Extensions

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}
```

In a method of the block, a bare name that no local, function, value or class takes is a member of the
receiver: `toUpperCase()` is `this.toUpperCase()`, and `length` is `this.length`.

A block may declare type parameters after the keyword; they are in scope for the
receiver type and every method, and are inferred from the receiver at a call:

```onion
extension[T extends Comparable[T]] List[T] {
  def biggest(): T { ... }
}
extension[T extends Object] List[T?] {     // a list whose elements may be null
  def gaps(): Int = this.count { x -> x == null }
}
```

The receiver may be a type parameter itself: `extension[T] T` applies to every value its bound
takes. A receiver written with `?`, or a type parameter without a bound, also takes a null, so
`x.m()` needs no null check when `x` may be null and only such extensions declare `m`.

The files compiled together see each other's extensions. Those of a compiled library reach a file
that imports its module with a wildcard, or that belongs to the same module:

```onion
import { geo.text.* }        // every extension of module geo.text
println("a".shout())
```

- `import { geo.text.Point }` brings in the class only.
- Files without a module see the extensions of class files without one. So a project's tests see
  those of its `src/`.
- Your own extension replaces a library's with the same receiver and parameters.
- Two libraries with the same extension make the call ambiguous (E0006).

### Syntax Definitions

`syntax(name)` at the top level of a file defines a macro. Its pattern gives each part a syntactic
type, and a use is checked against it before it expands. [Macros](../guide/macros.md) has the rules.

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)
syntax(retry)[T] retry!(n:Expr[Int] "times") body:Block[T] : T = { ... }
```

- Another file brings it in with `import syntax { timing.seconds }` or `import syntax { timing.* }`,
  after its `import { ... }`. A use in the defining file, or without the import, is E0124.
- A use that does not fit the pattern is E0123, or E0127 with the definition's own message.
- `import syntax` finds a module among the compiled files, beside the importing file, or on the classpath.
- A template that is `x match { case k: Literal[Int] if k.value < 0 => ...; case _ => ... }` takes its
  branch while compiling. `x.text` is an argument's source text.
- A definition that cannot work is E0126. A wrong or ambiguous import is E0125.

### Type Aliases

```onion
type Names = List[String]
type Table[K, V] = Map[K, List[V]]
```

Aliases still work after compiling. `import { geo.* }` brings in those of module `geo`,
and `import { geo.Names }` or `import { geo.Names as N }` brings in one.

### Top-Level Functions and Values of a Library

`import { geo.* }` also brings in the top-level functions and values of module `geo`. A file of the
same module needs no import. An `internal def` is visible in its module only.

When several functions have the name of a bare call, the first of these that takes the arguments is meant:

1. a function of the file itself
2. one of a static import written in the file (`import { onion.Csv::parse }`)
3. one of a file compiled with it
4. one of a library
5. one that every file imports: those of `Math`, `Strings`, `Regex`, `Csv` and `println`

### Delegation

```onion
class MyClass conforms Interface {
  forward val member: Interface
  ...
}
```

`forward` auto-delegates the interface's methods to the member.

## Statements and Expressions

Control-flow forms are expressions: blocks evaluate to their last
expression, `if`/`match`/`try` produce values, loops evaluate to `void`,
and `return`/`throw`/`break`/`continue` are bottom-typed. So is a call of a method whose
result type is written `Nothing`: its body may not reach its end (E0067), and it overrides only a
method of the same type. No other place takes the type.

### Conditionals

```onion
if cond { ... } else if cond2 { ... } else { ... }
val label = if ok { "yes" } else { "no" }
```

Assignment inside a parenthesized condition is allowed:
`while (line = reader.readLine()) != null { ... }`.

### Loops

```onion
while cond { ... }
do { ... } while cond                  // body-first
for var i = 0; i < n; i += 1 { ... }
foreach x in collection { ... }        // type inferred from the collection
foreach x: Type in collection { ... }
foreach i: Int in 0..<n { ... }
foreach (k, v) in map { ... }
break / continue
```

### Match (Pattern Matching)

```onion
expr match {
case 1 | 2 => ...                    // value cases (any expressions)
case Color::RED => ...               // enum constants (exhaustiveness-checked)
case s: String => ...                // type pattern, binds s narrowed
case Circle(r) if r > 9 => ...       // record destructuring + guard
case Rect(w, _) => ...               // _ ignores a component
case [first, rest...] => ...         // a list or an array by its elements
case re"(\w+)@(\w+)" (u, h) => ...   // regex pattern: binds capture groups
case other => ...                    // a small-letter name binds the value
case _ => ...                        // anything else
}
```

- `match` follows the value: `value match { ... }`. It binds looser than every operator, so
  `a + b match { ... }` matches on `a + b`.
- `|` separates alternatives. They all bind the same names, or none (E0100): `case Add(l, r) | Sub(l, r) =>`.
  A name has the type its values share. One guard applies to all of them. Put a value that itself uses `|` in parentheses: `case (A | B) =>`.
- `name @ pattern` binds the value that the pattern takes, anywhere a pattern may stand: `case v @ TVar(id) =>`.
  The name has the type the pattern tests for. Several choices go in parentheses: `op @ ("+" | "-")`. The `@` stands apart from
  the pattern, since `@TVar` is an annotation.
- `|` also separates choices for one part of a record or list pattern: `case Bin("+" | "-", l, r) =>`.
- A name that starts with a small letter binds the value. A capitalised name, or one in
  backticks (`` case `limit` => ``), is compared with it. Inside a match over an enum, a constant's
  name is always the constant.
- Inside a record or list pattern a capitalised name is compared when a constant, a value or a case without
  fields has it (`case Paint(RED, n) =>`); when nothing has it, it binds.
- `case Cell.Blank =>` names a case without fields in full. A value that the path leads to is compared instead.
- A list pattern takes a `List` or an array: `[]`, `[a, b]`, `[first, rest...]`, `[_..., last]`. Without `...` the
  number of elements has to fit. The part before `...` is a name or `_`, once per pattern, and becomes a new `List`.
  Exhaustiveness counts the lengths.
- A regex pattern may stand for an element or a component: `case ["get", re"id=(\d+)" (id)] =>`. Its groups are named in place.
- A pattern gives a name once; `P(a, a)` is E0007.
- A case's body runs to the next `case`; there is no fall-through.
- `match` is a keyword only in this position, so a method or variable may be called `match`.

Matches over `sealed` interfaces and enums are exhaustiveness-checked
(E0042) when there is no `case _`; exhaustive matches can be used as
expressions.

Regex patterns match a `String` (or `String?`: null matches none) subject against an **anchored** regex
literal (the whole subject must match) and bind its capture groups as
`String` locals; guards may use the bound groups. Because the pattern is a
literal, it is validated at compile time: a malformed regex is E0059 and a
capture-group / binding count mismatch is E0060.

### Exceptions

```onion
try { ... }
catch e: IllegalArgumentException | IllegalStateException { ... }  // multi-catch
catch e: Exception { ... }
finally { ... }

try (val r = open(); val w = openOther()) { ... }   // try-with-resources
throw new IllegalStateException("message")
```

Resources close automatically in reverse declaration order.

### Lambdas and Function Values

```onion
val f: Int -> Int = x -> x * 2          // bare param, expression body
val g = (a: Int, b: Int) -> a + b
list.map { x -> x * 2 }                 // trailing lambda
Future::async { compute() }             // no parameters: no arrow needed
val r: Runnable = () -> println("hi")   // SAM conversion
```

### Do Notation

```onion
do[Option] { a <- getA(); b <- getB(); yield a + b }
do[Future] { x <- fetch(); yield x.size() }
do[List]   { x <- [1, 2]; y <- ["a", "b"]; yield x + y }   // comprehension
```

`x <- e; rest` desugars to `e.bind((x) -> rest)`; a binding followed
directly by the final `yield e2` becomes `e.map((x) -> e2)`. Any type with
`bind`/`map` (instance or extension methods) is do-able: `Option`,
`Result`, `Future`, `List` (comprehension), and user types. A class of your own
may call `bind` `flatMap`. Works at the
script top level too.

### Scheme-Prefixed Literals

```onion
val p    = re"\d+-\d+"                        // compiled Pattern (RAW: no \\ escaping)
val text = file"notes.txt".text()             // FileResource: text/lines/csv/csvRows/json/yaml/toml/xml/write/append
val rows = file"data.csv".csvRows()           // List of Map (header -> value), RFC 4180
val body = http"https://api.example.com".get() // HttpResource: get/getJson/post/postJson/put/delete
```

`prefix"raw"` means the call `prefix("raw")`, for **any identifier**. `re`, `file`, `http` and `duration` are
functions of `onion.Resources`, which is imported by default. Define a function to make your own
prefix: `sql"SELECT ..."` calls `sql("SELECT ...")`. For a value that is not a literal, call the
function: `file(path)`.

- The body is raw: a backslash stands for itself. `\"` is a quote, and keeps its backslash.
- `prefix"""raw"""` may span lines and hold quotes: `sql"""SELECT "id" FROM t"""`. Nothing is interpolated.
- No space may stand between the prefix and the quote.
- A keyword is never a prefix: `return"x"` means `return "x"`.
- An undefined prefix is the usual "method not found" error.

#### Reading a resource through a shape

`file"…"` has fixed getters: `text`, `lines`, `json`, `yaml`, `toml`, `xml`, `csv` and `csvRows`.
`http"…"` has `get`, `getJson`, `post`, `postJson`, `put` and `delete`. To read a resource as a
type of your own, pass a shape to `read`:

```onion
record Pt(x: Int, y: Int) {
  shape doc = json
  shape line = re"(-?\d+),(-?\d+)"
}

val one  = file"point.json".read(Pt::doc())        // Outcome[Pt]
val many = file"points.txt".eachLine(Pt::line())   // List[Outcome[Pt]]
val api  = http"https://example.com/p".read(Pt::doc())
```

Every defect names the file or URL. A file that cannot be read, or a request that fails, is a
defect too, not an exception.

### Pipeline Operator

```onion
5 |> double               // double(5)
5 |> add(3)               // add(5, 3) — first-argument injection
xs.map { x -> x * 2 }
  |> println              // a newline before |> continues the pipeline
"7" |> { s -> s + "!" }   // a lambda on the spot; `s` takes the value's type
```

`e |> f(args...)` injects `e` as the first argument; the right-hand side
may be a bare function name, an unqualified or method/static call, or a
lambda, which is called with `e`. After `m[key] |>` the parameter is a `T?`. Sits
between assignment and `||` in precedence.

### Operators

Precedence (highest first):

1. Member access / static access / indexing: `.` `?.` `::` `[]` `?[]`
2. Postfix: `++` `--` `!!` / cast `as`
3. Unary: `!` `-` `+` `~`
4. Multiplicative: `*` `/` `%`
5. Additive: `+` `-`
6. Shifts: `<<` `>>` `>>>` (`<<` on collections appends; a lambda may follow it in braces: `handlers << { e -> log(e) }`)
7. Range: `..` `..<`
8. Relational: `<` `>` `<=` `>=` `is` `in` `!in`
9. Equality: `==` `!=` (value), `===` `!==` (reference)
10. Bitwise AND: `&`
11. Bitwise XOR: `^`
12. Bitwise OR: `|`
13. Logical AND: `&&`
14. Logical OR / Elvis: `||` `?:` (same level, left to right)
15. Assignment: `=` and compound `+=` `-=` `*=` `/=` `%=` `&=` `|=` `^=` `<<=` `>>=` `>>>=`

Each row binds tighter than the one below it — `6 | 1 & 2` is `6 | (1 & 2)`,
not `(6 | 1) & 2`, and `a || b && c` is `a || (b && c)`, not `(a || b) && c`.

`==` on objects is value equality (`equals`), and `null` equals only `null`; `===` compares references. Two numbers compare by value whatever their types, also when one may be null: a `Long?` that holds `1L` equals `1`.
`<` `<=` `>` `>=` on a non-null `Comparable` (String, BigDecimal, LocalDate, a class
conforming to `Comparable`) mean `a.compareTo(b) < 0` etc.
Beside a `BigDecimal` or `BigInteger`, an `Int` or `Long` on either side of `<` `<=` `>` `>=` `+` `-` `*` `/` `%` is taken as one.
`x in xs` means `xs.contains(x)`, and `x !in xs` means `!xs.contains(x)`; on a map, `contains` asks for a key.
`+` performs string concatenation when either operand is a `String`.

## Imports and Modules

<!-- onion-example: fragment reason="Only the head of a file" -->
```onion
module my.pkg

import {
  java.util.*
  java.lang.Long as JLong;
}
```

`onion.*`, `java.lang.*`, `java.io.*`, `java.util.*` are imported by
default. Single-class imports of unknown classes are compile errors.

When several imports offer one simple name, the first of these is meant:

1. a class of a single-class import (`import { geo.Server }`)
2. an Onion class of the file's own module, or of a module imported with a wildcard (`import { geo.* }`)
3. a default import, `onion.*` first
4. any other wildcard import

So `Server` is `geo.Server` after `import { geo.* }`. A Java package does not hide a default import:
after `import { java.nio.file.* }`, `Files` is still `onion.Files`. Import `java.nio.file.Files as JFiles`
to use the other one. The error for a method that only the other class has says so.

## Entry Points

For `onion`/`runScript`, the entry point is, in order: an explicit class
with a `main` method; the `main` method of the top class; otherwise the
first top-level statement. Top-level statements, `def` functions and `val`/
`var` declarations form implicit scripts; `args: String[]` is available.

### Auto-CLI

A top-level `main` whose parameters are CLI-convertible types (`String`,
`Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, or an enum of the
same module, read by constant name) is invoked automatically with arguments
parsed from the command line:

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void { ... }
// $ onion greet.on world --count 5 --loud
```

- A parameter without a default is positional. One with a default becomes a `--name` flag, and a
  `Boolean` one a switch.
- A camelCase name also works in kebab-case: `makeSample` answers to `--make-sample` and
  `--makeSample`. Two parameters with the same flag, such as `parseURL` and `parseUrl`, are
  **E0093**.
- Values are converted to the declared types. A default is computed when the flag is absent. An
  error prints a usage line.
- When `main` returns an `Int`, that is the exit code. `onion run` and a packaged jar exit with
  `1` for any nonzero value.
- Everything after the script file on the `onion` command line goes to the script.

Two more forms take arrays:

```onion
def main(args: String[]): void { ... }              // raw argv, unparsed
def main(cmd: String, files: String[]): void { ... } // scalar prefix + rest collector
```

- A single `String[]` receives the command line as it is.
- A `String[]` at the end collects every argument after the required ones.
- Either may be written `List[String]`, and then it is a list.
- Such a `String[]` anywhere else, or with a default, is **E0095**.

A `List[T]` of any convertible type also stands beside flags, in a `main` and in a `tool`:

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void { ... }
// $ onion index.on a.md b.md --tags x --tags y
```

- Without a default it takes every positional argument that is left, which may be none. It must be
  the last parameter without a default: otherwise **E0095** (`main`) or **E0081** (`tool`).
- With a default it is a flag that may be repeated. The values replace the default.

## Class Files

### Parameter Names and Defaults

A compiled class keeps the names of its parameters and their defaults. A call to it may name
its arguments and leave out the ones with a default:

```onion
// geo.on, compiled first
record Endpoint(host: String, port: Int = 8080)
```

```onion
// use.on, run with the class files of geo.on
println(new Endpoint("a"))                  // Endpoint(host=a, port=8080)
println(new Endpoint("a").copy(port = 9))   // Endpoint(host=a, port=9)
```

The library computes the default. A changed default takes effect without recompiling the
program that uses it.

### The OnionSignature Attribute

A compiled class keeps its nullable types. `T?` in a return type, a parameter, a field
or a type argument is still `T?` when another compilation reads the class file.

```onion
// Lib.on, compiled first with `onionc -d out Lib.on`
class Lib {
public:
  static def maybe(s: String): String? = if s == "" { null } else { s }
}
```

```onion
// use.on, run with `-classpath out`
println(Lib::maybe("a").length())   // E0070, as in one compilation
```

A JVM descriptor and the JVM `Signature` attribute cannot say `T?`. The compiler
therefore writes a class-file attribute named `OnionSignature`:

- **Where:** on a method, a constructor or a field.
- **When:** only when the member's type mentions `?`. Other members get no attribute.
- **Content:** the signature text in UTF-8, filling the whole attribute. It holds no
  constant-pool index.

The text is a version, a colon, then the member's type:

```
OnionSignature ::= Version ':' ( MethodType | Type )
Version        ::= digit+
MethodType     ::= '(' Type* ')' Type
Type           ::= '?' NonNull | NonNull
NonNull        ::= Primitive | 'V' | 'N' | ClassType | TypeVariable | ArrayType
Primitive      ::= 'Z' | 'B' | 'S' | 'C' | 'I' | 'J' | 'F' | 'D'
ClassType      ::= 'L' BinaryName ( '<' TypeArgument+ '>' )? ';'
TypeVariable   ::= '!'? 'T' Name ';'
ArrayType      ::= '[' Type
TypeArgument   ::= '*' | '+' Type | '-' Type | Type
```

| Text | Meaning |
|------|---------|
| `?` before a type | nullable (`T?`) |
| `Z B S C I J F D` | `Boolean Byte Short Char Int Long Float Double` |
| `V`, `N` | `void`, `Nothing` |
| `Lpkg/Outer$Inner;` | a class, by its JVM internal name |
| `<...>` after a class name | its type arguments |
| `TName;` | a type variable; `!` before it means narrowed to non-null |
| `[` | one array dimension |
| `*`, `+T`, `-T` | the wildcards `?`, `? extends T`, `? super T` |

Apart from `?`, `!` and `N`, this is the grammar of a JVM signature. `?I` is `Int?`.

| Declaration | Attribute text |
|-------------|----------------|
| `def maybe(s: String): String?` | `1:(Ljava/lang/String;)?Ljava/lang/String;` |
| `def f(xs: List[String?], n: Int): Map[String, T?]?` | `1:(Ljava/util/List<?Ljava/lang/String;>;I)?Ljava/util/Map<Ljava/lang/String;?TT;>;` |
| `var note: String?` | `1:?Ljava/lang/String;` |

The version is `1`. A change that an older reader could not understand gets a new number.

**Fallback rule.** The attribute gives the member's types only when all of these hold:

1. the text parses and its version is known;
2. every class and type variable in it resolves;
3. its erasure equals the member's descriptor.

Otherwise the member is read from its descriptor and `Signature`, exactly as a Java
class is. A bad attribute never fails a compilation.

A class file from an older Onion compiler has no attribute. Its nullable parameters are
still read from the `onion.internal.Nullable` parameter annotation that compiler wrote.

## Warnings

`--warn off|on|error` sets the level; `--Wno codes` suppresses specific
warnings. Notable: W0006 unused parameter, W0012 null literal flowing into
a non-nullable type.

## Current Limitations

1. Generics are erased: there is no type information at run time. Type arguments are
   invariant, and wildcards stand in for variance. `Option`, `Result`, `Outcome`, `Future`,
   `Pair` and function types vary with what they hand out
2. Tail-call optimization covers direct and mutual self-recursion; not
   general CPS
3. Some diagnostics are still reported later in the pipeline than ideal

The compiler enforces a no-crash / no-miscompile bar via a mutation fuzzer, a
crash-reproducer corpus, and codegen-correctness tests.  If you do hit a crash
or a miscompilation, please file a minimal reproducer.

## Grammar Reference

`docs/grammar.txt` sketches the grammar. The parser is
`src/main/onion-late/onion/compiler/parser/OnionFastParser.on`.

## Next Steps

- [Standard Library](stdlib.md) - Built-in functions and classes
- [Compiler Architecture](compiler-architecture.md) - How the compiler works
- [Examples](../examples/overview.md) - Code examples
