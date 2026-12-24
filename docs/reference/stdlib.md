# Standard Library

Onion's standard library consists of built-in modules and interfaces for common functionality.

## Modules at a glance

| Area | Modules |
|------|---------|
| **I/O & system** | `IO` (console), `Files` (files + paths), `FileResource` (the `file"…"` literal), `Resources` (backs the `file"…"`/`http"…"`/`re"…"` literals as bare functions), `System`, `Proc` (subprocesses), `Args` (CLI), `Cli` (auto-CLI runtime) |
| **Network** | `Http` (HTTP client), `Url` (addresses, part by part), `HttpResource` (the `http"…"` literal), `Net` (TCP sockets), `Server` (HTTP server), `WebApi` (typed JSON API for a single-page app), `Sessions` (who is signed in), `RateLimit` (how often something may be tried) |
| **Data stores** | `Db` (SQL over JDBC) |
| **Archives** | `Archive` (zip, gzip) |
| **Concurrency** | `Future`, `Concurrent` (pools, repeated work, counters, locks, channels) |
| **Collections** | [collection methods](#collection-methods) (map/filter/fold, chunked/windowed, sumBy/maxBy), [`Iterable` methods](#iterable-methods), [`Map` methods](#map-methods), [`Set` methods](#set-methods), `Range` (the `a..b`/`a..<b` literal type), `Pair` (two typed values) |
| **Text** | `Strings` (case, split, pad, parse), `Text` (wrap/indent/table), `Regex` |
| **Numbers** | [number methods](#number-methods) (`n.abs()`, `d.round(2)`), `Math`, `OnionMath` (hyperbolic trig, `clamp`, `hypot`), `Stats` (sum/average/median/stddev), `Format` (grouping, bytes, durations) |
| **Data formats** | `Json`, `Yaml`, `Toml`, `Xml`, `Csv`, `Config` (dot-notation config access) |
| **Encoding** | `Codec` (base64/hex/url), `Hash` (md5/sha256/…) |
| **Functional** | `Option`, `Result`, `Future`, `Outcome` + `Defect` (reading external data) |
| **Positions** | `Origin` (where a value came from, in the text it was read out of) |
| **Boundaries** | `Shape` + `Shapes` (text <-> typed value), `Scalars`, `Lossless` + `Residue` (round-trip-preserving lens over a lossless shape) |
| **Date & random** | `DateTime`, `Rand` (choice/shuffle/sample/uuid) |
| **Testing & timing** | `Assert`, `Timing` |
| **Logging** | `Log` (levels, times, text or JSON lines) |

Most helpers are also usable as method chains, not only as static `Module::` calls —
collections (`list.filter { ... }.map { ... }`, `m.mapValues { ... }`), strings
(`"s".capitalize()`), hashing/encoding (`"pw".sha256()`, `"x".base64Encode()`), text
layout (`text.wrap(40)`), numeric aggregation (`nums.sum()`, `nums.average()`), and number
formatting (`(1536L).bytes()`, `(21L).ordinal()`).

## IO Module

Console input and output operations.

Standard input is decoded as UTF-8 when it is a pipe or a file, on every JDK; a Windows
console is decoded in its own code page (see
[Console encoding](../getting-started/installation.md#console-encoding-windows)).

### IO::println

Print a line to standard output:

```onion
IO::println("Hello, World!")
IO::println("Value: " + value)
IO::println()                          // an empty line
```

### IO::print

Print without newline:

```onion
IO::print("Enter name: ")
val name: String = IO::readln()
```

### IO::readln

Read a line of input from the user:

```onion
val name: String = IO::readln("What's your name? ")
IO::println("Hello, " + name)
```

`IO::input(prompt)` is the same operation callable directly by that name --
`readln(prompt)` is implemented in terms of it:

```onion
val name: String = IO::input("What's your name? ")
```

### IO::readLine

Read a line from standard input, or `null` at end of input. `IO::readln()` (no
prompt) is an alias for this:

```onion
val line: String? = IO::readLine()
```

### IO::readAll

Read all remaining standard input as a single string:

```onion
val everything: String = IO::readAll()
```

### Formatted Output

```onion
IO::printf("%s is %d\n", "age", 30)
val s: String = IO::format("%.2f", 3.14159)
```

### Error Output (stderr)

```onion
IO::eprint("warning: ")
IO::eprintln("disk almost full")
IO::eprintf("failed after %d retries\n", 3)
```

### Type-Safe Input

Read and parse a line as a specific type, throwing on invalid input; each has
an overload that prints a prompt first:

```onion
val age: Int = IO::readInt("Age: ")
val price: Long = IO::readLong("Price: ")
val ratio: Double = IO::readDouble("Ratio: ")
val ok: Boolean = IO::readBoolean("Continue? ")  // accepts true/yes/1, false/no/0
```

### Safe Input

Like the type-safe readers above, but return `null` instead of throwing on
invalid input or end of stream:

```onion
val n: Int? = IO::tryReadInt("N: ")
val d: Double? = IO::tryReadDouble("D: ")
val l: Long? = IO::tryReadLong("L: ")
```

### Line-Oriented I/O

```onion
val lines: List[String] = IO::readLines()  // reads until end of input
IO::eachLine { line -> IO::println(line) } // applies a callback to each remaining line
IO::printLines(["a", "b", "c"])            // one item per line
IO::printAll("a", "b", "c")                // varargs form of printLines
```

### Utility

```onion
IO::flush()    // flushes standard output
IO::newline()  // prints a blank line
IO::clear()    // clears the terminal screen (ANSI escape codes)
```

## System Module

Access to system-level operations via Java's `System` class.

### System::out

Standard output stream:

```onion
System::out.println("Direct system output")
System::out.print("No newline")
```

### System::in

Standard input stream:

```onion
import {
  java.io.BufferedReader;
  java.io.InputStreamReader;
}

val reader: BufferedReader = new BufferedReader(
  new InputStreamReader(System::in)
)
```

### System::currentTimeMillis

Get current time in milliseconds:

```onion
val time: Long = System::currentTimeMillis()
IO::println("Current time: " + time)
```

### System::getProperty

Get system properties:

```onion
val os: String = System::getProperty("os.name")
val user: String = System::getProperty("user.name")
val home: String = System::getProperty("user.home")
```

### System::exit

Exit the program:

```onion
System::exit(0)  // Success
System::exit(1)  // Error
```

## Math Module

Mathematical operations via Java's `Math` class.

### Math::random

Generate random number between 0.0 and 1.0:

```onion
val r: Double = Math::random()
val randomInt: Int = (Math::random() * 100) as Int
```

### Math::sqrt

Square root:

```onion
val result: Double = Math::sqrt(16.0)  // 4.0
```

### Math::pow

Exponentiation:

```onion
val result: Double = Math::pow(2.0, 3.0)  // 8.0
```

### Math::abs

Absolute value:

```onion
val abs1: Int = Math::abs(-10)     // 10
val abs2: Double = Math::abs(-3.14)  // 3.14
```

### Math::max / Math::min

Maximum and minimum:

```onion
val max: Int = Math::max(10, 20)    // 20
val min: Int = Math::min(10, 20)    // 10
```

### Math::floor / Math::ceil / Math::round

Rounding functions:

```onion
val floor: Double = Math::floor(3.7)  // 3.0
val ceil: Double = Math::ceil(3.2)    // 4.0
val round: Long = Math::round(3.5)    // 4
```

### Math::sin / Math::cos / Math::tan

Trigonometric functions (radians):

```onion
val sine: Double = Math::sin(Math::PI / 2)    // 1.0
val cosine: Double = Math::cos(0.0)           // 1.0
val tangent: Double = Math::tan(Math::PI / 4) // 1.0
```

### Math Constants

```onion
val pi: Double = Math::PI       // 3.14159...
val e: Double = Math::E         // 2.71828...
```

## Number Methods {: #number-methods }

`Int`, `Long` and `Double` have the common arithmetic as methods, so it reads in a chain.

```onion
(-3).abs()              // 3
10.max(3)               // 10, also min
120.clamp(0, 100)       // 100, the nearest value of the range
2.pow(10)               // 1024, an Int
255.toRadix(16)         // "ff"
2.345.round(2)          // 2.35, a half away from zero
2.5.round()             // 3, a Long
2.0.sqrt()              // 1.4142135623730951, also floor, ceil, pow
2.9.toInt()             // 2, also toLong, toDouble
```

- `abs` and `pow` of an `Int` or a `Long` throw `ArithmeticException` when the result does not fit.
- `min` and `max` of two types give the wider one: `5.max(2.5)` is a `Double`.
- `-3.abs()` is `-(3.abs())`. Put a negative literal in parentheses.
- `toInt` and `toLong` drop the fraction, and throw `ArithmeticException` when the type cannot hold the value.
  `(n as Int)` never throws: it gives the nearest or the wrapped value.
- For money, use `BigDecimal`: `round(2)` still gives a binary `Double`.

## OnionMath Module

An `onion.*` numeric module, distinct from the JDK's `Math`, covering hyperbolic
trig, safe rounding/clamping, and a random `Double`. For a random `Int` in a range, use
`Rand::nextInt(min, max)`. It is default-imported
like the rest of the standard library, so no explicit import is needed.

### OnionMath::sin / OnionMath::cos / OnionMath::tan / OnionMath::asin / OnionMath::acos / OnionMath::atan / OnionMath::atan2

Trigonometric and inverse trigonometric functions (radians):

```onion
val sine: Double = OnionMath::sin(OnionMath::PI / 2)     // 1.0
val angle: Double = OnionMath::atan2(1.0, 1.0)           // pi/4
```

### OnionMath::sinh / OnionMath::cosh / OnionMath::tanh

Hyperbolic trigonometric functions:

```onion
val h: Double = OnionMath::sinh(1.0)
```

### OnionMath::exp / OnionMath::log / OnionMath::log10

Exponential and logarithms:

```onion
val e2: Double = OnionMath::exp(1.0)     // e
val l: Double = OnionMath::log(OnionMath::E)   // 1.0
val l10: Double = OnionMath::log10(100.0)      // 2.0
```

### OnionMath::pow / OnionMath::sqrt / OnionMath::cbrt

Powers and roots:

```onion
val cube: Double = OnionMath::pow(2.0, 3.0)  // 8.0
val root: Double = OnionMath::sqrt(16.0)     // 4.0
val croot: Double = OnionMath::cbrt(27.0)    // 3.0
```

### OnionMath::abs / OnionMath::absFloat / OnionMath::absInt / OnionMath::absLong

Absolute value, by primitive type:

```onion
val a1: Double = OnionMath::abs(-3.14)
val a2: Int = OnionMath::absInt(-10)      // 10
val a3: Long = OnionMath::absLong(-10L)   // 10
```

### OnionMath::min / OnionMath::minInt / OnionMath::minLong / OnionMath::max / OnionMath::maxInt / OnionMath::maxLong

Minimum and maximum, by primitive type:

```onion
val lo: Int = OnionMath::minInt(10, 20)   // 10
val hi: Int = OnionMath::maxInt(10, 20)   // 20
```

### OnionMath::floor / OnionMath::ceil / OnionMath::round / OnionMath::roundFloat

Rounding functions:

```onion
val f: Double = OnionMath::floor(3.7)     // 3.0
val c: Double = OnionMath::ceil(3.2)      // 4.0
val r: Long = OnionMath::round(3.5)       // 4
val rf: Int = OnionMath::roundFloat(3.5f) // 4
```

### OnionMath::random

A random `Double`, tracked by the effect checker as a `Rand` effect. For a random `Int` in a
range, use `Rand::nextInt(min, max)` (below); its `max` is exclusive.

```onion
val r: Double = OnionMath::random()          // [0.0, 1.0)
val n: Int = Rand::nextInt(1, 11)            // 1 to 10
```

### OnionMath::signum / OnionMath::signumFloat

Sign of a number (`-1.0`, `0.0`, or `1.0`):

```onion
val s: Double = OnionMath::signum(-5.0)   // -1.0
```

### OnionMath::toRadians / OnionMath::toDegrees

Angle unit conversion:

```onion
val rad: Double = OnionMath::toRadians(180.0)  // pi
val deg: Double = OnionMath::toDegrees(OnionMath::PI)  // 180.0
```

### OnionMath::clamp / OnionMath::clampInt

Constrain a value to a range:

```onion
val c1: Double = OnionMath::clamp(15.0, 0.0, 10.0)  // 10.0
val c2: Int = OnionMath::clampInt(-5, 0, 10)        // 0
```

Swapped bounds (`min > max`) throw `IllegalArgumentException`.

### OnionMath::hypot

Hypotenuse without intermediate overflow/underflow:

```onion
val h: Double = OnionMath::hypot(3.0, 4.0)  // 5.0
```

### OnionMath Constants

```onion
val pi: Double = OnionMath::PI  // 3.14159...
val e: Double = OnionMath::E    // 2.71828...
```

## Origin

Where a value came from, in the text it was read out of — the runtime counterpart to the
compiler's own source locations. A parser that knows it failed on line 12 can say so,
instead of returning a bare `null`.

`source` is free-form: a file path, a URL, `"<stdin>"`, `"<literal>"`. Line and column are
1-based. A column of `0` means the position is known only to the line, which is what a
line-oriented parser can honestly report.

```onion
import { onion.Origin; }

val o = Origin::at("access.log", 12, 5)
println(o.describe())          // access.log:12:5

val lineOnly = Origin::atLine("data.json", 4)
println(lineOnly.describe())   // data.json:4
println(lineOnly.hasColumn())  // false
```

### Origin::at / Origin::atLine / Origin::spanning

`at(source, line, column)` spans a single character; `atLine(source, line)` records a line
with no column; `spanning(source, line, column, span)` covers `span` characters.

### origin.onLine / origin.inSource

Parsing a document line by line means each sub-parse reports positions relative to its own
line. `onLine` lifts one back into the whole document; `inSource` retargets it.

```onion
Origin::at("log.txt", 1, 3).onLine(40).describe()   // log.txt:40:3
```

### origin.describe

`file:line:column`, or `file:line` when only the line is known — the form every compiler
and editor already knows how to parse. `toString` returns the same.

## Pair

`onion.Pair[A, B]` is a record of two values, each with its own type: `record Pair[A, B](first: A, second: B)`. `xs.zip(ys)` gives a list of them.

```onion
def minMax(xs: List[Int]): Pair[Int, Int] = new Pair(xs.min(), xs.max())

val (low, high) = minMax([3, 1, 2])
println(high - low)                              // 2

foreach (name, age) in ["Ann", "Bob"].zip([30, 25]) {
  println(name + " " + (age + 1))                // Ann 31, Bob 26
}
```

When the two values have a meaning of their own, declare a record that names them.

## Outcome and Defect

The result of reading external data: either a value, or **every** reason it could not be
read. `Defect` is one thing that was wrong; `Outcome[T]` is a value or a list of them.
`isOk()`/`isBad()` say which case it is.

A `Defect` answers three questions a caller actually has — where in the text (`origin`,
which may be absent), where in the value (`path`), and what was expected against what was
found. `hasOrigin()` says whether a position is known at all, before `origin()` is read.

```onion
import { onion.Outcome; onion.Defect; onion.Origin; }

val d = Defect::at(Origin::atLine("config.json", 4), "port", "Int", "\"http\"")
println(d.describe())     // config.json:4: port: expected Int, found "http"
println(d.hasOrigin())    // true -- it knows where in config.json

val missing = Defect::of("name", "String", "absent")
println(missing.describe())     // name: expected String, found absent
println(missing.hasOrigin())    // false -- a missing key has no position to point at
```

### Why not Result?

Because of `zip`. `Result` is monadic: `bind` short-circuits, so the first bad field hides
the rest. A record with three malformed fields should report three defects in one pass.

```
Ok(f)   zip Ok(x)   = Ok(f(x))
Bad(d1) zip Ok(_)   = Bad(d1)
Ok(_)   zip Bad(d2) = Bad(d2)
Bad(d1) zip Bad(d2) = Bad(d1 ++ d2)     <- the reason this type exists
```

```onion
val a: Outcome[JInteger] = Outcome::bad(Defect::of("x", "Int", "p"))
val b: Outcome[JInteger] = Outcome::bad(Defect::of("y", "Int", "q"))
println(a.zip(b) { p, q -> p + q }.defects().size)   // 2, not 1
```

`bind` still short-circuits, because it must — the second computation may depend on the
first's value. Both are available, and `do[Outcome]` uses `bind`.

### Reading many values

`all` is all-or-nothing and accumulates every defect. When a partial result is still worth
having — a log file where the good lines matter — `values` and `defects` keep both.

```onion
val os: List[Outcome[JInteger]] =
  [Outcome::ok(1), Outcome::bad(Defect::of("a", "Int", "x")), Outcome::ok(3)]

println(Outcome::values(os).size)    // 2
println(Outcome::defects(os).size)   // 1
println(Outcome::all(os).isOk())     // false
```

### Positioning a nested or per-line read

`under` prefixes every defect's path; `onLine` lifts positions reported relative to one
line back into the whole document.

```onion
o.under("address")     // "city" becomes "address.city"
o.onLine(40)           // a defect at line 1 of a fragment becomes line 40 of the file
```

## Shape

A partial, potentially bidirectional correspondence between external text and a typed
value. `Shape[T]` reads text into a `T` and — when the correspondence is invertible —
renders one back.

```onion
import { onion.Shape; onion.Shapes; onion.Outcome; }

val r = pointShape.parse("3,4")
if r.isOk() { println(r.get()) }
println(pointShape.print(pt))
```

### Two laws, deliberately kept apart

```
L1  round-trip      parse(print(v)) == Ok(v)     guaranteed wherever print exists
L2  normalization   print(parse(t)) == t         false in general
```

L2 fails for ordinary reasons — `"007"` is a perfectly good `Int` that prints back as
`"7"`. A shape satisfying L2 as well is *lossless*, which is rare and is what a lens
needs. Most shapes are L1-only, and saying which is the difference between a reversible
language and one that claims to be.

### canPrint

Not every shape can render. A regex with a `\s+` separator has no unique rendering, so
the shape is read-only and `canPrint()` says so before `print` is called — rather than
the method silently not existing.

### printable

`printable(v)` says whether a value is one the shape can print and read back. The round-trip L1
holds on this domain, not on every value of `T`: a fixed-width shape cannot print a name longer
than its column. The default admits every value; override it to state a narrower domain. The
build samples values and checks `parse(print(v)) == Ok(v)` for each one `printable` admits; a
value that does not come back is **E0114**.

### describe

`describe()` names what a shape reads, for use in diagnostics — `re"\d+-\d+"` for a
regex shape, for instance. It is what an `UnsupportedOperationException` from `print`
or `printLossless` quotes to say *which* shape refused, since "this shape is not
invertible" is useless on its own.

### Component failures accumulate

Reading two `Int` components out of `"abc,def"` reports **two** defects, not the first
one. That is what `Outcome`'s accumulating `zip` is for.

### Lossless shapes and lenses

A shape that also satisfies L2 is *lossless* — `isLossless()` says so, and
`parseLossless(text[, origin])` reads a `Lossless[T]` instead of a plain `T`: the value
plus the `Residue` of everything around it (comments, spacing, key order, original
value spellings). `printLossless(value, residue)` renders back through that residue —
unchanged parts reproduce byte for byte, and only deliberately changed values re-render.
`Residue` is opaque; hand it back only to the shape that produced it.

`file(p).readLossless(shape)` gives the shape the text without a leading byte order mark
(BOM), as `read(shape)` does. `render()` puts the mark back, so the round trip stays byte
for byte for every lossless shape, yours included.

`Lossless[T]` is the lens itself: `value()`/`residue()` read the pair, `withValue(v)`
swaps the value while keeping the residue, and `edit { v -> ... }` focuses an update.
`render()` reassembles the text:

```onion
val r   = file"app.conf".readLossless(configShape).get()
val out = r.edit { v -> v.copy(port = 9090) }.render()
// diff app.conf out  ->  one changed line
```

`Shapes::regex` and `Shapes::json` build the shapes behind `shape name = re"..."` /
`shape name = json`, and `Shapes::config` and `Shapes::yaml` build the lossless shapes
behind `shape name = config` / `shape name = yaml` -- all four for when you want the
`Shape[T]` value directly instead of the sugar.

The `config` format is line-based: each line is `key = value` (the first `=` splits,
spacing around it is free), a line whose trimmed text starts with `#` is a whole-line
comment, and a blank line is ignored. There is no inline-comment syntax -- a `#` after
a value on the same line is read as part of that value, not stripped (`host =
example.com  # primary` parses `host` as `"example.com  # primary"`). Put a comment on
its own line instead. A `String` component's value is trimmed like any other scalar,
unless it is in double quotes: `name = "  padded  "` reads as `  padded  `. `print`
quotes a `String` value when it is padded or starts with `"`, and writes every other
value unquoted. Inside the quotes only `\"` and `\\` are escapes, so `\n` stays two
characters. A quoted value with no closing `"`, or a bare `"` inside, is a `Defect`.

### Structured JSON and JSON Schema

A json shape's components may also be an enum, a `java.time` value, `BigDecimal`, `BigInteger`,
`UUID`, `URI`, a nested record that
declares a json shape, `List[T]` and `Map[String, T]` of these, and `T?` of any of these (the key may be
absent or `null`); a defect inside a structure carries its path (`actions[2].owner`).
`Shapes::json(names, tags, nested, build, explode)` is the overload behind that: the tags
take `List[K]`, `Map[K]`, `Nested`, a trailing `?` and, for a component with a default, a trailing `=` (see
`Shapes::isMissing(part)`), and `nested` holds a `Function0` returning
the nested shape for each `Nested` component (`null` for the others). `Shapes::ofClass(type)`
is that shape for a class: the one it declares, or a built-in one for an enum, a date and the like.

`hasJsonSchema()` answers whether a shape can describe what it reads as a JSON Schema —
true only for a json shape. `jsonSchema()` returns that schema as JSON text: an `object`
with one property per component, `required` listing every non-nullable one without a default, and
`additionalProperties: false`, recursing into arrays and nested objects — the form an
LLM's structured-output mode takes:

```onion
val schema = Json::parse(summaryShape.jsonSchema())   // embed in a request body
```

Any other shape's `jsonSchema()` throws `UnsupportedOperationException`, as does a
recursive record's, which has no finite inline schema.

`describe(component, text)` returns a shape whose JSON Schema carries `text` as
`component`'s `"description"`; parsing, printing and every other component are unchanged,
and calls chain (`s.describe("owner", "...").describe("task", "...")`). It throws the same
`UnsupportedOperationException` as `jsonSchema()` when `hasJsonSchema()` is false, and
`IllegalArgumentException` for a component the shape does not have (RFC #1960, option 3).

### Combinators

- `eachLine(text[, origin])` — one `Outcome[T]` per line, keeping both the lines that
  read and the defects of the ones that didn't (`Outcome::values`/`Outcome::defects`
  split them apart). Use this over `lines()` when a partial result is meaningful, as in
  a log file where most lines parse.
- `lines()` — a `Shape[List[T]]` reading one value per line, all or nothing.
- `sepBy(separator)` — a `Shape[List[T]]` split on a literal separator, all or nothing.
- `list()` — a `Shape[List[T]]` over a JSON array, for a JSON shape only.
- `xmap(forward, backward)` — transports a shape along an isomorphism; both directions
  are required so `print` isn't silently destroyed.
- `orElse(other)` — this shape, or `other` when it doesn't read; reports both shapes'
  defects when neither does. Prints with this shape.

## Scalars Module

Strict scalar parsing for boundary derivations, used by `record ... from re"..."`/`shape`
generated code (and callable directly) wherever the JDK's own parser is too lenient to
serve as one.

### Why not `Boolean::parseBoolean`?

Every `java.lang.X.parseX` rejects malformed input by throwing — except
`Boolean::parseBoolean`, which maps everything that isn't `"true"` to `false`. That is
the one failure mode a parser must never have: `"maybe"`, `"yes"` and `"1"` would all
silently become `false` with nothing to indicate the data was wrong.

```onion
Scalars::toBoolean("TRUE")     // true
Scalars::toBoolean("false")    // false
Scalars::toBoolean("yes")      // throws IllegalArgumentException
Scalars::isBoolean("yes")      // false -- check before you call toBoolean
```

`toBoolean` throws `IllegalArgumentException`, the supertype of the
`NumberFormatException` the numeric parsers throw, so a derivation catches both the
same way.

### Scalars::read

Reads `text` as the scalar kind named by `tag` (one of `String`, `Int`, `Long`,
`Double`, `Float`, `Boolean`, `Short`, `Byte`), reporting a positioned `Defect` rather
than throwing.

```onion
import { onion.Scalars; onion.Outcome; }

val port: Outcome[Object] = Scalars::read("Int", "8080", null, "port")
println(port.get())                                    // 8080

val bad: Outcome[Object] = Scalars::read("Int", "http", null, "port")
println(bad.defects().get(0).describe())                // port: expected Int, found http
```

`origin` (an `Origin` or `null`) positions the defect in the source text; `path` names
where in the value being built this field belongs.

### Scalars::coerce

Coerces an already-parsed document value (from `Json`/`Yaml`/...) to the scalar kind
named by `tag`. Unlike `read`, the value arrives typed — a JSON number is already a
`Number`, so this narrows rather than parses; a value of the wrong shape entirely (a
string where an `Int` was required) is a defect, not a silent `null`.

```onion
Scalars::coerce("Int", 8080, null, "port")        // Outcome::ok(8080)
Scalars::coerce("Int", "8080", null, "port")      // Outcome::ok(8080) -- numeric string still parses
Scalars::coerce("Int", [1, 2], null, "port")      // a defect: expected Int, found an array
```

Both `read` and `coerce` speak the same tag vocabulary as the compiler's own scalar
conversion table, so a `shape`/`from re"..."` derivation and hand-written code using
`Scalars` directly report defects the same way.

### Scalars::isStrictDecimal and Scalars::integral

The two checks `read` and `coerce` are built on.

```onion
Scalars::isStrictDecimal("1.5e3")   // true: sign, digits, fraction, exponent
Scalars::isStrictDecimal("NaN")     // false, like "Infinity", "1.5f" and "0x1p3"
Scalars::integral(42, 0L, 255L)     // 42
Scalars::integral(42.5, 0L, 255L)   // null: not a whole number
Scalars::integral(300, 0L, 255L)    // null: outside the range
```

- `isStrictDecimal(text)`: true for a plain decimal or scientific-notation number. `null` is false.
- `integral(n, min, max)`: `n` as a `Long` when it is a whole number within `[min, max]`,
  else `null`. A number never wraps or truncates into a different one.

## Function Interfaces

Built-in function types for lambdas and closures. Write them as arrows: `Int -> Int`, `(Int, Int) -> Int`, `() -> Int`, and `(Int -> Int)?` for a nullable one. They are the interfaces `onion.Function0` to `Function10` that Java sees. You can call a value with `f(args)` as a shorthand for `f.call(args)`.

### Function0

Function with no parameters:

```onion
val func: () -> Int = () -> { return 42; }
val result: Int = func()
```

### Function1

Function with one parameter:

```onion
val double: Int -> Int = (x: Int) -> { return x * 2; }
val result: Int = double(5)
```

### Function2

Function with two parameters:

```onion
val add: (Int, Int) -> Int = (x: Int, y: Int) -> { return x + y; }
val result: Int = add(3, 7)
```

### Function3 through Function10

Functions with 3 to 10 parameters follow the same pattern.

## Wrapper Classes

Java wrapper classes for primitives (accessed with `J` prefix in some contexts).

### JInteger

Integer operations:

```onion
val i: Int = JInteger::parseInt("42")
val s: String = JInteger::toString(42)
val max: Int = JInteger::MAX_VALUE
val min: Int = JInteger::MIN_VALUE
```

### JLong

Long operations:

```onion
val l: Long = JLong::parseLong("1234567890")
val s: String = JLong::toString(1234567890L)
```

### JDouble

Double operations:

```onion
val d: Double = JDouble::parseDouble("3.14")
val s: String = JDouble::toString(3.14)
```

### JBoolean

Boolean operations:

```onion
val b: Boolean = JBoolean::parseBoolean("true")
val s: String = JBoolean::toString(true)
```

## Common Java Classes

Frequently used Java standard library classes.

### String

String operations (automatically available):

```onion
val text: String = "Hello, World!"
val upper: String = text.toUpperCase()
val lower: String = text.toLowerCase()
val length: Int = text.length()
val sub: String = text.substring(0, 5)
val contains: Boolean = text.contains("World")
val starts: Boolean = text.startsWith("Hello")
val ends: Boolean = text.endsWith("!")
val first: Char = text[0]            // the character at an index
foreach c in text { print(c) }       // walks the characters
```

### StringBuilder

Efficient string building:

```onion
import { java.lang.StringBuilder; }

val builder: StringBuilder = new StringBuilder()
builder.append("Hello")
builder.append(" ")
builder.append("World")
val result: String = builder.toString()
```

### ArrayList

Dynamic arrays:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]
list.add("First")
list << "Second"  // Using << operator
val size: Int = list.size()
val item: Object = list.get(0)
list.remove(0)
val empty: Boolean = list.isEmpty()
```

### HashMap

Key-value maps:

```onion
import { java.util.HashMap; }

val map: HashMap[String, String] = new HashMap[String, String]
map.put("key1", "value1")
map.put("key2", "value2")
val value: Object = map.get("key1")
val has: Boolean = map.containsKey("key1")
val size: Int = map.size()
```

### File

File operations:

```onion
import { java.io.File; }

val file: File = new File("data.txt")
val exists: Boolean = file.exists()
val isFile: Boolean = file.isFile()
val isDir: Boolean = file.isDirectory()
val name: String = file.getName()
val path: String = file.getPath()
val length: Long = file.length()
```

### BufferedReader

Reading text:

```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

val reader: BufferedReader = new BufferedReader(
  new FileReader("file.txt")
)

var line: String? = null
while (line = reader.readLine()) != null {
  IO::println(line)
}

reader.close()
```

### BufferedWriter

Writing text:

```onion
import {
  java.io.BufferedWriter;
  java.io.FileWriter;
}

val writer: BufferedWriter = new BufferedWriter(
  new FileWriter("output.txt")
)

writer.write("Hello, World!")
writer.newLine()
writer.close()
```

## Range

The runtime type behind the range literals `a..b` (inclusive) and `a..<b` (exclusive),
`onion.Range`. It is `Iterable[Int]`, so it works directly in `foreach` and with the
[`Iterable` methods](#iterable-methods), but it also exposes its own small set of members:

```onion
val r = 2..5                 // Range(2..<6), inclusive endpoint folded in
r.start()                    // 2, the first value
r.endExclusive()             // 6, one past the last value (works the same for a..<b)
r.isEmpty()                  // false
r.size()                     // 4
r.contains(3)                // true
r.contains(9)                // false
r.toString()                 // "Range(2..<6)"; empty ranges print "Range(empty)"

foreach i: Int in r { IO::println(i) }   // 2 3 4 5

val evens = (1..10).filter { x -> x % 2 == 0 }   // a List[Int]: [2, 4, 6, 8, 10]
evens.size                   // 5
```

## Iterable Methods

The methods every `Iterable` has: a range, a `Deque`, `m.values()`, a `List`, a `Set`.
They are written in Onion, in the prelude, and need no import. The receiver must not be `null`.
They replaced the `onion.Iterables` class: see [Migrating to 1.0](../migration/pre-1.0.md).

```onion
val r = 1..5
r.toList()                                  // [1, 2, 3, 4, 5]; a new mutable List
r.map((x: Int) -> x * 2)                    // [2, 4, 6, 8, 10]; a new mutable List
r.filter((x: Int) -> x % 2 == 0)            // [2, 4]; a new mutable List
r.foldl(0, (acc: Int, x: Int) -> acc + x)   // 15; the start value when there are no elements
r.exists((x: Int) -> x > 4)                 // true if at least one element is accepted
r.forAll((x: Int) -> x > 0)                 // true if every element is accepted (true when empty)
```

- `foldl` goes left to right: `f(f(f(init, x1), x2), x3)`.
- `exists` and `forAll` stop at the first element that decides the answer.
- A predicate that returns `null` counts as `false` in `filter`, `exists` and `forAll`.
- A trailing lambda works too: `r.map { x -> x * 2 }`, `r.foldl(0) { acc, x -> acc + x }`.

### Grouping, ordering and the rest

These do what the `List` method of the same name does. The receiver stays as it is.

```onion
val r = 1..5
r.groupBy(x -> x % 2)                               // {1=[1, 3, 5], 0=[2, 4]}
r.countBy(x -> x % 2)                               // {1=3, 0=2}
r.partition(x -> x > 3)                             // [[4, 5], [1, 2, 3]]
r.sortedBy(x -> -x)                                 // [5, 4, 3, 2, 1]
r.sortedByDescending(x -> x)                        // [5, 4, 3, 2, 1]
r.sortedWith((a, b) -> b - a)                       // [5, 4, 3, 2, 1]
r.maxBy(x -> x % 4)                                 // 3
r.minBy(x -> x % 4)                                 // 4
r.sumBy(x -> x * 2)                                 // 30
r.count(x -> x > 3)                                 // 2
r.find(x -> x > 3)                                  // 4
r.flatMap(x -> [x, x])                              // [1, 1, 2, 2, ...]
r.mapNotNull(x -> if x > 3 { x } else { null })     // [4, 5]
r.associateBy(x -> "k" + x)                         // {k1=1, k2=2, ...}
r.associateWith(x -> x * x)                         // {1=1, 2=4, ...}
r.join(", ")                                        // "1, 2, 3, 4, 5"
r.reduce((a, b) -> a * b)                           // 120
r.fold(100, (a, x) -> a + x)                        // 115; the same as foldl
r.first()                                           // 1
r.last()                                            // 5
r.take(2)                                           // [1, 2]
r.drop(2)                                           // [3, 4, 5]
r.takeLast(2)                                       // [4, 5]
r.dropLast(2)                                       // [1, 2, 3]
r.scan(0, (a, x) -> a + x)                          // [0, 1, 3, 6, 10, 15]
r.takeWhile(x -> x < 3)                             // [1, 2]
r.dropWhile(x -> x < 3)                             // [3, 4, 5]
r.chunked(2)                                        // [[1, 2], [3, 4], [5]]
r.windowed(4)                                       // [[1, 2, 3, 4], [2, 3, 4, 5]]
r.zip(["a", "b"]).size                              // 2 pairs: Pair(1, a), Pair(2, b)
r.zip(["a", "b"], (n, s) -> s + n)                  // [a1, b2]
r.withIndex()                                       // {0=1, 1=2, ...}
r.mapIndexed((i, x) -> i * x)                       // [0, 2, 6, 12, 20]
r.forEachIndexed((i, x) -> println(i + ": " + x))
r.indexOfFirst(x -> x > 3)                          // 3
r.reverse()                                         // [5, 4, 3, 2, 1]
r.reversed()                                        // the same; works on Java 17 too
r.filterIsInstance(Circle::class)                   // the elements that are a Circle, as a List[Circle]
r.distinct()                                        // [1, 2, 3, 4, 5]
r.toSet()                                           // the elements as a Set
r.any(x -> x > 4)                                   // true; the same as exists
r.all(x -> x > 4)                                   // false; the same as forAll
r.none(x -> x > 9)                                  // true
r.averageBy(x -> x * 2)                             // 6.0
r.mkString("-")                                     // "1-2-3-4-5"
r.contains(3)                                       // true
r.isEmpty()                                         // false
r.isNotEmpty()                                      // true
```

`maxBy`, `minBy`, `find`, `first`, `last` and `reduce` return `T?` here: null when there is no such element.
`take`, `takeWhile` and `first` read no further than they need to.

Elements with a natural order can be sorted, and numbers have an average.
For no elements, `min` and `max` throw `NoSuchElementException` and `average` is `0.0`:

```onion
val r = 1..5
r.sorted()              // [1, 2, 3, 4, 5]
r.sortedDescending()    // [5, 4, 3, 2, 1]
r.min()                 // 1
r.max()                 // 5
r.minOrNull()           // 1
r.maxOrNull()           // 5
r.average()             // 3.0
```

### `map`, `filter` and `toList` on a List or a Set

A `List` and a `Set` have a `map`, `filter` or `toList` of their own. Which one a call
reaches depends on the receiver's declared type:

| Declared type | `map`, `filter` | `toList` |
|---------------|-----------------|----------|
| `Set`, `HashSet`, `TreeSet`, another Set class | a new `Set` | a new `List` |
| Everything else: `List`, `ArrayList`, `Range`, `ArrayDeque`, `Iterable`, ... | a new `List` | a new `List` |

### A collection method returns a new collection you can change

This holds for every collection method called on a value: `xs.take(2)`, `m.keys()`,
`s.union(t)`. The receiver never changes. Nested results (`groupBy`, `partition`, `zip`,
`chunked`) are new and mutable too.

```onion
val xs: List[Int] = [1, 2, 3]
val ys = xs.map { x -> x * 2 }
ys.add(8)                           // ys is [2, 4, 6, 8]; xs is unchanged
```

- **Java's own immutable factories are the exception.** What they return cannot change.
- **For a read-only result,** wrap it: `java.util.Collections::unmodifiableList(xs.take(2))`.

`exists`, `forAll` and `foldl` are the same for every receiver.

### `fold`, `reduce` and `foldl` start from your value

The result of `xs.fold(init, f)`, `xs.reduce(init, f)` and `foldl` is the start value or a
value `f` returned. When the start value is a non-null primitive and the lambda only
returns primitives, the result is not null, and assigning it to an `Int` gives no `[W0015]`:

```onion
val total: Int = xs.fold(0) { a, b -> a + b }        // no warning
val t: Int = keys.fold(0) { a, k -> m.get(k) }      // [W0015]: Map.get can return null
```

A lambda that returns `null` still gets `[W0012]`, and a nullable initial value
(`Int?`) is `E0070`, as before. `[W0015]` stays for a lambda that returns a Java
value such as `m.get(k)`, for a function value that is not a lambda, and for
other generic statics such as `Objects::requireNonNullElse`.

### Sorting a List

```onion
val xs: List[Int] = [3, 1, 2]
xs.sort()                             // [1, 2, 3]; a new mutable List, xs is unchanged
xs.sort((a, b) -> b - a)              // xs is now [3, 2, 1]: java.util.List's own method, in place
val ys = xs.sort((a, b) -> a - b)     // [E0000]: that method returns void
```

- `xs.sort()` uses the elements' natural order. They must be `Comparable`:
  `[new Object()].sort()` is a compile error.
- For a sorted copy by a key, use `xs.sortedBy { x -> key }`.

## Option Module

Provided via `onion.Option`.

- `Option::some(value)` / `Option::none()` / `Option::of(value)`
- `opt.isDefined()` / `opt.isEmpty()` / `opt.get()` — `get()` throws `NoSuchElementException` on `None`
- `opt.getOrElse(defaultValue)` / `opt.orElseGet(() -> default)` / `opt.orNull()`
- `opt.orElseThrow()` / `opt.orElseThrow(() -> customException)`
- `opt.orElse(otherOption)`
- `opt.map(f)` / `opt.flatMap(f)` / `opt.filter(predicate)` / `opt.forEach(action)`
- `opt.contains(value)` / `opt.exists(predicate)`
- `opt.fold(() -> ifEmpty, v -> ifPresent)` — collapse to a single value
- `opt.toList()` — zero- or one-element list

## Result Module

Provided via `onion.Result`.

- `Result::ok(value)` / `Result::err(error)`
- `Result::ofNullable(value, errorIfNull)` / `Result::trying(operation)`
- `res.isOk()` / `res.isErr()` / `res.get()` / `res.getError()` — `get()` throws on `Err`, `getError()` throws on `Ok`
- `res.map(f)` / `res.mapError(f)` / `res.flatMap(f)` / `res.toOption()`
- `res.getOrElse(default)` / `res.orElseGet(() -> default)` / `res.orNull()`
- `res.getOrThrow()` / `res.getOrThrow(e -> customException)` — throws the error (wrapped if not a `Throwable`) or a mapped exception
- `res.forEach(action)` / `res.forEachError(action)`
- `res.fold(e -> ifErr, v -> ifOk)` — collapse to a single value
- `res.recover(e -> value)` / `res.recoverWith(e -> otherResult)` — rescue an `Err`
- `res.exists(predicate)` / `res.toList()`
- Match by case: `case o: Result.Ok` / `case e: Result.Err`, then `o.value()` / `e.error()` at the scrutinee's type arguments; a `match` with both cases is exhaustive (see [Matching Nested Java Types](../guide/control-flow.md#matching-nested-java-types)). `Option.Some`/`Option.None` and `Outcome.Ok`/`Outcome.Bad` match the same way.

## Future Module

Provided via `onion.Future`. Represents asynchronous computations.

### Creating Futures

```onion
// Already completed with a value
val done: Future[Int] = Future::successful(42)

// Already failed
val fail: Future[Int] = Future::failed(new RuntimeException("error"))

// Run async on background thread
val async: Future[String] = Future::async { compute() }

// Async with exception handling
val safe: Future[Int] = Future::asyncThrowing {
  riskyOperation()
}

// Delay
val delayed: Future[Void] = Future::delay(1000L)  // 1 second
```

A zero or negative delay completes at once, so `Future::delay(deadline - Timing::millis())` is safe once the deadline has passed.

**On Java 21 or later, each task of `Future::async` has a virtual thread.** Tens of thousands of
tasks may wait at the same time, and a task may `await` others that it started.

- Before Java 21 the tasks share one thread per core. Keep tasks that wait on each other few there,
  or use a `Concurrent::pool`.
- `ONION_JAVA_OPTS=-Donion.future.virtualThreads=false` goes back to the shared threads.
- `Future::delay` holds no thread while it waits, on any version.

### Transformation Methods

```onion
val f: Future[Int] = Future::successful(10)

// Transform the value
f.map((x: Int) -> { return x * 2; })  // Future[Int] = 20

// Chain async operations
f.flatMap((x: Int) -> { return Future::successful(x + 1); })

// Filter (fails if predicate false)
f.filter((x: Int) -> { return x > 0; })

// Alias for flatMap (used by do notation)
f.bind((x: Int) -> { return Future::successful(x); })
```

### Error Handling

```onion
val f: Future[Int] = Future::failed(new RuntimeException("oops"))

// Recover with value
f.recover((e: Throwable) -> { return 0; })

// Recover with another Future
f.recoverWith((e: Throwable) -> { return Future::successful(42); })

// Transform error
f.mapError((e: Throwable) -> { return new CustomException(e); })
```

### Callbacks

```onion
val f: Future[String] = Future::async { "result" }

f.onSuccess((value: String) -> { IO::println(value); })
f.onFailure((error: Throwable) -> { IO::println(error); })
f.onComplete(
  (value: String) -> { IO::println("ok: " + value); },
  (error: Throwable) -> { IO::println("err: " + error); }
)
```

### Blocking Operations

```onion
val f: Future[Int] = Future::successful(42)

f.await()              // Block and get result (throws on failure)
f.awaitTimeout(5000L)  // Block with timeout in ms
f.getOrElse(0)         // Get result or default on failure
```

### Status Queries

```onion
f.isCompleted()  // true if done (success or failure)
f.isSuccess()    // true if completed successfully
f.isFailure()    // true if completed with error
```

These are **non-blocking** — they report the future's *current* state, so a future
that is still running reports both `isSuccess()` and `isFailure()` as `false`. To wait
for the outcome, use `await()`/`getOrElse()` (or `onSuccess`/`onFailure`/`recover`)
rather than polling `isFailure()`.

### Combining Futures

```onion
val f1: Future[Int] = Future::successful(1)
val f2: Future[Int] = Future::successful(2)

// Zip into tuple-like array
f1.zip(f2)  // Future[List[Object]] = [1, 2]

// Race: first to complete wins
f1.race(f2)

// Wait for all
Future::all(f1, f2, f3)  // Future[List[Int]] = [1, 2, 3]
Future::all([f1, f2, f3])  // same, but takes a List[Future[T]] built at runtime

// First to complete
Future::first(f1, f2, f3)
```

### Conversions

```onion
val f: Future[Int] = Future::successful(42)

f.toOption()  // Option[Int] - Some(42) or None (blocks)
f.toResult()  // Result[Int, Throwable] (blocks)
f.underlying() // Java CompletableFuture for interop

// The reverse direction: wrap a Java CompletableFuture as a Future
val cf: java.util.concurrent.CompletableFuture[Int] = someJavaApi()
val wrapped: Future[Int] = Future::fromCompletableFuture(cf)
```

### Do Notation Support

Future works with do notation for sequential async composition:

```onion
val result: Future[Int] = do[Future] {
  x <- Future::async { fetchA() }
  y <- Future::async { fetchB(x) }
  yield x + y
}
```

## Rand Module

Random number generation utilities via `onion.Rand`.

### Rand::nextInt / nextLong / nextDouble / nextBoolean

Generate random numbers:

```onion
val randomInt: Int = Rand::nextInt()            // Random Int
val randomLong: Long = Rand::nextLong()         // Random Long
val randomDouble: Double = Rand::nextDouble()   // 0.0 to 1.0
val randomBool: Boolean = Rand::nextBoolean()   // Random Boolean
```

### Rand::nextInt (bounded)

Generate a random integer in a range:

```onion
val dice: Int = Rand::nextInt(6) + 1      // 1 to 6
val percent: Int = Rand::nextInt(100)     // 0 to 99
val d20: Int = Rand::nextInt(1, 21)       // 1 to 20 (min, exclusive max)
```

The `max` is exclusive, as in `a..<b`, Java's `ThreadLocalRandom` and Kotlin's
`Random.nextInt(from, until)`. So `Rand::nextInt(0, xs.size)` is a valid index of `xs`.
`OnionMath`'s `randomInt`, whose `max` was inclusive, was removed
(see `docs/migration/pre-1.0.md`).

### Rand::nextLong (bounded)

Generate a random long in a range:

```onion
val bigId: Long = Rand::nextLong(1000000L)   // 0 to 999999
```

### Rand::nextDouble (bounded)

```onion
val small: Double = Rand::nextDouble(10.0)         // 0.0 to 10.0
val ranged: Double = Rand::nextDouble(1.0, 2.0)    // 1.0 to 2.0
```

### Rand::choice

Pick one random element from a list:

```onion
val colors: List[String] = ["red", "green", "blue"]
val picked: String = Rand::choice(colors)
```

### Rand::shuffle

Shuffle an array, returning a shuffled list:

```onion
val cards: List[String] = ["A", "B", "C", "D"]
val shuffled: List[String] = Rand::shuffle(cards)
```

### Rand::sample

Pick `n` distinct random elements from a list, without replacement:

```onion
val deck: List[String] = ["A", "B", "C", "D", "E"]
val hand: List[String] = Rand::sample(deck, 3)   // 3 distinct cards
```

### Rand::uuid

Generate a random UUID string:

```onion
val id: String = Rand::uuid()   // e.g. "3fa85f64-5717-4562-b3fc-2c963f66afa6"
```

### Rand::token

Make a secret that nobody can guess, for a reset link or an API key:

```onion
val token: String = Rand::token()      // 43 characters, safe in a URL; 256 random bits
val short: String = Rand::token(16)    // from 16 random bytes, the least it accepts
```

## Assert Module

Testing assertions via `onion.Assert`. Throws `AssertionError` on failure.

### Basic Assertions

```onion
Assert::isTrue(x > 0)
Assert::isFalse(list.isEmpty())
Assert::equals(expected, actual)
Assert::notEquals(a, b)
```

Each of these also has an overload taking a custom failure message as the last argument:

```onion
Assert::isTrue(x > 0, "x must be positive")
Assert::isFalse(hasErrors, "must not have errors")
Assert::equals(expected, actual, "expected and actual should match")
Assert::notEquals(a, b, "a and b should differ")
```

`Assert::equals` on texts of several lines shows which lines differ:

```text
The texts differ from line 4 on (- expected, + actual):
    ...
    b
    c
  - d
  + D
    e
```

### Null Assertions

```onion
Assert::notNull(result)
Assert::isNull(errorMessage)
```

These also accept a custom failure message:

```onion
Assert::notNull(result, "result must not be null")
Assert::isNull(errorMessage, "errorMessage should be null")
```

### Explicit Failure

```onion
if invalidState {
  Assert::fail("Should not reach here")
}
```

## Timing Module

Time measurement utilities via `onion.Timing`.

### Getting Current Time

```onion
val startNanos: Long = Timing::nanos()     // High-precision (System.nanoTime)
val startMillis: Long = Timing::millis()   // Wall clock (System.currentTimeMillis)
```

### Measuring Elapsed Time

```onion
val start: Long = Timing::nanos()
// ... some operation ...
val elapsedNs: Long = Timing::elapsedNanos(start)      // Elapsed in nanoseconds
val elapsedMs: Double = Timing::elapsedMs(start)       // Elapsed in milliseconds (double, sub-ms precision)
val elapsedMillis: Long = Timing::elapsedMillis(start) // Elapsed in milliseconds since a Timing::millis() start
```

### Formatting Time

```onion
val nanos: Long = 1234567890L
val formatted: String = Timing::formatNanos(nanos)   // "1.23s"
// Output formats: "123ns", "45.67us", "12.34ms", "1.23s"

val millis: Long = 125000L
val formattedMs: String = Timing::formatMillis(millis)  // "2m5s"
// Output formats: "500ms", "1.23s", "2m30s"
```

### Sleep

```onion
Timing::sleep(1000L)        // Sleep for 1000 milliseconds
Timing::sleepNanos(500000L) // Sleep for 500,000 nanoseconds
```

A zero or negative duration returns immediately, so `Timing::sleep(deadline - Timing::millis())` is safe once the deadline has passed.

### Measuring Function Execution

```onion
// Measure and print execution time, return result
val result: Int = Timing::measure { expensiveOperation() }
// Prints: "Elapsed: 123.45ms"
val result2: Int = Timing::measure("task") { expensiveOperation() }
// Prints: "task: 123.45ms"

// Same, but for a function that returns nothing
Timing::measureVoid { expensiveOperation() }
// Prints: "Elapsed: 123.45ms"
Timing::measureVoid("task") { expensiveOperation() }
// Prints: "task: 123.45ms"

// Get execution time in nanoseconds without printing
val timeNanos: Long = Timing::time { expensiveOperation() }
```

## Log Module

Log lines on standard error, each with its time and level (`onion.Log`).

```onion
Log::info("listening", ["port": 8080])
Log::warn("slow answer", ["ms": 1240, "path": path])
Log::error("could not save " + id, e)      // the stack trace follows
Log::debug("cache: " + cache)              // hidden unless asked for
```

```text
2026-12-22T09:25:23.120+09:00 INFO  listening port=8080
```

Every level takes a message, or a message and a `Map` of fields. `warn` and `error` also take
an exception; `error` takes fields and an exception together.

The environment sets what is shown, so the program needs no change:

| Variable | Values | Default |
|---|---|---|
| `ONION_LOG` | `debug`, `info`, `warn`, `error`, `off` | `info` |
| `ONION_LOG_FORMAT` | `text`, `json` (one object per line) | `text` |

- `Log::setLevel("debug")` and `Log::setFormat("json")` do the same from the program, and win.
- `Log::isEnabled("debug")` tells whether a line would be shown. Use it to skip costly work.
- A line break in a message or a field is written `\n`, so text from outside cannot forge a line.
- In JSON the line's own keys are `time`, `level`, `message` and `error`. A field with one of
  those names is written `field.<name>`.

## Strings Module

String utilities (`onion.Strings`, auto-imported):

```onion
Strings::split("a,b,c", ",")          // List[String] ["a","b","c"]
"a, b;c".split(re"[,;]\s*")         // List[String] ["a","b","c"]: the parts between the matches
Strings::splitRegex("a1b2c", "[0-9]") // List[String] ["a","b","c"]
Strings::split("a,b,,", ",")          // ["a","b","",""]: trailing empty fields are kept
Strings::join(parts, "-")             // arrays or Lists
Strings::upper(s)
Strings::lower(s)
Strings::trim(s)
Strings::replace(s, "a", "b")
Strings::replaceRegex(s, "[0-9]+", "#")
Strings::startsWith(s, p)
Strings::endsWith(s, p)
Strings::contains(s, sub)
Strings::padLeft(s, 8, '0')
Strings::padRight(s, 8, ' ')
Strings::repeat(s, 3)
```

Case and inspection helpers:

```onion
Strings::capitalize("hello")             // "Hello"
Strings::decapitalize("Hello")           // "hello"
Strings::capitalizeWords("a b c")        // "A B C"
Strings::equalsIgnoreCase(a, b)
Strings::containsIgnoreCase(s, sub)
Strings::count("banana", "a")            // 3
Strings::count("a1b2", (c) -> c.isDigit()) // 2, also `"a1b2".count { c -> c.isDigit() }`
Strings::filter("a1b2", (c) -> c.isDigit()) // "12"
Strings::all("42", (c) -> c.isDigit())    // true: every character passes; also `any`
Strings::any("a1", (c) -> c.isDigit())    // true
Strings::isEmpty("")  // true
Strings::isBlank("   ")  // true
Strings::reverse("abc")                  // "cba"
Strings::lines("a\nb\r\nc")              // List[String] ["a","b","c"]
```

Characters have their own checks: `c.isDigit()`, `c.isLetter()`, `c.isLetterOrDigit()`,
`c.isWhitespace()`, `c.isUpperCase()`, `c.isLowerCase()`, `c.toUpperCase()`, `c.toLowerCase()`, and
`c.digit()`, the value of `'7'` as an `Int` (-1 when it is no digit).

Shaping and decomposition:

```onion
Strings::removePrefix("unhappy", "un")   // "happy"
Strings::take("2026-12-24", 4)           // "2026", also "2026-12-24".take(4); n is clamped
Strings::drop("2026-12-24", 5)           // "12-24"
Strings::takeLast("2026-12-24", 2)       // "24"
Strings::dropLast("2026-12-24", 3)       // "2026-12"
Strings::takeWhile("12px", (c) -> c.isDigit()) // "12", also "12px".takeWhile { c -> c.isDigit() }
Strings::dropWhile("12px", (c) -> c.isDigit()) // "px"
Strings::toList("abc")                   // ['a', 'b', 'c'], a List[Char]
Strings::removeSuffix("running", "ing")  // "runn"
Strings::truncate("hello world", 8, "...")   // "hello..."
Strings::center("hi", 6, '*')            // "**hi**"
Strings::ifBlank("   ", "default")       // "default"
Strings::words("  a  b  c ")             // List[String] ["a","b","c"]
Strings::chars("abc")                    // List ["a","b","c"]
Strings::substring("hello", 1)  // "ello"
Strings::substring("hello", 1, 3)  // "el"
Strings::slice("hello", 1..3)            // "ell", what "hello"[1..3] calls; throws outside the string
Strings::indexOf("hello", "l")  // 2
Strings::lastIndexOf("hello", "l")  // 3
```

Parsing that throws `NumberFormatException` (`"not an integer: \"abc\""`) on bad input, by the same rules as the null-safe forms below; also callable as `"42".toInt()`:

```onion
Strings::toInt("42")
Strings::toLong("100")
Strings::toDouble("3.14")
```

Null-safe parsing (return `null`/fallback instead of throwing):

```onion
Strings::toIntOrNull("42")               // 42, or null if not an int
Strings::toLongOrNull("100")
Strings::toDoubleOrNull("3.14")
Strings::toIntOr("nope", 0)              // 0
```

`toDoubleOrNull` accepts only a plain decimal or scientific-notation number (`3.14`, `-2.5e10`); Java literal forms such as `1d`, `0x1p3`, `NaN` and `Infinity` give `null`.

Most `Strings` methods (`upper`, `lower`, `capitalize`, `reverse`, ...) also
work as extension-call method chains (`s.upper()`, `s.reverse()`, ...) with
identical behavior to the static form. **`split`, `substring`, `lines`,
`chars` and `repeat` are the exception**: `java.lang.String` already defines
methods with these same names, and an instance method always wins over an
extension method of the same name, so `s.split(",")`, `s.substring(1)`,
`s.lines()`, `s.chars()` and `s.repeat(3)` silently call the *native JDK
method* instead of `onion.Strings`'s. That means `s.split(",")` returns a
`String[]` (not a `List`), `s.substring(10)` throws on an out-of-range start
instead of returning `""`, `s.lines()` / `s.chars()` return a JDK
`Stream`/`IntStream` (not a `List`), and `s.repeat(-1)` throws instead of
returning `""`. Use the `Strings::` static-call form (e.g. `Strings::split(...)`,
`Strings::substring(...)`) for these five methods to get `onion.Strings`'s
List-returning, exception-safe behavior.

**`join` is shadowed too, but by `onion.Colls`, not the JDK**: `String` has
no native `join` instance method, but `onion.Colls` also declares a
`join(List, String)` extension (an alias for `mkString`, see
[Collection methods](#collection-methods) below) with the same erased signature, and `Colls` is
registered ahead of `Strings` in the builtin extension container list, so
`parts.join(sep)` always reaches *`onion.Colls`*'s version --
`onion.Strings`'s `join` is never reachable by extension-call syntax at
all. The two disagree on a `null` element: `xs.join` appends the
literal `"null"`, while `Strings::join` throws `NullPointerException`. Use
the `Strings::join(...)` static-call form to get the throwing behavior (or
just rely on `Colls`'s `xs.join(sep)` / `xs.mkString(sep)`, which never
throws on a `null` element).

**`contains` and `isEmpty` are shadowed too, but only observably for a
platform-typed `null`**: `java.lang.String` already defines `contains`
and `isEmpty` instance methods, so `s.contains(x)` and `s.isEmpty()` also
silently reach the *native JDK method* instead of `onion.Strings`'s, same
as the five methods above. For a non-null `String` the two agree (both
end up running the same JDK logic), so this is invisible in ordinary
code. It becomes observable for a value read back from unparameterized
Java interop -- a platform type carries no compile-time nullability
tracking, so Onion's null-safety checking does not force a null check
before the call -- and that value happens to be `null` at runtime:
`s.isEmpty()` / `s.contains(x)` then throw `NullPointerException` from
the native method, while `onion.Strings`'s versions are null-safe
(`Strings::isEmpty(null) == true`, `Strings::contains(null, x) ==
false`). Use the `Strings::contains(...)` / `Strings::isEmpty(...)`
static-call form when the receiver may be an unchecked platform `null`.

**`trim`, `startsWith`, `endsWith`, `indexOf` and `replace` are shadowed the
same way**: `java.lang.String` already defines `trim()`,
`startsWith(String)`, `endsWith(String)`, `indexOf(String)` and
`replace(CharSequence, CharSequence)` instance methods, so `s.trim()`,
`s.startsWith(x)`, `s.endsWith(x)`, `s.indexOf(x)` and `s.replace(a, b)`
also silently reach the *native JDK method* instead of `onion.Strings`'s.
As with `contains`/`isEmpty` above, this is invisible for a non-null
`String` and only becomes observable for a platform-typed `null` receiver,
where the native methods throw `NullPointerException` while
`onion.Strings`'s versions are null-safe (`Strings::trim(null) == ""`,
`Strings::startsWith(null, x) == false`, `Strings::endsWith(null, x) ==
false`, `Strings::indexOf(null, x) == -1`, `Strings::replace(null, a, b) ==
""`). Use the `Strings::trim(...)` / `Strings::startsWith(...)` /
`Strings::endsWith(...)` / `Strings::indexOf(...)` / `Strings::replace(...)`
static-call form when the receiver may be an unchecked platform `null`.

**`isBlank` is shadowed too, and observably so even on an ordinary non-null
`String`**: `java.lang.String` has defined an `isBlank()` instance method
since Java 11, so `s.isBlank()` also silently reaches the *native JDK
method* instead of `onion.Strings`'s. Unlike `contains`/`isEmpty` above, the
two disagree without needing a platform-typed `null`: `onion.Strings::isBlank`
is implemented as `str.trim().isEmpty()`, and `String::trim` only strips
characters `<= U+0020`, while native `String::isBlank` treats every
character satisfying `Character.isWhitespace` as blank -- including Unicode
space separators like EM SPACE (U+2003) that `trim()` does not strip. So a
string consisting only of an EM SPACE is blank under `s.isBlank()`
(extension-call syntax) but not blank under `Strings::isBlank(s)`
(static-call syntax). Use the `Strings::isBlank(...)` static-call form for
`trim()`-based, ASCII-whitespace semantics.

**`equalsIgnoreCase` and `lastIndexOf` are shadowed the same way as
`trim`/`startsWith`/`endsWith`/`indexOf`/`replace` above**:
`java.lang.String` already defines `equalsIgnoreCase(String)` and
`lastIndexOf(String)` instance methods, so `s.equalsIgnoreCase(x)` and
`s.lastIndexOf(x)` also silently reach the *native JDK method* instead of
`onion.Strings`'s. As above, this is invisible for a non-null `String` and
only becomes observable for a platform-typed `null` receiver, where the
native methods throw `NullPointerException` while `onion.Strings`'s
versions are null-safe (`Strings::equalsIgnoreCase(null, x) == false`,
`Strings::lastIndexOf(null, x) == -1`). Use the
`Strings::equalsIgnoreCase(...)` / `Strings::lastIndexOf(...)` static-call
form when the receiver may be an unchecked platform `null`.

## Files Module

File I/O (`onion.Files`). Text is read and written as UTF-8 on every JDK and platform;
`Files::readText(path, charset)` and `Files::writeText(path, content, charset)` take a
`java.nio.charset.Charset` for another encoding:

```onion
Files::readText("path.txt")            // whole file as String
Files::readLines("path.txt")           // List[String]
Files::eachLine("big.log") { line -> count(line) }   // for a large file: one line in memory at a time
Files::writeText("out.txt", content)
Files::writeLines("out.txt", lines)    // List[String] -> one line per entry
Files::appendText("out.txt", content)  // appends, creating the file if needed
Files::readBytes(path) / Files::writeBytes(path, bytes)
Files::list("dir")                     // List of entry names
Files::listFiles("dir")                // List of java.io.File entries
Files::glob("dir", "*.on")             // glob-matched names
Files::walk("dir")                     // every file under dir, recursively: relative paths, sorted
Files::delete(path) / Files::exists(path)
Files::isFile(path) / Files::isDirectory(path)
Files::mkdirs(path)                    // creates dir + missing parents
Files::withTempDir { dir -> build(dir) } // a temporary directory for the block, deleted afterwards
Files::replaceText(path, text)         // replaces the file in one step: no reader sees half of it
Files::createTempDir("report")         // a new, empty temporary directory; returns its path
Files::deleteDir(path)                 // deletes the directory and everything in it
Files::size(path)                      // Long, size in bytes (0 if missing)
Files::lastModified(path)              // Long, epoch milliseconds for DateTime (0 if missing)
Files::copy(src, dst)                  // replaces dst if it exists
Files::move(src, dst)                  // rename; replaces dst if it exists
Files::copyDir(src, dst)               // recursive directory copy; rejects dst inside/equal to src
```

Path helpers — file names, parents, joining, and extensions:

```onion
Files::getFileName("a/b/c.txt")        // "c.txt"
Files::getParent("a/b/c.txt")          // "a/b"
Files::getAbsolutePath("a/b/c.txt")    // absolute path resolved against the cwd
Files::joinPath("a/b", "c.txt")        // "a/b/c.txt"
Files::ext("report.txt")               // "txt"   (extension, keyword-safe name)
Files::stem("report.txt")              // "report"
Files::withExtension("report.txt", "md")   // "report.md"
```

## Resources Module

The entry points behind Onion's scheme-prefixed string literals (`onion.Resources`), on
the default static import list — so all three factory functions resolve unqualified,
exactly like the literal sugar they back:

```onion
Resources::file(path)                  // same as file"path" / file(path), a FileResource
Resources::http(url)                   // same as http"url" / http(url), an HttpResource
Resources::re(pattern)                 // same as re"pattern" / re(pattern), a compiled Pattern
```

`file"x"` desugars to the unqualified call `file("x")`; a dynamic path uses the function
form directly (`file(pathVariable)`) — the literal and the function are exactly
equivalent. Same for `http"…"` / `http(url)` and `re"…"` / `re(pattern)`.

## FileResource

The object behind the `file"…"` literal (dynamic form: `file(path)`), returned by
`onion.Resources::file`. It bundles a path with the read/write operations for that one
file, so the parse step is chosen by which getter you call:

```onion
val f = file"data.csv"
f.path()                               // the underlying path string, "data.csv"
f.exists()                             // Boolean

f.text()                               // whole file as String (UTF-8)
f.lines()                              // List[String]
f.eachLine { line -> println(line) }   // each line, without loading the whole file
f.json()                               // parsed JSON value (see Json::parse)
f.csv()                                // List of List of String (see Csv::parse)
f.xml()                                // Xml::parseBytes of the file
f.toml()                               // Toml::parse of the text
f.yaml()                               // Yaml::parse of the text
f.csvRows()                            // List of Map, header -> value (see Csv::parseWithHeader)

f.write("new content")                 // replaces the file's contents
f.append("more\n")                     // appends, creating the file if needed
```

The fixed getters above close the set of things a file can be read as. `read(shape)`
opens it — the parse step comes from the `Shape[T]` you pass, and a read failure carries
this file's path into the resulting `Defect` (so it says *which file*):

```onion
val o: Outcome[Config] = file"app.json".read(shape)     // Outcome[T], not an exception
```

`readLossless(shape)` is the lossless counterpart — the read half of a config lens,
pairing with `Lossless::edit`/`render` to rewrite one value in place while preserving
comments, spacing and key order:

```onion
val lossless: Outcome[Lossless[Config]] = file"app.conf".readLossless(shape)
```

`eachLine(shape)` reads one value per line, keeping both the lines that parsed and the
`Defect`s for the ones that didn't — each positioned on its own line of the file:

```onion
val results: List[Outcome[Row]] = file"data.log".eachLine(shape)
```

## Json Module

JSON parsing and serialization (`onion.Json`). The intermediate representation is
plain Java `Map`/`List`/scalars (`String`/`Long`/`Double`/`Boolean`/`null`):

```onion
val obj = Json::parse("{\"name\": \"kota\"}")
Json::getString(obj, "name")           // a String?: null if absent; also getInt/getDouble/getBoolean
Json::stringify(obj)
Json::stringifyPretty(obj)

// Building a value to stringify
val m = Json::object()                 // empty Map
m.put("x", 1)
Json::stringify(m)                     // {"x":1}
val a = Json::array()                  // empty List, for JSON array values

// A non-finite Double/Float (NaN, +/-Infinity) stringifies as the JSON literal `null` --
// JSON has no token for one, and Json::parse can never produce one either
Json::stringify(0.0d / 0.0d)           // "null"

// A record serializes as a JSON object of its components, in declaration order,
// recursing into nested records/Lists/Maps the same way a Map's values already do.
record Point(x: Int, y: Int)
Json::stringify(new Point(1, 2))       // {"x":1,"y":2}

// A Set or a Java array is a JSON array too, in iteration order
Json::stringify(args.toList)           // ["a","b"]; Json::stringify(args) gives the same

// Navigable wrapper: index with [] and convert with as-methods
val v = Json::value(jsonText)
v["users"][0]["name"].asString()
```

The plain `getString`/`getInt`/`getLong`/`getDouble`/`getFloat`/`getBoolean`/`getShort`/`getByte`
return a boxed value that is `null` when the key is missing or has the wrong type — assigning
that straight into a non-null primitive throws `NullPointerException`. `getStringOr`/`getIntOr`/
`getLongOr`/`getDoubleOr`/`getFloatOr`/`getBooleanOr(obj, key, default)` return a primitive with
an explicit fallback instead:

```onion
val obj = Json::parse("{}")
Json::getIntOr(obj, "missing", 42)     // 42, no NPE
Json::getStringOr(obj, "name", "anon") // "anon"
```

A missing key or out-of-range index on the `Json::value` wrapper yields a null-holding
`Value` instead of throwing, so a chain like `v["users"][99]["name"]` stays safe until you
convert it — `asString()`/`asInt()`/etc. return `null`/`0`/`false` at the end of the chain.
`asInt()`/`asLong()` also give `0` for a fraction (`3.7`) or a number outside the type's range, never a truncated or wrapped one.
`Value` also has `isNull()` (was the underlying value `null`?), `size()` (element count for
an array/object Value, `0` otherwise), and `raw()` (the underlying `Map`/`List`/scalar/`null`).

`Json::parseOrNull(json)` behaves like `Json::parse(json)` but returns `null` on malformed
input instead of throwing `Json.JsonParseException` — useful when a parse failure is just
another "absent" case rather than an error to handle separately:

```onion
val obj = Json::parseOrNull("not json")   // null, no exception
```

Nesting is limited to 512 levels. Deeper input is a `Json.JsonParseException`
("Nesting too deep"), so `parseOrNull` returns `null` for it.

When you do want to handle a malformed-input failure, `Json.JsonParseException` carries
`getPosition()` — the character offset into the input where parsing gave up — in addition
to the usual `message()`:

```onion
try {
  Json::parse("{bad json")
} catch e: Json.JsonParseException {
  IO::println(e.message() + " at offset " + e.getPosition())
}
```

`Json::asObject(obj)` and `Json::asArray(obj)` are type-safe casts on the plain
`Map`/`List` representation: each returns its argument cast to `Map`/`List` when the
runtime type matches, or `null` otherwise. They're handy after `Json::get`, `Json::parse`,
or `Json::parseOrNull` return `Object` and you need the Map/List view back to iterate:

```onion
val obj = Json::parse("{\"tags\": [\"a\", \"b\"]}")
val tags = Json::asArray(Json::get(obj, "tags"))   // List, or null if "tags" wasn't an array
```

## Yaml Module

Reads and writes YAML 1.2 as configuration files use it (`onion.Yaml`). The values are those of
`Json`: a mapping is a `LinkedHashMap`, a sequence an `ArrayList`, and scalars map to the same Java
types.

| It reads | Example |
|---|---|
| Nested mappings and sequences | `services:` with `web:` below it, `- name: a` |
| Collections in brackets, over several lines too | `[a, b]`, `{x: 1}`, and so JSON |
| Block texts | `run: \|` keeps line breaks, `>` joins lines; `-` and `+` after them work |
| Anchors, aliases and merges | `&base`, `*base`, `<<: *base` |
| Several documents in one stream | `Yaml::parseAll` |

What it does not read is an error with its line, never lost data: a tag (`!!str 5`, `!Ref x`), an
anchor on a key, a mapping or a sequence as a key, a key written twice, and a document that is one scalar.

### Yaml::parse

```onion
val data = Yaml::parse("name: Alice\nage: 30\ntags: [admin, dev]\n") as Map[String, Object]
println(data["age"])                     // 30, a Long
println(data["tags"])                    // [admin, dev], an ArrayList
val text = Yaml::parse(Files::readText("compose.yaml"))
val same = file"compose.yaml".yaml()     // the same, shorter
```

`Yaml::parse` reads one document; a second one is an error. An empty text gives an empty map.
`Yaml::parseAll(text)` reads them all into a `List`, and leaves out a document with nothing in it:

```onion
val manifests = Yaml::parseAll("kind: Service\n---\nkind: Deployment\n")   // two maps
```

Scalar type inference rules (identical to `Json`, plus two YAML-only cases):
- `""`, `null`, or `~` → `null`
- `true` / `false` → `Boolean`
- Bare integer (matches `-?\d+`) → `Long`
- Floating-point pattern or number containing `.`/`e`/`E` → `Double`
- Double-quoted `"..."` → `String` (YAML 1.2 escapes such as `\n`, `\xe9` and `\u00e9` are read, no further coercion)
- Single-quoted `'...'` → `String` (`''` is a literal `'`, no backslash escapes, no further coercion)
- Anything else → `String`

A trailing ` #...` comment (a `#` at the start of the value, or preceded by whitespace) is
stripped before this inference runs, unless it is inside a `"..."` or `'...'` quoted value:
`a: 1 # note` parses `a` as the `Long` `1`, and `b: 'q # no'` keeps the `#` as part of the
string `q # no`.

A key may be quoted the same two ways, and is unquoted by the same rules: `'k': 1` and
`"k": 1` both give the key `k`, and `'a: b': 1` gives the key `a: b`.

Throws `Yaml.YamlParseException` on malformed input; `derive!(Yaml)`'s
`fromYaml` catches this and returns `null` instead.

`Yaml::parseOrNull(text)` behaves like `Yaml::parse(text)` but returns `null` on
malformed input instead of throwing `Yaml.YamlParseException` — the same
"absent" convenience `Json::parseOrNull` gives JSON, and what `fromYamlList`
(below) uses internally.

When you do want to handle a malformed-input failure, `Yaml.YamlParseException` carries
`getLine()` — the 1-based line number where parsing gave up — in addition to the usual
`message()`:

```onion
try {
  Yaml::parse("no colon here")
} catch e: Yaml.YamlParseException {
  IO::println(e.message() + " at line " + e.getLine())
}
```

### Yaml::stringify

Write a `Map` or a `List`. A nested one goes two columns deeper, and an empty one is `{}` or `[]`:

```onion
val service: Map[String, Object] = ["image": "nginx", "ports": ["80:80"], "env": ["DEBUG": true]]
println(Yaml::stringify(service))
// image: nginx
// ports:
//   - "80:80"
// env:
//   DEBUG: true
```

A key or a text that would read back as something else is quoted: one with a `:` or a `#`, one that
looks like a number or a boolean, one that starts with an indicator such as `[` or `*`. A top-level
scalar, `null`, a NaN or an infinity throws `IllegalArgumentException`.

### Round-trip guarantee

For any `Map` or `List` produced by `Yaml::parse`, `Yaml::parse(Yaml::stringify(m))` returns an equal value.
Equivalently, for any record annotated with `derive!(Yaml)`,
`fromYaml(toYaml(v)) == v` holds for all scalar-component values.

### Usage with `derive!(Yaml)`

`derive!(Yaml)` synthesizes `fromYaml` and `toYaml` on any scalar-component
record, plus `fromYamlList(s: String): List[R]` reading a top-level YAML
sequence the same way `derive!(Json)`'s `fromJsonList` reads a JSON array —
skipping (not failing on) any element that isn't a mapping or doesn't convert,
with malformed input or a non-sequence top level yielding an empty list; see
[Records — derive!](specification.md#derive-record-serde-derivation) for the
full contract.

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

val cfg = new ServerConfig("localhost", 8080, false)
val yaml = cfg.toYaml()
// "host: localhost\nport: 8080\ndebug: false\n"

val cfg2 = ServerConfig::fromYaml(yaml)   // ServerConfig? — null on parse/convert failure
```

`derive!(Json, Yaml)` is also valid; both formats share the internal
`toMap` / `fromMap` core, so there is no duplication:

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

val u = new User("ko", 3)
val viaJson = User::fromJson(u.toJson())   // == u
val viaYaml = User::fromYaml(u.toYaml())  // == u
```

## Toml Module

Reads and writes TOML 1.0, the format of `onion.toml`, `Cargo.toml` and `pyproject.toml` (`onion.Toml`).
What TOML 1.1 adds is read too, such as an inline table over several lines.

| TOML | Onion |
|---|---|
| table, inline table | `LinkedHashMap[String, Object]` |
| list, `[[tables]]` | `ArrayList[Object]` |
| text, integer, float, boolean | `String`, `Long`, `Double`, `Boolean` |
| date, time, both, both with an offset | `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime` |

```onion
val data = Toml::parse("title = \"x\"\n[server]\nport = 8080\n")
val server = data["server"] as Map[String, Object]
println(server["port"])                     // 8080, a Long
val project = file"onion.toml".toml()       // reads a file
```

- A text that is not TOML throws `Toml.TomlParseException`; `getLine()` is the line. `Toml::parseOrNull(text)` gives `null` instead.
- To read a file into records, with every mistake reported, use [`shape doc = toml`](../guide/shapes.md).

`Toml::stringify(table)` writes a `Map`. Nested maps become `[tables]`, and lists of maps `[[tables]]`:

```onion
val table: Map[String, Object] = ["name": "x", "server": ["port": 8080], "jobs": [["id": 1], ["id": 2]]]
println(Toml::stringify(table))
// name = "x"
//
// [server]
// port = 8080
//
// [[jobs]]
// id = 1
//
// [[jobs]]
// id = 2
```

TOML has no null. An entry whose value is `null` is left out, and a `null` in a list throws `IllegalArgumentException`.

## Xml Module

Reads and writes XML (`onion.Xml`), such as a feed, an invoice or a `pom.xml`.

```onion
val feed = Xml::parse("<feed><item id=\"1\"><title>First</title></item></feed>")
foreach item in feed.all("item") {
  println("" + item.attribute("id") + ": " + item.textOf("title"))     // 1: First
}
val pom = file"pom.xml".xml()                   // reads a file, in the encoding it names
```

`Xml::parse` gives the root, an `Xml.Element`:

| Method | What it gives |
|---|---|
| `e.name()` | The name, with its prefix, as in `svg:rect` |
| `e.attribute(name)`, `e.attributes()` | One attribute (or `null`), or a `Map` of all |
| `e.child(name)` | The first element directly inside with this name, or `null` |
| `e.children()`, `e.children(name)` | The elements directly inside, all or with this name |
| `e.all(name)` | Every element with this name inside, however deep |
| `e.text()` | All the text inside |
| `e.textOf(name)` | The text of `child(name)`, or `null` |
| `e.nodes()` | Elements and texts directly inside, in order |

To write XML, build elements. An attribute or a node may be any value; `&` and `<` are escaped:

```onion
val order = new Xml.Element("order", ["id": 7], [new Xml.Element("note", ["fast & safe"])])
println(Xml::stringify(order))      // <order id="7"><note>fast &amp; safe</note></order>
println(Xml::pretty(order))         // the same over several lines
```

- XML from a stranger is safe to read. `Xml::parse` never opens a file or an address that the text names, and refuses entities that the text defines.
- A text that is not XML throws `Xml.XmlParseException`; `getLine()` is the line. `Xml::parseOrNull(text)` gives `null` instead.
- `Xml::parseBytes(bytes)` reads bytes in the encoding that the document names, such as Shift_JIS.
- `Xml::escape(text)` escapes a text for XML that a program puts together itself.
- Comments and processing instructions are left out.

## Config Module

Configuration loading and dot-notation access over parsed JSON (`onion.Config`). Builds on
`Json::parse`, so the same object/array/scalar shape applies; nothing here is YAML- or
`.env`-aware — it's JSON plus dotted-path lookups and environment-variable overrides.

```onion
val config = Config::loadJson("config.json")          // reads + parses a JSON file
val config2 = Config::parseJson("{\"port\": 8080}")   // parses a JSON string directly

Config::get(config, "database.host")                   // raw value, or null if not found
Config::getString(config, "database.host", "localhost")
Config::getInt(config, "database.port", 5432)         // the default if the number is a fraction or out of Int range
Config::getLong(config, "database.maxConnections", 10L)
Config::getDouble(config, "database.timeout", 30.0)
Config::getBoolean(config, "database.ssl", false)
```

Paths are dot-separated and walk both objects and arrays — a numeric segment indexes into
an array:

```onion
val config = Config::parseJson("{\"users\": [{\"name\": \"Alice\"}, {\"name\": \"Bob\"}]}")
Config::getString(config, "users.0.name", "unknown")   // "Alice"
```

The config can be any `Map` and `List`, not only parsed JSON. A map built with
a map literal or a Java `HashMap` works the same way.

A missing key, an out-of-range array index, or a value that can't convert to the requested
type all fall back to the supplied default instead of throwing; the numeric getters accept
the stored value as either a JSON number or a numeric string. `hasPath` checks presence
without needing a default:

```onion
Config::hasPath(config, "database.host")   // true / false
```

Environment variables round out configuration — `getEnv` reads one directly, and
`getWithEnvOverride` reads a config path but lets an environment variable take precedence
when set, which is useful for overriding a checked-in config value at deploy time:

```onion
Config::getEnv("PORT", "3000")
Config::getWithEnvOverride(config, "database.host", "DB_HOST", "localhost")
```

`Config::env` reads several variables into a record, by its JSON shape:

```onion
record Settings(databaseUrl: String, workers: Int = 4) { shape doc = json }

val settings = Config::env(Settings::doc())   // DATABASE_URL and WORKERS
```

- The record's fields are scalars. Only a `T?` or one with a default may be left out, and an empty variable counts as not set.
- An `IllegalStateException` names every variable that is missing or does not fit.
- `Config::env(shape, variables)` reads a map instead, for a test.

## Csv Module

Self-contained RFC 4180 CSV parsing and serialization (`onion.Csv`,
auto-imported) — quoted fields, embedded commas/newlines, and doubled quotes
are handled. An unterminated quoted field throws `IllegalArgumentException`
naming the line where the quote was opened, rather than swallowing the rest of the input.

```onion
val rows = Csv::parse(text)                  // List of List of String
val recs = Csv::parseWithHeader(text)        // List of Map (header -> value)
                                             // a repeated header keeps its last column;
                                             // a different value in an earlier one throws

Csv::column(rows, 0)                          // one positional column
Csv::columnByName(recs, "age")                // one header-named column

val out  = Csv::stringify(rows)               // rows -> CSV text
val out2 = Csv::stringifyWithHeader(recs)     // records -> CSV (inverse of parseWithHeader)
```

## Hash Module

Cryptographic and checksum digests (`onion.Hash`). Each hashes a string's UTF-8
bytes and returns a lowercase hex digest.

```onion
Hash::sha256("password")   // 64-char hex
Hash::sha512(text)         // 128-char hex
Hash::md5(text) / Hash::sha1(text)   // checksums / interop (not collision-safe)
```

To hash bytes as they are, such as a file's, use the `...Bytes` variants. Their digest
matches `sha256sum`, even for a file that is not UTF-8 text:

```onion
Hash::sha256Bytes(Files::readBytes("photo.jpg"))   // 64-char hex
Hash::md5Bytes(bytes) / Hash::sha1Bytes(bytes) / Hash::sha512Bytes(bytes)
```

For a password, use these two instead. They are slow on purpose, and salt each password:

```onion
val stored = Hash::password("open sesame")       // the text to keep
Hash::checkPassword("open sesame", stored)       // true; false when stored is null
```

To sign a message with a shared key, as webhooks do, use `Hash::hmacSha256(key, text)`. Compare
signatures with `Hash::same`, which takes the same time wherever two texts differ:

```onion
def isFromPartner(body: String, signature: String, key: String): Boolean =
  Hash::same(Hash::hmacSha256(key, body), signature)
```

`Hash::hmacSha256Bytes(key, bytes)` signs raw bytes with a raw key.

Each digest is also a builtin extension method on `String`, so it can be written as a
method chain instead of a static call:

```onion
"password".sha256()        // same as Hash::sha256("password")
"x".base64Encode().sha256().substring(0, 8)   // chains with Codec below
```

Every parameter is `String`, not `String?`: a value from a nullable boundary (a `Map`
lookup, an `Option`) needs `Hash::md5(maybe ?: "")` before hashing, even though the
underlying Java code already treats `null` as `""` internally — Onion has no mechanism
yet for a Java-declared parameter that is null-safe while every other one stays non-null
by default (tracked in [#2180](https://github.com/onion-lang/onion/issues/2180) and
[#2213](https://github.com/onion-lang/onion/issues/2213)).

## Codec Module

Text encoding and decoding (`onion.Codec`): Base64, hex, and URL/percent form.

```onion
val enc = Codec::base64Encode("Hello")    // "SGVsbG8="
Codec::base64Decode(enc)                  // "Hello"
Codec::hexEncode("Hi")
Codec::hexDecode("4869")
Codec::urlEncode("a b&c")
Codec::urlDecode(s)
Codec::base64UrlEncode("a?b>")            // "YT9iPg", as in a JWT; Codec::base64UrlDecode reads it
```

For bytes, such as a picture's, each form has a pair that ends in `Bytes`:

| Bytes to text | Text to bytes |
|---|---|
| `Codec::base64EncodeBytes(bytes)` | `Codec::base64DecodeBytes(text)` |
| `Codec::base64UrlEncodeBytes(bytes)` | `Codec::base64UrlDecodeBytes(text)` |
| `Codec::hexEncodeBytes(bytes)` | `Codec::hexDecodeBytes(text)` |

- `base64Decode` skips whitespace, so a file's trailing newline or `base64`'s 76-column lines decode as is.
  A byte order mark at the start (a file saved as "UTF-8 with BOM") is skipped too.
- Bad input to a decoder throws `IllegalArgumentException` naming the problem, for example `invalid Base64 character '!' at index 10` (an invisible or non-ASCII character shows as `U+00A0`) or `invalid % escape at index 3 in "100%zz"`.

These are also builtin extension methods on `String`:

```onion
"Hello".base64Encode().base64Decode()   // "Hello"
"Hi".hexEncode()
"4869".hexDecode()
"a b&c".urlEncode()
s.urlDecode()
```

## Url Module

A web address taken apart, and put together without gluing texts (`onion.Url`).

```onion
val api = Url::of("https://api.example.com/v1")
val page = api.child("users").child("Ann Lee").withQuery("page", 2)
println(page)                    // https://api.example.com/v1/users/Ann%20Lee?page=2

page.host()                      // "api.example.com"
page.port()                      // 443, the scheme's own when none is written
page.segments()                  // ["v1", "users", "Ann Lee"]
page.query("page")               // "2", or null when it is absent
page.resolve("../groups")        // https://api.example.com/v1/groups
```

| Call | Result |
|---|---|
| `Url::parse(text)` | The address, or `null` when the text is not one with a scheme and a host |
| `Url::of(text)` | The same, but throws `IllegalArgumentException` |
| `u.scheme()`, `u.path()`, `u.fragment()` | The other parts. `path` stays escaped |
| `u.query()`, `u.queryAll(name)` | The query as a `Map`; every value of a repeated name |
| `u.child(name)` | One step below, without the query. `/` in the name is escaped; `..` is refused |
| `u.withPath(path)`, `u.withFragment(text)` | Another path or fragment |
| `u.withQuery(name, value)`, `u.addQuery(name, value)`, `u.withoutQuery(name)` | Replaces, adds or removes a query value |
| `u.resolve(link)` | Where a link on that page leads |

A `Url` never changes: each of these gives another one. Pass it to `Http` as a text: `Http::get(u.toString())`.

## Crypt Module

Encrypts a text or bytes with a key both sides hold (`onion.Crypt`, AES-256-GCM).

```onion
val key = Crypt::newKey()                       // make it once, keep it in the environment
val hidden = Crypt::encrypt(key, "4111-1111")   // "v1.l40MPCTK..."
Crypt::decrypt(key, hidden)                     // "4111-1111"
```

- `Crypt::decrypt` gives `null` when the key is another one, or when one character of the text was changed.
- Each call of `Crypt::encrypt` gives another text, so two equal secrets do not look equal.
- The result has only letters, digits, `.`, `-` and `_`. It fits a cookie, a URL or a column.
- For bytes, use `Crypt::encryptBytes(key, bytes)` and `Crypt::decryptBytes(key, hidden)`.
- A text that is not a key throws `IllegalArgumentException`.
- For the password a person signs in with, use `Hash::password`. It cannot be turned back.

## Stats Module

Numeric aggregation over a list of numbers (`onion.Stats`). `sum` is exact for the
element type; the other aggregates accept `List[Int]`, `List[Long]` or `List[Double]` and
work in double precision.

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.sum()             // 100   (an Int; Stats::sum(xs) is the same call)
Stats::average(xs)   // 25.0       Stats::median(xs)   // 25.0
Stats::min(xs) / Stats::max(xs)    // 10.0 / 40.0
Stats::variance(xs) / Stats::stddev(xs)
```

`sum` works on lists of `Int`, `Long`, `Double`, `Float`, `BigInteger` and `BigDecimal`
(through `onion.typeclass.Numeric`). `Int` and `Long` throw `ArithmeticException` on
overflow, `BigDecimal` is exact, and a `null` element is skipped. A list of any other
element type (`Short`, `Number`) is E0119; write `xs.sumBy { x -> x.doubleValue() }`.
For a `Double` total of an `Int` list, write `(xs.sum() as Double)`.

**`min`/`max` are the exception**: `onion.Colls` also declares a
`min(List)`/`max(List)` extension with the same erased signature, and it is
registered ahead of `onion.Stats`, so `xs.min()` and `xs.max()` always reach
*`onion.Colls`'s* versions, never `onion.Stats`'s. That means `xs.min()`
returns the list's exact element type (an `Int` for `List[Int]`, not a lossy
`Double`) and **throws `NoSuchElementException` on an empty list** instead of
returning `0.0`. Use the `Stats::min`/`Stats::max` static-call form when you
need the `Double` result and the empty-list-safe `0.0` fallback:

```onion
val xs: List[Int] = [10, 20, 30, 40]
xs.min()             // 10   (Int — the list's own min, not onion.Stats::min)
Stats::min(xs)       // 10.0 (Double, and 0.0 rather than a throw for [])
```

## Format Module

Locale-independent human-readable formatting (`onion.Format`) — commas, decimals,
sizes and durations. For a thousands separator (digit grouping) on a whole number, use
`Format::integer`; `Format::number` groups a `Double` and rounds it to fixed decimals.

```onion
Format::integer(1234567)          // "1,234,567"  (thousands separator / digit grouping)
Format::number(1234.5678, 2)      // "1,234.57"
Format::fixed(3.14159, 2)         // "3.14"
Format::percent(0.756, 1)         // "75.6%"
Format::bytes(1536)               // "1.5 KB"  (1024-based)
Format::duration(3661)            // "1h 1m 1s"
Format::duration(java.time.Duration::ofMillis(2500))   // "2s 500ms"
Format::parseDuration("1h30m")    // a java.time.Duration; also "2d 4h", "1.5s", "250ms", "PT1H30M"; null for "90"
Format::ordinal(21)               // "21st"
Format::format(java.time.LocalDate::of(2026, 12, 24), "d MMM yyyy")   // "24 Dec 2026"; any java.time value; also date.format("...")
```

Each is also a builtin extension method on its numeric receiver (`Long` for
`integer`/`bytes`/`duration`/`ordinal`, `Double` for `number`/`fixed`/`percent`):

```onion
(1536L).bytes()                   // "1.5 KB"
(3661L).duration()                // "1h 1m 1s"
(21L).ordinal()                   // "21st"
(0.756).percent(1)                // "75.6%"
(3.14159).fixed(2)                // "3.14"
```

## Text Module

Console text layout (`onion.Text`): word wrapping, indenting, and aligned tables.

```onion
Text::wrap("a long sentence ...", 40)   // List of wrapped lines
Text::indent("a\nb", "> ")              // "> a\n> b"
Text::dedent("    a\n    b")            // "a\nb"

Text::table([["Name", "Dept"], ["Alice", "Eng"], ["Bob", "Sales"]])
// Name   Dept
// Alice  Eng
// Bob    Sales

// With a header, cells may be of any type, and numbers line up on the right.
Text::table(["Item", "Qty"], [["Apple", 5], ["Melon", 12]])
// Item   Qty
// -----  ---
// Apple    5
// Melon   12
```

`wrap` and `table` measure width in terminal columns: a full-width (Japanese,
Chinese, Korean) character counts as two. `wrap` breaks at spaces, and also between
full-width characters, so text with no spaces wraps too:

```onion
Text::wrap("吾輩は猫である。名前はまだ無い。", 10)
// ["吾輩は猫で", "ある。名前", "はまだ無", "い。"]
```

Closing punctuation (`。`, `」`) never starts a line, and an opening bracket (`「`)
never ends one. Korean separates words with spaces, so a Korean word is never split:
`Text::wrap("나는 학교에 갑니다", 10)` is `["나는", "학교에", "갑니다"]`.

Each is also a builtin extension method on its receiver (`String` for
`wrap`/`indent`/`dedent`, `List` for `table`):

```onion
"a long sentence ...".wrap(40)    // List of wrapped lines
"a\nb".indent("> ")                // "> a\n> b"
[["Name", "Dept"], ["Alice", "Eng"]].table()
```

## Proc Module

Process execution for scripting (`onion.Proc`):

```onion
val r = Proc::capture("git", "status")  // r.status() / r.stdout() / r.stderr() / r.succeeded() / r.failed()
Proc::run("ls", "-la")                  // stdout as String (throws on failure)
Proc::exec("make", "build")             // exit code, output passes through
Proc::run(["git", "log"] + options)     // each of them also takes the command as a List
Proc::captureIn("/tmp", "ls")           // ...In variants set the working directory
Proc::runIn("/tmp", "ls")               // like run, but in the given working directory
Proc::execIn("/tmp", "make", "build")   // like exec, but in the given working directory
```

Each command runs directly, with no shell: a single string containing pipes, redirection
or `&&` is passed to the OS literally, not interpreted. For shell syntax, run a shell
explicitly: `Proc::capture("sh", "-c", "ls | wc -l")`.

`Proc::command` builds a command that needs more than its arguments:

```onion
val sorted = Proc::command("sort", "-r")
  .input("b\na\n")              // its standard input; without it, the input is empty
  .env("LC_ALL", "C")           // on top of the inherited variables; null removes one
  .dir("/tmp")                  // working directory
  .timeoutSeconds(5)            // or timeoutMillis(n)
  .run()                        // or capture() or exec(), as above
```

- Each step returns a new command, so one can be kept and run again.
- A command that passes its time limit is stopped, together with the processes it started.
  `run()` and `exec()` then throw. `capture()` returns a result whose `timedOut()` is true.

## Args Module

Command-line argument parsing (`onion.Args`):

```onion
val parsed = Args::parse(args)
parsed.flag("verbose")                  // --verbose
parsed.option("out", "a.out")           // --out path (with default)
parsed.option("out")                    // --out path, or null if absent
parsed.intOption("level", 3)              // default only when absent; "--level x" throws
parsed.positional()                     // List of non-option arguments
```

Call `flag`/`option` before `positional()`: `--name value` is an option or a flag plus a
positional, and it is decided when asked. A `positional()` read earlier lacks that value.

## Cli Module

`onion.Cli` is the lower-level runtime that the compiler's **auto-CLI**
feature (a top-level `def main(...)` or a `tool` declaration — see
[Tools, capabilities and effects](../guide/tools.md)) generates calls to: it
turns a comma-separated spec string into parsed values, converts each flag to
its declared scalar type, and prints a usage line derived from the spec. You
normally never call it yourself — `Args` (above) is the module meant for
hand-written argument parsing — but it is public and importable when a script
wants the exact same spec-string parsing the generated code uses:

```onion
import { onion.Cli; }

// spec entries: "name" (positional), "name=" (--name VALUE), "name?" (--name switch)
val args: String[] = Cli::parse(rawArgs, "path,top=,verbose?")

Cli::parseInt("count", "5")             // typed conversion; exits with a usage
Cli::parseLong("size", "100")           // message (not an exception) on a bad value
Cli::parseDouble("ratio", "3.14")
Cli::parseBoolean("loud", "true")       // accepts true/false only, unlike Boolean::parseBoolean

Cli::rest(rawArgs, 2)                   // trailing positionals from index 2 on, for a String[] rest param
Cli::requireArgs(rawArgs, 1, "<name> [more...]")  // usage-and-exit if fewer than 1 argument given

Cli::kebab("makeSample")                // "make-sample": the flag spelling usage shows
```

A flag entry matches both its own name and its kebab-case spelling, so
`"makeSample?"` accepts `--make-sample` and `--makeSample`.

`Cli::tryParse(args, specString)` is the non-exiting counterpart to `parse`:
it returns an `Outcome[String[]]` instead of printing to stderr and calling
`System::exit`, for callers that want to handle a parse failure themselves.

## Collection methods

A list, a set, a map and an array have these methods without an import:

```onion
xs.map { x -> x * 2 }.filter { x -> x > 0 }
people.sortedBy { p -> p.age() }        // a new List, youngest first
```

### Making a collection

| To make | Write |
|---|---|
| a list | `[1, 2, 3]`, or `[]` with a declared type |
| a map | `["a": 1]`, or `[:]` with a declared type |
| a set | `[1, 2].toSet`, or `new HashSet[Int]()` |
| consecutive integers | `0..<5` (`(0..<5).toList` for a list) |
| integers with a step | `(0..<10).step(2)`, which is `[0, 2, 4, 6, 8]` |
| a map entry | `new AbstractMap.SimpleEntry[String, String]("name", "Alice")` |
| a list from an array | `args.toList` |
| a list that cannot change | `Collections::unmodifiableList(xs)` |

There is no `Colls::` class to call. `Colls::map(xs, f)` is E0003: write `xs.map(f)`.

### List, set, and map utilities

Each one chains into a pipeline:

```onion
xs.concat(ys)                     // elements of xs followed by elements of ys
xs + ys                           // same as concat (also xs.plus(ys), xs += ys); a new List
xs.associateBy { x -> key(x) }    // Map key -> element; a later element wins a shared key
xs.associateWith { x -> f(x) }    // Map element -> f(element), in order
xs.indexOfFirst { x -> x > 6 }    // index of the first match, or -1
xs.maxOrNull()  // like max()/min(), but null for an empty list
xs.minOrNull()
foreach (i, x) in xs.withIndex() { ... }   // withIndex(): ordered Map index -> element
xs.mapNotNull { x -> f(x) }       // map, without the nulls f gives
xs.filterIsInstance(Circle::class) // the elements that are a Circle, as a List[Circle]
xs.reversed()                     // from the last to the first; also (1..3).reversed()
xs.mapIndexed { i, x -> x + i }   // map with each element's index
xs.forEachIndexed { i, x -> ... } // forEach with each element's index
[[1, 2], [3, 4]].flatten()        // [1, 2, 3, 4] - one level of nesting removed
xs.flatMap { x -> [x, x] }        // maps each element to a list, then flattens one level
                                   // (bind is an alias, used by do[List] { x <- xs; ... })
xs.partition { x -> x > 1 }       // [matching, nonMatching] - two Lists
xs.zip(ys)                        // a List[Pair[A, B]]: `foreach (x, y) in xs.zip(ys)`
xs.zip(ys) { x, y -> x * y }      // the function of each pair
xs.toSet()                        // Set built from xs's elements
xs.distinct()                     // duplicates removed, first-seen order preserved
xs.slice(0, 2)                    // sublist [0, 2), clamped into range
xs.sorted()                       // new List, ascending (elements must be Comparable)
xs.sortedDescending()             // new List, descending
xs.sortedByDescending { x -> x }  // like sortedBy, but descending
xs.head()                         // first element, or null if empty (alias for first)
xs.first()                        // first element, or null if empty
xs.last()                         // last element, or null if empty
xs.tail()                         // all but the first element (throws on an empty list)
xs.take(2) / xs.drop(1)           // first n elements / all but the first n; n is clamped
xs.takeLast(2) / xs.dropLast(1)   // last n elements / all but the last n; n is clamped
xs.takeWhile { x -> x < 3 }       // longest leading run matching the predicate
xs.dropWhile { x -> x < 3 }       // xs with that leading run removed
xs.zip(ys)                        // Pair(x0, y0), Pair(x1, y1), ... - as many as the shorter list has
xs.zip(ys).toMap()                // Map x0 -> y0, ...: from a list of Pair or of Map.Entry; the later one wins
xs.groupBy { x -> x % 2 }         // Map from key to the List of elements with that key
xs.join(", ", "[", "]")           // "[1, 2, 3]" - with a prefix and a suffix
xs.mkString(", ")                 // "1, 2, 3" - joins elements into a String (join is an alias)
xs.isNotEmpty()                   // true - the negation of isEmpty
m.filterMap { k, v -> k == "name" }   // Map with only the matching entries
xs.any { x -> x > 1 }             // true if some element matches
xs.all { x -> x > 0 }             // true if every element matches
xs.none { x -> x > 5 }            // true if no element matches
xs.find { x -> x > 1 }            // first matching element, or null
xs.forEach { x -> println(x) }    // runs an action per element, returns nothing
xs.count { x -> x > 1 }           // how many elements match
xs.scan(0) { acc, x -> acc + x }  // [0, x0, x0 + x1, ...] - fold that keeps every step
xs.reverse()                      // new List, elements in reverse order
xs.contains(2)                    // true if some element equals 2
xs.isEmpty()                      // true if xs has no elements
xs.size()                         // element count
m.get("key")                      // value for "key", or null if absent
m.containsKey("key")              // true if the map has a "key" entry
args.toList                       // a Java array (e.g. main's String[]) as a List
```

`contains`, `isEmpty`, `size`, `get` and `containsKey` are also plain instance methods on
`List`/`Set`/`Map`, which always win over an extension method of the same name --
so these five calls reach the native methods.

`forEach` shadows the same way: `List` (via `Iterable`)
already declares a matching one-arg instance `forEach(Consumer)` (a default
method since Java 8), so `xs.forEach(action)` reaches the *native* method,
never an extension. On a null platform `List` it throws `NullPointerException`;
write `xs?.forEach(action)` when `xs` may be null.

### Batching, windowing, and selector aggregation

These chain into a pipeline too:

```onion
xs.chunked(3)                     // [[1,2,3],[4,5,6],[7]] - batches of at most 3, last may be smaller
xs.windowed(3)                    // [[1,2,3],[2,3,4],[3,4,5]] - sliding windows, one step at a time
ps.sumBy((p) -> p.age())          // Int - sum of the selector, typed by it as sum is (Long, Double, ...)
ps.averageBy((p) -> p.age())      // Double - average of the selector, 0.0 if empty
ps.maxBy((p) -> p.age())          // the element with the greatest key, null if empty
ps.minBy((p) -> p.born())         // the element with the smallest key: a number, a date, an amount, a string

xs.chunked(2).map { b -> (b as List).size() }   // chains like any other pipeline stage
```

## Http

HTTP client utilities (uses Java 11+ HttpClient).

### GET Requests

```
Http::get(url): String
Http::get(url, headers): String    // headers: ["Name1", "Value1", ...]
```

### POST Requests

```
Http::post(url, body): String
Http::postJson(url, jsonBody): String    // Sets Content-Type: application/json
Http::post(url, body, headers): String   // headers: as for get
```

### Response Object

```
Http::getResponse(url): Response                  // status/body/headers, instead of just the body
Http::getResponse(url, headers): Response         // headers: as for get
Http::postResponse(url, body): Response
Http::postResponse(url, body, headers): Response
```

`Response` has `status(): Int`, `body(): String` and `headers(): List` accessors
(`r.status` with no parentheses calls the same method), plus `isOk(): Boolean`
(2xx) and `isError(): Boolean` (4xx/5xx) helpers, and
`header(name): String?` (the first value of that header, any case) — use
these when the status code or headers matter, not just the body.

### Request Builder

For any method, custom headers, a body and a timeout, build the request and `send()` it.
`send()` returns a `Result[Http.Response, Http.HttpFailure]` (see the Result Module above),
which keeps two outcomes apart:

- **`Ok(response)`**: the server answered, *whatever the status*. A 404 or a 500 is an
  `Ok` too; check `status`, `isOk()` or `isError()` on the `Response`.
- **`Err(failure)`**: no response arrived. The `Http.HttpFailure` says why.

```
val r = Http::request("POST", "https://api.example.com/v1/messages")
  .header("content-type", "application/json")
  .header("x-api-key", key)
  .body(json)
  .timeoutSeconds(120)
  .send()                                  // Result[Http.Response, Http.HttpFailure]

if r.isOk() {
  val res = r.get()
  if res.isError() {
    IO::println("the API said no: #{res.status} #{res.body}")
  } else {
    IO::println(res.body)
  }
} else {
  val f = r.getError()
  f.kind() match {
    case "timeout" => IO::println("gave up after 120 s")
    case "connect" => IO::println("could not reach #{f.url()}: #{f.message()}")
    case _ => IO::println("connection broke: #{f.message()}")
  }
}
```

The two outcomes can also be matched by case. The bindings are typed from the `Result`'s type
arguments, so `ok.value()` is an `Http.Response` and `no.error()` an `Http.HttpFailure`, and the
`match` needs no `case _`:

```
Http::request("GET", url).send() match {
  case ok: Result.Ok => IO::println("HTTP #{ok.value().status}")
  case no: Result.Err => IO::println("no response (#{no.error().kind()})")
}
```

The usual `Result` combinators apply. `fold` collapses both outcomes, `map` reaches into the
response, and `do[Result]` chains requests and stops at the first one that got no response:

```
val line = r.fold((f) -> "no response: #{f.kind()}", (res) -> "HTTP #{res.status}")
val body = r.map { res -> res.body }.getOrElse("")
val both = do[Result] {
  a <- Http::request("GET", urlA).send()
  b <- Http::request("GET", urlB).send()
  yield a.status + b.status
}
```

For a script where "no response" should simply stop the program, use `sendOrThrow()`. It returns
the `Response` and rethrows the original exception: `java.net.http.HttpTimeoutException`, or
another `java.io.IOException`. `send().getOrThrow()` would instead wrap the failure's text in a
`RuntimeException`.

```
Http::request(method, url): Http.Request   // method sent as written: "GET", "PUT", "PATCH", ...
  .header(name, value)                     // adds a header (a repeated name is sent twice)
  .headers(pairs)                          // adds ["Name1", "Value1", ...]
  .body(text)                              // UTF-8 body; without one, no body is sent
  .bodyBytes(bytes)                        // a body that is not text
  .timeoutSeconds(n) / .timeoutMillis(n)   // per-request timeout (default: none)
  .send(): Result[Http.Response, Http.HttpFailure]
  .sendOrThrow(): Http.Response            // throws on no response
  .download(path): Long                    // writes the body to a file; its size

Http.HttpFailure                           // a value, never thrown
  .kind(): String                          // "timeout" | "connect" | "io"
  .isTimeout() / .isConnect(): Boolean
  .method() / .url() / .message(): String
  .cause(): Throwable                      // the underlying exception
```

- `kind` is one of:
  - `"timeout"`: the per-request timeout elapsed.
  - `"connect"`: no connection was made. That covers refused, unknown host, unreachable,
    the 30-second connect timeout, and a failed TLS handshake.
  - `"io"`: the connection broke while sending or receiving.
- Connecting is bounded at 30 seconds with or without a per-request timeout.
- A `Request` is immutable: every step returns a new one, so a base request with
  authentication headers can be shared and extended.
- Programming errors are not outcomes, so they still throw `IllegalArgumentException` at the
  step that names them, not at `send()`. That covers:
  - a malformed URL or method
  - a null header name or value
  - a header the JDK client manages itself (`Host`, `Content-Length`, ...)
  - a non-positive timeout
- A URL from outside the program, such as a user's input, is not a programming error. Check it first:
  `if !Http::isUrl(text) { ... }`. This looks at the text only, so the host may still be one inside your
  own network.
- Effects: building is pure. `send()`/`sendOrThrow()` are `net`, and `download` is `net` and `write`. `--plan` follows the
  builder steps back to a literal URL and shows its host (`net api.example.com`).

### Binary Bodies and Downloads

```
Http::getBytes(url): byte[]
Http::download(url, path): Long          // streams to disk; returns the size in bytes
response.bytes(): byte[]                 // on any Http.Response
```

- `getBytes` and `download` throw `IOException` on a status other than 2xx. An error page is
  never saved as the file.
- `download` never holds the whole body in memory. The file appears only once all of it has
  arrived, so a lost connection leaves the old file as it was.
- For a download that needs a header, use the builder:
  `Http::request("GET", url).header("Authorization", "Bearer t").download("report.pdf")`.
- `response.body()` decodes with the charset the server names, and UTF-8 when it names none.

### Other Methods

```
Http::put(url, body): String
Http::delete(url): String
```

### URL Utilities

```
Http::isUrl(str): Boolean                // an absolute http or https URL
Http::encodeUrl(str): String
Http::decodeUrl(str): String            // same as Codec::urlDecode
Http::buildQuery(params): String        // params: alternating keys and values
Http::buildUrl(baseUrl, params): String // appends "?"/"&" + buildQuery(params)
```

### Example

```
val response: String = Http::get("https://api.example.com/data");
val data: Object = Json::parse(response);

val postResponse: String = Http::postJson(
  "https://api.example.com/users",
  "{\"name\": \"Bob\"}"
);
```

## HttpResource

The object behind the `http"…"` literal (dynamic form: `http(url)`), returned by
`onion.Resources::http`. It bundles a URL with the request methods for that one
endpoint, so a fetch-and-parse pipeline is one expression:

```onion
val h = http"https://api.example.com/users"
h.url()                                // the underlying URL string

h.get()                                // GET, response body as String
h.get(["Authorization", "Bearer t"])   // GET with headers (alternating names/values)
h.getJson()                            // GET, body parsed as JSON (see Json::parse)
h.bytes()                              // GET, response body as byte[]; throws unless 2xx
h.download("users.zip")                // GET to a file, streamed; throws unless 2xx

h.post("body text")                    // POST, response body as String
h.postJson("{\"name\": \"Bob\"}")      // POST with Content-Type: application/json
h.put("body text")                     // PUT, response body as String
h.delete()                             // DELETE, response body as String
```

`read(shape)` GETs the endpoint and parses the body through the `Shape[T]` you pass —
the parse step comes from the shape, and a failure (transport or parse) carries this
URL into the resulting `Defect` (so it says *which endpoint*):

```onion
val o: Outcome[Config] = http"https://api.example.com/config".read(shape)   // Outcome[T], not an exception
```

`eachLine(shape)` GETs the endpoint and reads one value per line of the response body,
keeping both the lines that parsed and the `Defect`s for the ones that didn't — each
positioned on its own line of the response. A transport failure is a single defect, not
an exception:

```onion
val results: List[Outcome[Row]] = http"https://api.example.com/feed".eachLine(shape)
```

`request(method)` escalates to `Http::request`'s full builder, seeded with this resource's
own URL, for anything the fixed verb methods above don't cover — a header, a timeout, a body
on any method, or the response status:

```onion
val res = http"https://api.example.com/x".request("GET")
  .header("Authorization", "Bearer t")
  .timeoutSeconds(5)
  .send()                                // Result[Http.Response, Http.HttpFailure]
```

---

## DateTime

Date and time utilities using epoch milliseconds.

### Current Time

```
DateTime::now(): Long              // Current epoch milliseconds
DateTime::nowString(): String      // ISO format (local timezone)
DateTime::nowString(pattern): String
```

### Parsing

```
DateTime::parse(isoString): Long
DateTime::parse(dateTime, pattern): Long
```

`parse(isoString)` accepts `2026-11-11`, `2026-11-11T10:00[:00]` (local zone), and a value with `Z` or an offset (`2026-11-11T10:00:00+09:00`), which is an exact instant.

### Formatting

```
DateTime::format(epochMillis): String
DateTime::format(epochMillis, pattern): String
```

### Components

```
DateTime::year(epochMillis): Int
DateTime::month(epochMillis): Int       // 1-12
DateTime::day(epochMillis): Int         // 1-31
DateTime::hour(epochMillis): Int        // 0-23
DateTime::minute(epochMillis): Int      // 0-59
DateTime::second(epochMillis): Int      // 0-59
DateTime::dayOfWeek(epochMillis): Int   // 1=Monday, 7=Sunday
DateTime::dayOfYear(epochMillis): Int   // 1-366
```

### Arithmetic

```
DateTime::addDays(epochMillis, days): Long
DateTime::addHours(epochMillis, hours): Long
DateTime::addMinutes(epochMillis, minutes): Long
DateTime::addSeconds(epochMillis, seconds): Long
DateTime::addMonths(epochMillis, months): Long
DateTime::addYears(epochMillis, years): Long
```

`addDays`, `addMonths` and `addYears` move the calendar date and keep the local time, even across a daylight-saving change. `addHours`, `addMinutes` and `addSeconds` add elapsed time.

### Comparison

```
DateTime::diff(time1, time2): Long        // Difference in milliseconds
DateTime::diffDays(time1, time2): Int
DateTime::diffHours(time1, time2): Long   // whole hours / minutes / seconds
DateTime::diffMinutes(time1, time2): Long
DateTime::diffSeconds(time1, time2): Long
DateTime::isBefore(time1, time2): Boolean
DateTime::isAfter(time1, time2): Boolean
DateTime::dayName(epochMillis): String    // "Friday"  (English, locale-independent)
DateTime::monthName(epochMillis): String  // "March"
```

### Factory

```
DateTime::of(year, month, day): Long
DateTime::of(year, month, day, hour, minute, second): Long
DateTime::today(): Long                 // = startOfDay(now())
DateTime::startOfDay(epochMillis): Long
DateTime::endOfDay(epochMillis): Long
```

### Example

```
val now: Long = DateTime::now();
IO::println("Today: " + DateTime::format(now, "yyyy-MM-dd"));

val tomorrow: Long = DateTime::addDays(now, 1);
IO::println("Tomorrow: " + DateTime::format(tomorrow));

val birthday: Long = DateTime::of(1990, 5, 15);
val age: Int = DateTime::diffDays(now, birthday) / 365;
```

---

## Net

TCP sockets. `Http` makes requests; this speaks any protocol, and accepts connections.

### Net::connect

```onion
val conn = Net::connect("example.com", 80)
conn.writeLine("GET / HTTP/1.0")
conn.writeLine("Host: example.com")
conn.writeLine("")
IO::println(conn.readAll())
conn.close()
```

`Net::connect(host, port, timeoutMillis)` gives up rather than waiting for the OS default,
which on a dropped packet can be a minute or more.

A connection reads with `readLine()` (null at end of stream), `readAll()` (UTF-8, until the
peer closes) and `readBytes()`; it writes with `write(text)`, `writeLine(text)` (appends
CRLF, which is what line-oriented protocols expect) and `writeBytes(bytes)`. Every write
flushes, so nothing sits in a buffer unsent. `timeout(millis)` bounds a blocking read,
`closeWrite()` half-closes to signal EOF while still reading, `close()` is idempotent, and
`conn.isClosed()` reports whether it already has been.

### Net::listen

```onion
val listener = Net::listen("localhost", 0, 4)   // 0 asks the OS for a free port
IO::println("listening on " + listener.port())

val peer = listener.accept()
peer.writeLine("hello " + peer.remoteAddress())
peer.close()
listener.close()
```

Port 0 asks the OS for a free port, and `port()` reports the one it chose — that is what
makes a server testable without picking a number and hoping. Binding `"localhost"` keeps it
off the network; passing `null` as the host binds every local address. Closing the listener
is how to unblock a thread parked in `accept()`, and `listener.isClosed()` reports whether
that has happened.

`Net::listen(port)` is the shorthand for that last case: it binds every local address with
a default backlog of 50, equivalent to `Net::listen(null, port, 50)`.

Failures carry the address that failed, so a `catch` in Onion names the host rather than
just saying "connection refused".

---

## Server

An HTTP/1.1 and WebSocket server, written in Onion — no dependency.

### Server::start

```onion
val server = Server::start("localhost", 8080)
server.get("/hello/:name") { req -> Server::text("hi " + req.param("name")) }
server.await()
```

`Server::start(port)` binds every local address; `Server::start(host, port)` binds one.
Port 0 asks the OS for a free port, which `port()` then reports. `await()` blocks until the
process ends. `stop()` stops the server; see [Stopping](#stopping).

### Routing

A route is a method and a path. A segment written `:name` matches any one segment, and
`req.param("name")` returns it, decoded:

```onion
server
  .get("/todos/:id") { req -> Server::text("todo " + req.param("id")) }
  .post("/todos") { req -> Server::text(req.body()).withStatus(201) }
  .delete("/todos/:id") { req -> Server::status(204, "") }
```

| Method | Routes |
|---|---|
| `get`, `post`, `put`, `delete`, `patch` | that HTTP method; `get` also answers HEAD |
| `route(method, path, handler)` | any other method, such as `"OPTIONS"` |
| `handle(path, handler)` | every method |
| `files(prefix, directory)` | the files under a directory (see below) |
| `spa(directory)` | a single-page app: its files, and `index.html` for the addresses it routes itself |
| `handleAll(handler)` | whatever nothing else matched |

- **The more literal route wins.** `/todos/new` is chosen over `/todos/:id`, in whatever order
  they were added.
- **Without `handleAll`**, a known path with another method is a 405 with an `Allow` header, and
  an unknown path is a 404.
- **A handler that throws** is a 500. The server keeps running.

`handleAll` is also the place to route with `match`, when paths need a pattern:

```onion
server.handleAll((req) -> req.path() match {
  case re"/users/(\d+)" (id) => Server::json("{\"id\":" + id + "}")
  case "/health" => Server::text("ok")
  case _ => Server::notFound()
})
```

### Static files

```onion
server.files("/assets", "public")      // GET /assets/app.css is public/app.css
```

- The content type comes from the extension.
- A directory answers with its `index.html`.
- Files are sent from disk, so a large one does not fill the memory.
- Nothing outside the directory is served: not through `..`, and not through a symbolic link.
- A name that starts with a dot, such as `.env`, is a 404. `.well-known` is the exception.

`files`, `spa` and `Server::file` send no more than the client needs:

| The client | Gets |
|---|---|
| has the file already (`If-None-Match`, `If-Modified-Since`) | a 304 without the content |
| asks for a part (`Range`), as a video player or `curl -C -` does | a 206 with that part, or a 416 if there is none |
| asks for several parts at once | the whole file |

- A file carries an `ETag` and `Last-Modified`, made from its time and size.
- It is sent with `Cache-Control: no-cache`: a browser keeps it, but asks each time whether it changed.
- A file dated before 1981 gets none of these. Repeatable builds give every file such a date, so it
  says nothing about the version.

For files whose name changes with their content, as in a Vite build, save even the question:

```onion
server.use { req, next ->
  val answer = next.handle(req)
  if req.path().startsWith("/assets/") && answer.status() == 200 {
    answer.withHeader("Cache-Control", "public, max-age=31536000, immutable")
  } else { answer }
}
```

### Compression

Text, JSON, scripts, SVG and WebAssembly go out as gzip to clients that take it. That holds for
files, handlers and a `WebApi` alike. Answers under 1 KiB are sent as they are.

- `server.compress(false)` turns it off.
- `withHeader("Cache-Control", "no-transform")` leaves one answer as it is. Do that where one answer
  holds both a secret and text that a stranger can choose: its compressed length tells something
  about the secret.
- A handler that sets `ETag` or `Last-Modified` on a 200 gets the 304 as well.

### Request

| Method | Returns |
|---|---|
| `method()`, `path()` | the path is without the query string |
| `param(name)` | what `:name` matched; an error if the route has no such name |
| `longParam(name)` | the same as a `Long`; anything but a whole number is a 404 |
| `params(shape)` | the query parameters as a record, by its `json` shape; what does not fit is a 422 |
| `params()`, `query()` | the query parameters as a `Map`; the raw query string, `""` when absent |
| `body()`, `bytes()` | the body as UTF-8 text, or as it was sent |
| `header(name)`, `headers()` | one header or null; all of them as a `Map` |
| `cookie(name)`, `cookies()` | one cookie or null; all of them as a `Map` |

The body is read in full before the handler runs. A body over 10 MiB is a 413 and reaches no
handler. `server.maxBodySize(bytes)` changes the limit, and `server.maxBodySize("/videos", bytes)` that
of one path.

### Forms and uploads

```onion
server.maxBodySize("/photos", 100L * 1024L * 1024L)
server.post("/photos") { req ->
  val form = req.form()
  val photo = form.file("photo")
  if photo == null { throw Server::failure(422, "no photo") }
  photo.saveTo("photos/" + newId() + ".jpg")
  Server::text("saved " + (form.value("title") ?: "it")).withStatus(201)
}
```

| Method | Returns |
|---|---|
| `form.value(name)`, `form.values(name)`, `form.names()` | the first text of a field or null; all of them; the fields' names |
| `form.file(name)`, `form.files(name)` | the first file of a field or null; all of them |
| `upload.saveTo(path)` | nothing; writes a new file |
| `upload.open()`, `upload.bytes()`, `upload.size()` | the content as a stream or in memory; its length |
| `upload.fileName()`, `upload.contentType()` | what the client says. Do not trust either |

- `req.form()` reads `multipart/form-data` and `application/x-www-form-urlencoded`. Anything else is a 415.
- **A long body does not fill the memory.** Over 1 MiB it waits in a temporary file, which is deleted
  once the request is answered. The files of all requests take at most half of the free disk space.
- `req.open()` reads any body as a stream, and `req.size()` is its length.
- Save an upload under a name you chose. The client's name may be anything.

### Long answers

`Server::stream` writes a body bit by bit, so it never has to fit in memory:

```onion
server.get("/numbers.csv") { req ->
  Server::stream("text/csv") { out ->
    foreach i in 1..1000000 { out.write((i + "\n").getBytes("UTF-8")) }
  }
}
```

- It is written after the handler returned, so a slow client takes no handler's turn.
- If it throws, the connection is cut. The client can then tell that the body is not whole.
- `out.flush()` sends what there is so far.

### Stopping

`stop()` accepts no more connections, waits for the requests in flight, and then closes the rest.
Feeds and WebSockets are closed first.

- It waits at most 5 seconds. `server.graceSeconds(n)` changes that. What is not done by then is cut off.
- A server in `await()` stops the same way when the process gets SIGTERM or Ctrl-C.
- `server.onStop { db.close() }` runs once that is done. Several actions run in the order they were added,
  and one that throws is logged and does not hold up the others.
- Keep the time below what the system allows before it kills the process: 10 seconds under
  Docker, 30 under Kubernetes.

### HTTPS

```onion
val server = Server::startHttps(443, Server::certificate("fullchain.pem", "privkey.pem"))
server.redirectHttp(80)          // sends plain HTTP to HTTPS
server.strictTransport(300L)     // tells browsers to use HTTPS only
```

- The files are PEM, as certbot, acme.sh and mkcert write them. A key with a passphrase is refused.
- **A renewed certificate needs no restart.** The files are looked at every minute. While the new
  ones cannot be read, the old certificate stays, and the log says why.
- It speaks TLS 1.3, and TLS 1.2 with ciphers that have forward secrecy.
- **Browsers use HTTP/2 by themselves**, and nothing changes for your handlers. One connection carries up to 100
  requests at once. `server.http2(false)` turns it off. WebSockets, and plain HTTP, stay on HTTP/1.1.
- `redirectHttp` returns the listener on the other port, which stops with the server.
- `strictTransport(seconds)` cannot be taken back until the time is over. Start with a short one.
- `req.isSecure()` tells whether the client used HTTPS, and `Sessions` then marks its cookie `Secure`.
- `metrics()` has `tls_certificate_expires_timestamp_seconds`, to be warned before it ends.
- Several names: `Server::certificate(...) + Server::certificate(...)`. Each client gets the certificate
  for the name it asks for, and the first one if there is none.

### Certificates from Let's Encrypt

```onion
val server = Server::startHttps(443, Server::letsEncrypt("you@example.com", ["example.com"], "certificates"))
server.redirectHttp(80)          // needed: Let's Encrypt looks here for the proof
```

The server gets the certificate by itself, and renews it when a third of its time is left.

- The names must already lead to this machine, and port 80 must be open to the internet.
- Until the first certificate is there, some seconds as a rule, HTTPS connections are refused.
- **Keep the directory**, here `certificates`, from one deployment to the next. It holds the account's
  key and the certificate, and Let's Encrypt limits how many it gives for the same names in a week.
- When it fails, the log says why. It tries again after 15 minutes, then less and less often.
- A name with a star (`*.example.com`) is refused: port 80 cannot prove it.
- Calling this accepts the terms of Let's Encrypt.
- `Server::acme(directoryUrl, email, names, directory)` uses another authority. Try yours first with
  Let's Encrypt's staging one, `https://acme-staging-v02.api.letsencrypt.org/directory`.
- With several servers behind one name, get the certificate elsewhere, and use `Server::certificate`.

### Access log

`server.accessLog()` writes a line through [`Log`](#log-module) for every request, once it is answered:

```text
2026-12-22T09:25:23.120+09:00 INFO  request id=5f0c2a91b3d4e687 method=GET path=/todos/7 status=200 ms=3 bytes=41 client=127.0.0.1
```

- `ONION_LOG_FORMAT=json` makes each line a JSON object, for a log collector.
- A status of 500 or more is a warning, so `ONION_LOG=warn` shows only those.
- An exception from a handler is an error line with its stack trace and the same `id`.
- `req.id()` gives the `id`, to put on your own lines: `Log::info("paid", ["id": req.id()])`. After
  `server.behindProxy(true)` it is the proxy's `X-Request-Id`, if there is one.
- `cut=true` means that the client was gone before the answer was out. A `refused` line is a
  connection that sent no valid request.
- The query, the headers and the cookies are left out, since they may hold secrets.

### Metrics

`server.metrics()` returns counts and timings as the text Prometheus reads. Serve it where only
your monitoring can reach it, such as a second server on `localhost`:

```onion
Server::start("localhost", 9100).get("/metrics") { req -> Server::text(server.metrics()) }
```

| Metric | Says |
|---|---|
| `http_requests_total` | answers, by `method`, `route` and `status` |
| `http_request_duration_seconds` | a histogram of how long they took, by `method` and `route` |
| `http_requests_refused_total`, `http_requests_cut_total` | malformed or slow requests; clients gone too early |
| `http_requests_in_flight`, `http_requests_waiting` | requests now; those waiting for `maxConcurrent` |
| `http_connections_open`, `http_websockets_open` | connections now |
| `jvm_heap_used_bytes`, `jvm_heap_max_bytes` | memory |

`route` is the route's pattern, such as `/todos/:id`, so there are never more series than routes.
Files are `(file)`, the pages of `spa` `(app)`, `handleAll` `(other)`, and everything else `(none)`.

### Limits

| Limit | What happens past it |
|---|---|
| 64 handlers at once; `server.maxConcurrent(n)` changes it | further requests wait their turn |
| 10,000 open connections | a new one is closed |
| 2500 of them for one client; `server.maxConnectionsPerClient(n)` changes it | a new one is closed |
| no limit on requests; `server.limitRequests(600, 60L)` allows a client 600 a minute | 429 with `Retry-After` |
| 64 KiB of request line and headers | 431 |
| 10 s for the TLS handshake | the connection is closed |
| 30 s for the headers, and between requests on one connection | 408, or the connection is closed |
| a body that arrives slower than 1000 bytes a second, after a minute's grace | 408 |
| request bodies being received that fill a quarter of the heap | 503 |
| a client that takes less than 64 KiB of a longer answer in a minute | the connection is closed |

- Raise `maxConcurrent` when handlers mostly wait for a database or another service.
- A slow client holds a connection, but never a handler's turn.
- **On Java 24 or later, thousands of connections at once cost little:** they get virtual threads. Handlers still run on
  ordinary ones, so a long calculation holds up nobody.
  - The price: a few dozen busy connections get fewer answers per second, about half in our
    [measurement](https://github.com/onion-lang/onion/blob/main/benchmarks/server/README.md).
  - `ONION_JAVA_OPTS=-Donion.server.virtualThreads=false` turns them off.
- A client is an IPv4 address, or an IPv6 /64 network. An office or a phone network may share one
  address, so leave some room.
- After `server.behindProxy(true)`, connections are not counted by client, and `limitRequests` goes
  by `X-Forwarded-For`.
- The limit on connections spares this machine itself, unless you set it.

### Response

| Function | Response |
|---|---|
| `Server::text`, `Server::json`, `Server::html` | 200 with text of that type |
| `Server::bytes(content, contentType)` | 200 with bytes |
| `Server::file(path)` | 200 with one file, sent from disk |
| `Server::notFound()` | 404 |
| `Server::status(code, body)` | anything else |
| `throw Server::failure(code, message)` | an error, from however deep in a handler, as problem JSON |

`Server::file` serves exactly the path it is given. To let a client choose the file, use `files`.

Responses are immutable, so `withStatus`, `withHeader` and `withCookie` hand back a new one:

```onion
val r = Server::json("{\"a\":1}").withStatus(201).withHeader("X-Test", "yes")
```

Building a response touches no socket, so a handler can be tested on its own: read the answer
back with `status()`, `body()`, `bytes()` and `header(name)`.

### Cookies

```onion
val signedIn = Server::text("hi").withCookie("sid", token)
val forAnHour = Server::text("hi").withCookie(Server::cookie("sid", token).maxAgeSeconds(3600).secure(true))
val signedOut = Server::text("bye").withoutCookie("sid")
```

- By default a cookie lasts until the browser closes, covers every path, and is `HttpOnly` and
  `SameSite=Lax`.
- `Server::cookie` returns a `Server.Cookie`. Its steps are `maxAgeSeconds`, `path`, `domain`,
  `secure`, `httpOnly` and `sameSite`.
- `req.setCookie(cookie)` sets one from a handler that returns no `Response`.
- The value may be any text. What a cookie cannot hold is percent-encoded, and `req.cookie`
  decodes it.

### WebSocket

`server.webSocket(path) { socket -> ... }` routes a connection on which both sides send whenever
they like:

```onion
server.webSocket("/rooms/:id") { socket ->
  if !rooms.contains(socket.param("id")) { throw Server::failure(404, "no such room") }
  socket.send("welcome")
  socket.onText { text -> socket.send("you said " + text) }
  socket.onClose { println("gone") }
}
```

| Method | Does |
|---|---|
| `send(text)`, `send(bytes)` | sends a message and returns at once; a client too slow to keep up is disconnected |
| `onText { text -> }`, `onBytes { bytes -> }` | runs for each message, one after another |
| `onClose { }` | runs once, however the connection ended |
| `close()`, `isOpen()` | ends it; whether it still takes messages |
| `request()`, `param(name)` | the request that opened it |

- The handler runs before the connection opens, and may refuse it by throwing `Server::failure`.
- A page of another origin is refused with 403, since its browser would send the user's cookies along.
- A message is at most as long as `maxBodySize` allows.
- To push typed values to a page, use `events` of `WebApi`, which does all this for you.

### Filters

`server.use { req, next -> ... next.handle(req) ... }` runs around every request. The first one
added is the outermost. A filter may answer by itself, or change what `next` answered.

### WebApi

`server.api("/api")` returns a `WebApi`, a JSON API whose handlers deal in records:

```onion
val api = server.api("/api")
api.get("/todos").returns(Todo::doc().list()) { req -> store.all() }
api.post("/todos").takes(Draft::doc()).returns(Todo::doc()) { req, draft -> store.add(draft) }
api.delete("/todos/:id").runs { req -> store.remove(req.longParam("id")) }
```

| Method | Does |
|---|---|
| `get`, `post`, `put`, `patch`, `delete` | starts a route; `takes`, `returns` and `runs` finish it |
| `query(shape)` | after `get(path)` and the like: hands the query parameters to the handler as a record |
| `events(path, shape)` | a feed; `send(value)` pushes to every page listening, `listeners()` counts them. A trailing `{ req -> ... }` may refuse a listener by throwing |
| `events(path, shape, query)` | the same, for pages that send typed query parameters; the check is `{ req, query -> ... }` |
| `feed.send(value) { page -> ... }` | pushes only to the pages the condition picks, by `page.param("id")` for one |
| `feed.onOpen { page -> ... }`, `feed.onClose { page -> ... }` | runs when a page starts to listen, and once it is gone; `page.send(value)` sends to that page only, `page.request()` is its request |
| `typescript()`, `javascript()` | the browser's client, with and without types |
| `allowOrigin(origin)` | lets an app served from another origin call the API |

The client is also served as `client.js` under the prefix. The guide is
[Web Apps](../guide/web-apps.md).

### Sessions

`Sessions[T]` remembers who is signed in, by a cookie. `T` is what a session holds, such as a
user's id:

```onion
val logins = new Sessions[String]()
logins.start(req, "ali")                 // signs in, and sets the cookie
val name: String? = logins.find(req)     // null when nobody is signed in
val sure: String = logins.require(req)   // or answers 401
logins.end(req)                          // signs out
```

| Method | Sets |
|---|---|
| `lifetimeSeconds(n)` | how long an unused session lasts; two weeks unless set |
| `cookieName(name)` | the cookie's name; `sid` unless set |
| `secure(true)` | `Secure` on the cookie always, not only behind HTTPS |

Sessions are kept in memory unless a store is given:

- `new Sessions[String](Sessions::database(db))` keeps them in a database, so they outlive a restart.
- `Sessions::database(db, shape)` keeps a record; a third argument names the table.
- A `Sessions.Store` of your own keeps them anywhere else.

### RateLimit

`new RateLimit(times, seconds)` limits how often something may be tried, counted for each key:

| Method | Does |
|---|---|
| `take(key)` | counts a try; one too many is a 429 with `Retry-After` |
| `tryTake(key)` | the same, returning `false` instead |
| `clear(key)` | starts the key over |

`req.clientAddress()` makes a good key. After `server.behindProxy(true)` it is the address the proxy
reports, not the proxy's own.

---

## Archive

Zip and gzip. Tar is not here: it needs a dependency, and these two are what the JDK can
do on its own.

```onion
Archive::zip("out.zip", ["a.txt", "b.txt"])
Archive::zipDir("site.zip", "site")          // keeps paths relative to "site"
val names = Archive::entries("out.zip")      // without extracting
val written = Archive::unzip("out.zip", "extracted")

Archive::gzipFile("big.log", "big.log.gz")   // streams, rather than reading it all in
Archive::gunzipFile("big.log.gz", "big.log") // and the reverse
val bytes = Archive::gunzip(Archive::gzip(text.getBytes()))
```

**Extraction refuses to write outside the target directory.** An entry named
`../../.ssh/authorized_keys` is the standard "zip slip" attack, and an extractor that
resolves entry names naively writes exactly where it is told; this throws instead, naming
the entry.

**`unzip` always returns absolute paths**, even when `targetDir` was given as a relative
path: it is resolved against the current directory and normalized before any entry is
written.

Entries are written with a fixed timestamp, so zipping the same inputs twice produces the
same bytes — an artefact that differs run to run cannot be checksummed or cached.

---

## Concurrent

Threads, and the pieces needed to use them safely. `Future` could already run one thing off
the current thread, but there was no way to bound how many run at once, to share a counter
between them, to hold a lock, or to hand work from one to another.

`Concurrent` has no virtual threads on purpose: they need Java 21, and Onion targets 17.

### Pool

```onion
val pool = Concurrent::pool(4)                     // or Concurrent::pool() for one per CPU
val bodies = pool.mapAll(urls, (u) -> Http::get(u))
pool.close()
```

`mapAll` returns results **in the input's order**, not in the order they finished — output
that depends on timing is output you cannot test. A failing element is reported once every
task has settled, so one bad input cannot leave workers running behind a caller that has
already given up. `submit(f)` returns a `Future` for a single piece of work.

Pool threads are daemons, so a pool someone forgot to close cannot keep the JVM alive after
`main` returns. `close()` is still the right thing to call; `awaitClose(millis)` waits for
work in flight.

Full API:

- `Concurrent::cpus()` - processors available on this machine (what `Concurrent::pool()`,
  with no argument, sizes itself to)
- `pool.size()` - how many threads this pool has
- `pool.submit(f)` - runs `f` on a worker, returns a `Future`
- `pool.mapAll(items, f)` - see above
- `pool.close()` - stops accepting work and interrupts what is running; idempotent
- `pool.awaitClose(timeoutMillis)` - stops accepting work and waits for what is running;
  returns whether everything finished within the timeout

### Repeated work

```onion
val cleanup = Concurrent::every(60000L) { store.purge() }   // now, then a minute after each run ends
cleanup.close()                                             // waits for the run in progress
```

- The runs take place on one thread, so two never overlap.
- A run that throws is logged as an error, and the next one still takes place.
- `close()` never interrupts a run. `awaitClose(timeoutMillis)` waits no longer than the timeout, and
  returns whether the work has ended.
- The body may call `close()` itself: that run is then the last.
- `isClosed()` tells whether it was closed. The thread is a daemon and does not keep the program alive.

### Counter, Lock, Channel

```onion
val hits = Concurrent::counter()
hits.increment()

val lock = Concurrent::lock()
lock.withLock { /* … */ }         // releases even if the body throws

val chan: Concurrent.Channel[String] = Concurrent::channel(16)   // bounded on purpose
chan.send("work")                   // chan.send(42) is a compile error
val item = chan.receiveTimeout(1000) // a String?, null rather than blocking forever
```

Prefer `withLock` to `acquire`/`release`: a body that throws between a manual pair leaks
the lock and every other thread waits forever. A channel is bounded because an unbounded
one hides a producer outrunning its consumer until memory runs out, and it refuses `null`,
which would be indistinguishable from an empty receive.

Full API:

- `Concurrent::counter()` / `Concurrent::counter(initial)`
- `counter.get()` / `counter.increment()` / `counter.decrement()` / `counter.add(delta)` /
  `counter.set(next)`
- `counter.compareAndSet(expected, next)` - sets the value only if it still equals `expected`
- `Concurrent::lock()`
- `lock.withLock(body)` - see above
- `lock.acquire()` / `lock.release()` - the manual pair `withLock` exists to avoid
- `lock.tryAcquire()` - takes the lock only if it is free; returns whether it was taken
- `lock.isHeld()` - whether the lock is currently held
- `Concurrent::channel(capacity)` - a `Channel[T]`; name `T` with the declared type
  (`val c: Concurrent.Channel[String] = ...`) or `Concurrent::channel[String](capacity)`.
  Left unnamed, the channel takes any value and `receive()` gives an `Object`
- `chan.send(item)` / `chan.trySend(item)` - blocks while full vs. returns false instead
- `chan.receive()` / `chan.receiveTimeout(timeoutMillis)` - blocks until something arrives
  (null once the channel is closed and drained) vs. returns null after the timeout
- `chan.size()` / `chan.isEmpty()`
- `chan.close()` / `chan.isClosed()` - refuses further sends, also one that waits for room; what is already queued can
  still be received, then `receive()` returns null
- `chan.drain()` - everything queued right now, leaving the channel empty

---

## Retry

Tries again what fails now and then, such as a call over the network (`onion.Retry`).

```onion
val page = new Retry(3).run { download(url) }        // three tries at most
```

- When the last try fails, its exception is thrown.
- It waits 200 ms before the second try, then twice as long each time, but never more than 30 seconds.
- Each wait is up to half shorter at random, so many programs do not come back at the same moment.
- `new Retry(5, 100L)` starts with 100 ms. `new Retry(5, 100L, 2000L)` waits two seconds at most.

`onlyIf` says which exceptions are worth another try. Another one is thrown at once:

```onion
val text = new Retry(3).onlyIf((e) -> e is java.io.IOException).run { download(url) }
```

`runUntil` is for a call that returns its failure. After the last try it gives what came back:

```onion
val reply = new Retry(3).runUntil(() -> Http::request("GET", url).send()) { r -> r.isOk() }
```

Retry only what may safely run twice. An order may have arrived even when its answer did not.

## Cache

Keeps results that are slow to get (`onion.Cache`), up to a number of entries and for a limited time.

```onion
val users = new Cache[Long, String](1000, 60000L)    // 1000 entries, each for a minute
val name = users.get(42L) { loadName(42L) }          // loads it only when it is not there
```

- Threads may share a cache. When several ask for a missing key at once, one loads and the others wait for its result.
- When it is full, the entry not used for the longest time goes.
- `new Cache[K, V](1000)`, without a time, keeps an entry until it is pushed out.
- A load that throws is not kept, so the next `get` tries again.

| Method | What it does |
|---|---|
| `cache.get(key) { ... }` | The value, loaded when it is missing or too old |
| `cache.find(key)` | The value, or `null` when it is missing |
| `cache.put(key, value)` | Keeps a value |
| `cache.remove(key)`, `cache.clear()` | Forgets one key, or all |
| `cache.size` | How many entries it holds |

## Db

SQL over JDBC. The driver is not bundled — it is whatever the project declares:

```toml
[dependencies]
"org.postgresql:postgresql" = "42.7.3"
```

```onion
val db = Db::connect("jdbc:postgresql://localhost/app", "user", "secret")

val rows = db.query("SELECT id, name FROM users WHERE age > ?", 18)
val one  = db.queryOne("SELECT * FROM users WHERE id = ?", 7)   // Map[String, Object]?: null when nothing matches
val n    = db.queryValue("SELECT COUNT(*) FROM users")          // Object?: first column of first row, null when none or SQL NULL
db.update("INSERT INTO users VALUES (?, ?)", 8, "ada")
val id   = db.insert("INSERT INTO notes(title) VALUES (?)", "x") // the generated key, a Long

db.transaction((conn) -> {
  conn.update("UPDATE accounts SET balance = balance - ? WHERE id = ?", 100, 1)
  conn.update("UPDATE accounts SET balance = balance + ? WHERE id = ?", 100, 2)
})

db.isClosed()   // false until db.close() is called
db.close()
```

`Db::connect(url)` also has a credential-less, one-argument form for databases that need
none (SQLite, H2): `Db::connect("jdbc:sqlite:local.db")` is `Db::connect(url, null, null)`.

Values are always **bound**, never pasted into the SQL, so `WHERE name = ?` is safe with
any name and there is no way to build the string by accident.

A transaction commits when the body returns and rolls back when it throws, then rethrows.
It returns what the body returns: `val id = db.transaction { t -> t.insert("...") }`.
There is no `begin`/`commit` pair to forget: a body that throws between a manual pair
leaves the connection holding an open transaction, and the next unrelated statement joins
it.

A row is a `Map` from column label to value, in the order selected — the label, so
`SELECT x AS y` gives `y`. Two columns sharing a label is refused rather than silently
losing one; alias one with `AS`. A column is found by name in any case: H2 reports `ID` for
`select id`, and `row["id"]` still reads it.

### Rows as records

`queryAs` reads each row into a record, and `queryOneAs` reads the first one or returns null:

```onion
record User(id: Long, name: String, age: Int?, createdAt: java.time.LocalDate)

val users: List[User] = db.queryAs(User::class, "SELECT * FROM users")
val one: User?        = db.queryOneAs(User::class, "SELECT * FROM users WHERE id = ?", 7)
```

- A component reads the column of the same name, ignoring case and `_`: `createdAt` reads
  `created_at`. Other columns are ignored.
- These are errors that name the column and the component: no such column, a NULL for a component
  that is not `T?`, and a value that does not fit the type (3000000000 for an `Int`).
- A component may be a number, `String`, `Boolean` (0 and 1 count, for SQLite), an enum read by
  name, `LocalDate`, `LocalDateTime`, `Instant`, or the driver's own type.

### Connection pools

A `Conn` belongs to one thread. For a server, or any code on several threads, use a pool:

```onion
val db = Db::pool("jdbc:postgresql://localhost/app", "user", "secret", 20)   // at most 20 connections

db.query("SELECT * FROM users")                    // borrows a connection for this call
db.transaction { conn -> conn.update("...") }      // one connection for the whole body
val n = db.withConnection { conn -> conn.queryValue("SELECT 1") }
db.close()
```

- Inside a `transaction` or `withConnection` body, use the connection it is given. A call on the
  pool there takes a second connection, outside the transaction.
- When every connection stays in use for 30 seconds, the call fails.
- Without a size, `Db::pool(url)` and `Db::pool(url, user, password)` hold at most 10.

### Schema migrations

A migration is a class that extends `Migration`. A project keeps one in each file of `db/migrate`, and
[`onion db:migrate`](../tools/project-cli.md#onion-generate-migration-onion-db) runs them. The
[database guide](../guide/database.md#change-the-schema) starts from the beginning.

```onion
class CreateOrders extends Migration {
public:
  override def change(): void {
    createTable("orders") { t ->
      t.string("code", limit = 20, nullable = false, unique = true)
      t.decimal("total", precision = 12, scale = 2, default = 0)
      t.references("user", foreignKey = true)
      t.timestamps()
    }
    addIndex("orders", ["user_id", "created_at"])
  }
}
```

`createTable` adds the key column `id` itself. `createTableWithoutId` does not.

| In the block of `createTable` | Column |
|---|---|
| `string` (`limit`, 255 by default), `text` | text |
| `integer`, `bigint`, `float`, `decimal` (`precision`, `scale`) | numbers |
| `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` | the database's own type for it |
| `column(name, "tsvector")` | a type written as the database spells it |
| `references("user")` | `user_id` and an index on it; `foreignKey = true` checks that the user exists |
| `timestamps()` | `created_at` and `updated_at`, set when the row is inserted |
| `index(["a", "b"])` | an index, not a column |
| `foreignKey("boss_id", "users")` | a foreign key of a column above |
| `primaryKey(["a", "b"])` | the key of a table made with `createTableWithoutId` |

- Every column takes `nullable = false`. Most take `default = ...`; `sql("...")` as a default is SQL.
- `string`, `integer`, `bigint`, `uuid` and `column` take `unique = true`.

| In `change` | A rollback |
|---|---|
| `createTable`, `createTableWithoutId` | drops the table |
| `renameTable`, `renameColumn` | gives the old name back |
| `addColumn(table, name, type, ...)`, `addTimestamps(table)` | removes the column |
| `addIndex(table, columns)`, `addReference(table, name)`, `addForeignKey(table, toTable)` | removes it |
| `removeIndex`, `removeReference`, `removeForeignKey` | adds it again, with the options given |
| `removeColumn(table, name, type, ...)`, `dropTable(table) { t -> ... }` | makes it again, without its data |
| `changeColumnNull(table, name, nullable)`, `changeColumnDefault(table, name, from, to)` | sets the old one |
| `reversible { dir -> dir.up { ... }; dir.down { ... } }` | runs `down` |
| `removeColumn(table, name)`, `dropTable(table)`, `changeColumn`, `execute(sql)`, `db()` | is an error, before anything changes |

For the last row, write `up` and `down` in place of `change`, or use `reversible`. `db()` is the connection,
to read or change rows.

- **Each migration is one transaction.** When it fails, PostgreSQL and SQLite undo all of it. MySQL, MariaDB
  and H2 cannot undo a schema change: keep one change in a migration there.
- **A statement that refuses a transaction**, such as PostgreSQL's `CREATE INDEX CONCURRENTLY`, goes into a
  migration of its own with `override def transactional(): Boolean = false`.
- **The table `schema_migrations`** has the versions that ran. A migration older than the last one, which
  arrives with a merged branch, still runs.
- **SQLite cannot change a column** or add a foreign key to a table that exists. `changeColumn`,
  `changeColumnNull`, `changeColumnDefault` and `addForeignKey` are errors there. MySQL has no
  `changeColumnNull`: use `changeColumn`.

A program runs the migrations it was built with, or ones it holds itself:

```onion
db.migrate()                                                    // the project's, on a Conn or a Pool
db.migrate(["20261223093000_create_orders": new CreateOrders()])

val migrations = new Migrations(conn)                           // or new Migrations(conn, [...])
migrations.onProgress { line -> Log::info(line) }
migrations.migrate()                                            // the names of what ran
migrations.rollback(2)
migrations.redo()
migrations.migrateTo("20261223093000")
migrations.status()                                             // up(), version() and name() of each
```

### Schema and seeds

`db/schema.on` holds the class `DbSchema`, which extends `Schema`. `onion db:migrate`, `db:rollback` and
`db:migrate:redo` write it from the tables of the database. `db/seeds.on` holds your class `DbSeeds`, which
extends `Seeds`.

```onion
db.loadSchema()                            // the tables of db/schema.on, on a Conn or a Pool
db.migrate()                               // only what is newer than the schema
db.seed()                                  // db/seeds.on

new Migrations(conn).schema()              // the source of db/schema.on, from the tables now
```

- **`loadSchema` wants an empty database.** It never drops a table.
- **The seeds are one transaction.** In `run`, `db()` is the connection and `insertOnce(table, key, others)` adds
  a row unless one with the columns of `key` is there.
- **What the schema has:** tables, columns, keys, foreign keys and indexes, also those with a condition or an
  expression. It leaves out views, triggers, checks, computed columns, and the enums and extensions of PostgreSQL.
  A project that needs them runs its migrations instead: `onion db:migrate --no-dump`.
- **Load it into the kind of database it came from.** A type that Onion has no name for is written as that
  database spells it.

### One type for both

`Db.Session` is the interface of both `Conn` and `Pool`: take a `Db.Session` in a class that only
runs statements, and a test can pass a single connection.

---

## Regex

Regular expression utilities.

### Matching

```
Regex::matches(input, pattern): Boolean   // Entire string matches
Regex::find(input, pattern): Boolean      // Pattern found anywhere
```

### Extraction

```
Regex::findAll(input, pattern): List[String]
Regex::findFirst(input, pattern): String
Regex::groups(input, pattern): List[String]   // First match groups
Regex::groupsAll(input, pattern): List[List[String]]  // All matches groups
```

### Replacement

```
Regex::replace(input, pattern, replacement): String
Regex::replaceFirst(input, pattern, replacement): String
```

`replacement` follows `java.util.regex.Matcher`'s replacement syntax, not plain
text: `$1`, `$2`, ... insert capture groups, and a literal `$` must reach Java as
`\$`. In an Onion string literal that backslash itself needs escaping, so write
`\\$`. (A bare `"\$"` is a compile error: `\$` is not a supported escape.)

```
Regex::replace("2024-05", "(\\d+)-(\\d+)", "$2/$1")   // "05/2024"
Regex::replace("a.b", ".", "\\$")                      // "$$$"  -- literal dollar signs
```

A function computes each replacement. It gets the groups of the match, index 0 being the
whole match, and its result is inserted as it is:

```
Regex::replace("a1b22", re"\d+") { g -> "<" + g[0].length() + ">" }        // "a<1>b<2>"
Regex::replace("x **b** y", re"\*\*(.+?)\*\*") { g -> "<b>" + g[1] + "</b>" }   // "x <b>b</b> y"
```

### Splitting

```
Regex::split(input, pattern): List[String]   // trailing empty fields are kept: ("x;y;;", ";") is 4 fields
Regex::split(input, pattern, limit): List[String]
```

### Utility

```
Regex::quote(literal): String    // Escape special characters
Regex::isValid(pattern): Boolean
```

### Extension-call shadowing

`matches`, `replace`, `replaceFirst` and `split` also work as extension-call
method chains (`s.matches(p)`, `s.replace(p, r)`, ...), but `java.lang.String`
already declares instance methods with these exact names and arities, and an
instance method always wins over an extension method of the same name -- the
same hazard already documented for `Strings`/`Colls`.
`find`, `findAll`, `findFirst`, `groups`, `groupsAll`, `quote`, `isValid` and
`matchGroups` have no such collision and are not shadowed.

Two different traps hide behind that one shadowing mechanism:

- **`replace` silently changes meaning, not just null-safety.**
  `String.replace(CharSequence, CharSequence)` is a **literal** substring
  replacement, while `onion.Regex::replace` treats its second argument as a
  **regex**. So `s.replace(pattern, replacement)` reaches the literal native
  method and gives the wrong answer even for an ordinary non-null `s`:
  ```
  "a1b22c333".replace("\\d+", "-")     // "a1b22c333" -- no literal "\d+" substring, unchanged
  Regex::replace("a1b22c333", "\\d+", "-")  // "a-b-c-"   -- \d+ matched as a regex
  ```
  Use `Regex::replace(...)` explicitly whenever the pattern is a regex, not
  `s.replace(...)`.

- **`matches`/`replaceFirst`/`split` reach a native method that already uses
  regex semantics, so results agree on a non-null receiver -- the divergence
  only shows up on a `null` platform-typed receiver** (a value from
  unparameterized Java interop, per CLAUDE.md), where the native method
  extension-call syntax reaches throws `NullPointerException` instead of the
  null-safe result `onion.Regex` would give (`false` for `matches`, `""` for
  `replaceFirst`, `[]` for `split`). `split` has a second gap even for a
  non-null receiver: `s.split(pattern)` returns a raw `String[]` array, not
  the `List[String]` every other stdlib collection-returning method promises.

### Anchored match

```
Regex::matchGroups(input, pattern): List[String]
```

Matches only if the **whole** `input` matches `pattern` (anchored, unlike `find`/
`findAll`, which match anywhere); returns `null` otherwise. On a match, returns the
capture groups (index 0 is group 1); a group that did not participate in the match
yields `""` rather than `null`. This is the primitive behind the `case re"..." (a, b) =>`
match pattern (see "Regex literals" in CLAUDE.md) — the compiler desugars an anchored
regex pattern into a `matchGroups` call plus a null check.

```
Regex::captureGroup(input, pattern, group): String?
```

The same anchored match, for a single 1-based group, without the `""` substitution:
returns `null` both when the whole match fails and when `group` did not participate in
it, so it distinguishes "absent" from "present but empty" — unlike `matchGroups`, whose
non-null bindings can't. This is the primitive behind a nullable (`T?`) component in
`record ... from re"..."` (see "Shape-First Scripting" in CLAUDE.md): an unmatched
optional group becomes a real `null` there, while a non-nullable component keeps `""`.

### Pattern literal overloads

A `re"..."` literal compiles to a `java.util.regex.Pattern`, not a `String`.
Every matching/extraction/replacement/splitting method above also has an
overload that takes a compiled `Pattern` directly, so a `re"..."` literal can
be passed straight in without going through a `String` pattern:

```
Regex::matches(input, pattern: Pattern): Boolean
Regex::find(input, pattern: Pattern): Boolean
Regex::findAll(input, pattern: Pattern): List[String]
Regex::findFirst(input, pattern: Pattern): String
Regex::groups(input, pattern: Pattern): List[String]
Regex::groupsAll(input, pattern: Pattern): List[List[String]]
Regex::replace(input, pattern: Pattern, replacement): String
Regex::replaceFirst(input, pattern: Pattern, replacement): String
Regex::split(input, pattern: Pattern): List[String]
Regex::split(input, pattern: Pattern, limit): List[String]
```

```
val p = re"[\w.]+@[\w.]+";
val emails: List[String] = Regex::findAll("alice@example.com", p);
```

### Example

```
val text: String = "Email: alice@example.com, bob@test.org";
val emails: List[String] = Regex::findAll(text, "[\\w.]+@[\\w.]+");
// ["alice@example.com", "bob@test.org"]

val masked: String = Regex::replace(text, "@[\\w.]+", "@***");
// "Email: alice@***, bob@***"

if (Regex::matches("hello123", "[a-z]+\\d+")) {
  IO::println("Pattern matched!");
}
```

---

## Map Methods

The methods a `Map` has beyond `java.util.Map`'s own, and the two `List` methods that
build a map. They are written in Onion, in the prelude, and need no import. The
receiver must not be `null`.
They replaced the `onion.Maps` class: see [Migrating to 1.0](../migration/pre-1.0.md).

### Construction

```onion
val m: Map[String, Int] = ["a": 1, "b": 2]   // a LinkedHashMap: insertion order, mutable
val empty: Map[String, Int] = [:]            // empty, mutable
```

### Access

| Call | Result |
|------|--------|
| `m.getOrElse("x") { compute() }` | the value at the key; the block runs only when the key is absent |
| `m.getOrPut("x") { make() }` | the value at the key; when there is none, the block runs and its result is stored. The block may use the map itself, as a recursive memo does |
| `m.keys()` | the keys as a `List`, in order; a snapshot, detached from the map |
| `m.toList()` | the entries as a `List[Map.Entry[K, V]]`, in order |
| `m.getOrDefault("x", 0)` | `java.util.Map`'s own method |
| `m.values()` | `java.util.Map`'s own method: a live view of the map, not a snapshot |

### Transformation

A result map keeps the receiver's iteration order.

```onion
m.mapValues((v: Int) -> v * 2)                 // same keys, new values; mutable
m.mapKeys((k: String) -> k.toUpperCase())      // new keys; mutable. Equal new keys: the later entry wins
m.filter((k: String, v: Int) -> v > 0)         // the accepted entries; mutable
m.filterKeys((k: String) -> k.startsWith("a")) // by key; mutable
m.filterValues((v: Int) -> v > 0)              // by value; mutable
m.invert()                                     // keys and values swapped; mutable
m.mapMap((e) -> new AbstractMap.SimpleEntry[Int, String](e.getValue(), e.getKey()))   // a new Map of what f makes of each entry; mutable
m.map((k: String, v: Int) -> k + "=" + v)      // one value per entry, as a mutable List
m.toList((k: String, v: Int) -> k + "=" + v)   // the same as map
m.forEach((k: String, v: Int) -> println(k))   // java.util.Map's own method
```

A trailing lambda needs no parameter types: `m.map { k, v -> k + "=" + v }`.

### Querying

```onion
m.count((k: String, v: Int) -> v > 0)          // how many entries are accepted
m.anyEntry((k: String, v: Int) -> v < 0)       // true if at least one is accepted
m.allEntries((k: String, v: Int) -> v >= 0)    // true if every one is accepted (true when empty)
```

### Building from lists

```onion
xs.groupBy((x: Item) -> x.category())   // Map[K, List[Item]]; the map and its lists are mutable
xs.countBy((x: Item) -> x.category())   // Map[K, Int] of frequencies; mutable
xs.addFirst(item)                       // these four change xs itself
xs.addLast(item)
xs.removeFirst()                        // gives the element; NoSuchElementException when xs is empty
xs.removeLast()
```

Keys appear in the order they are first seen. Both also work on an array.

### Combination

Each returns a new mutable map and leaves the receiver unchanged.

```onion
m.merge(other)                                 // other's value wins for a key in both
m + other                                      // the same; also m.plus(other), and m += other for a var
m.mergeWith(other, (x: Int, y: Int) -> x + y)  // a key in both gets combine(m's, other's)
m.maxBy((k: String, v: Int) -> v)              // the entry with the greatest value; null for an empty map
m.minBy((k: String, v: Int) -> v)              // the entry with the smallest
m.sumBy((k: String, v: Int) -> v)              // the sum over the entries
m.sortedBy((k: String, v: Int) -> -v)          // a copy in that order; mutable
m.update("a", (v: Int) -> v + 1)               // one value replaced; a plain copy when the key is absent
```

`m.merge(key, value, f)` with three arguments is `java.util.Map`'s own method, which
changes `m`.

---

## Set Methods

The methods a `Set` has beyond `java.util.Set`'s own. They are written in Onion, in
the prelude, and need no import. The receiver must not be `null`.
They replaced the `onion.Sets` class: see [Migrating to 1.0](../migration/pre-1.0.md).

### Construction

```onion
val a = Set::of(1, 2, 3)               // unmodifiable (java.util.Set)
val b = new HashSet[Int]()             // empty, mutable
val c = [1, 1, 2, 3].toSet()           // distinct, first-seen order, mutable
a.toList()                             // back to a List: mutable, iteration order
```

### Set algebra

A result set keeps the receiver's iteration order.

| Call | Result |
|------|--------|
| `a.union(b)`, `a + b`, `a.plus(b)` | every element of either set; mutable |
| `a.intersection(b)` | the elements in both; mutable |
| `a.difference(b)`, `a - b`, `a.minus(b)` | the elements of `a` that are not in `b`; mutable |
| `a.symmetricDifference(b)` | the elements in exactly one of the two; mutable |
| `a.isSubsetOf(b)` | `true` if every element of `a` is in `b` |
| `a.isSupersetOf(b)` | `true` if every element of `b` is in `a` |
| `a.isDisjoint(b)` | `true` if the two share no element |
| `a.containsAll(b)` | `java.util.Set`'s own method; throws `NullPointerException` for a `null` argument |

### Functional operations

```onion
a.map((x: Int) -> x * 2)               // Set of the distinct results; mutable
a.filter((x: Int) -> x > 1)            // Set of the accepted elements; mutable
a.count((x: Int) -> x > 1)             // how many elements are accepted
a.any((x: Int) -> x > 2)               // true if at least one is accepted
a.all((x: Int) -> x > 0)               // true if every one is accepted (true when empty)
a.find((x: Int) -> x > 2)              // the first accepted element, or null
a.forEach((x: Int) -> println(x))      // java.lang.Iterable's own method
```

`map` and `filter` collect into a `LinkedHashSet`, so the result keeps the order in
which elements were first produced.

---

## Next Steps

- [Language Specification](specification.md) - Formal language spec
- [Compiler Architecture](compiler-architecture.md) - Compiler internals
- [Java Interoperability](../guide/java-interop.md) - Using Java libraries
