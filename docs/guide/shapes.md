# Shapes

A **shape** describes how text and a typed value correspond. You declare it once; parsing,
printing and the failure channel all come from that one description.

## `from re"…"` or `shape`? {#from-re-or-shape}

Both derive a parser for a record from a regex. They differ in what a failure gives you.

| You need | Write |
|---|---|
| a value or `null`; skip bad lines | `record R(...) from re"…"` → `R::parse`, `R::parseAll` |
| the reason a line failed, or `print` back | `record R(...) { shape name = re"…" }` → `R::name()` |
| several formats for one record | several `shape` clauses (`from` can sit beside them) |

In short: `from` when you only care about the matches; `shape` when you care about the rest.

## `derive!(Json, Yaml)` or `shape doc = json`? {#derive-or-json-shape}

Both turn a record into JSON and back. They differ in reach and in what a failure gives you.

| | `derive!(Json, Yaml)` | `shape doc = json` |
|---|---|---|
| Components | scalars, dates, enums, `T?` | scalars, dates, enums, `T?`, `List`, `Map`, nested records |
| Failure | `null` | `Outcome` with every defect and its path |
| Formats | JSON and YAML | JSON; also `= yaml`, `= toml` |
| Call | `u.toJson()`, `User::fromJson(s)` | `Doc::doc().print(d)`, `Doc::doc().parse(s)` |
| Extras | `toMap` / `fromMap` | `jsonSchema()`, laws |

- **`derive!(Json, Yaml)`:** a flat record, you want the one-line call, or you need YAML.
- **`shape doc = json`:** the record has lists or nested records, you must say *why* an input failed, or you need a JSON Schema.

## The problem it solves

Reading a log line into a record has always been possible:

```onion
record Access(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val rows = Access::parseAll(logText)
```

Run that over a thousand lines where five are corrupted, and you get 995 rows. The other
five are gone — not counted, not reported, and indistinguishable from a file that only ever
had 995 lines. `Access::parse` on one of them returns `null`, which is also what it returns
for a line that is not an access log entry at all.

## Declaring a shape

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}
```

`shape name = ...` gives the boundary a name, so a record can carry as many as it needs:

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
  shape tabbed = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
  shape doc    = json
}
```

`shape` is a soft keyword — it stays usable as an ordinary identifier.

## Reading

`parse` returns an `Outcome`: a value, or **every** reason there is not one.

```onion
val o = Access::common().parse(line)
if o.isOk() { println(o.get().path()) }
else        { println(o.describe()) }
```

A defect knows where it came from and what was expected:

```onion
Access::common().parse("10.0.0.1 GET")
// ip: ... no. The whole line did not match:
//   expected "match of /(\S+) (\w+) (\S+) (\d+)/", found "10.0.0.1 GET"

Access::common().parse("10.0.0.1 GET /x 99999999999")
//   status: expected Int, found 99999999999      <- a broken field, not a non-match
```

That distinction is the one `from re"..."` cannot express: it returns `null` for both.

## Reading many lines

```onion
val each = Access::common().eachLine(logText)

val rows    = Outcome::values(each)     // the 995 that read
val defects = Outcome::defects(each)    // the 5 that did not, with line numbers

foreach d: Defect in defects {
  println("line " + d.origin().line() + ": " + d.expected())
}
```

Use `lines()` instead when a partial result is meaningless — it is all-or-nothing, and
reports every bad line's defect together.

## Writing

A shape prints as well as parses, and the two agree:

```onion
val s = Access::common()
s.parse(s.print(row)).get() == row     // true
```

Not every pattern can print. `\s+` as a separator has no unique rendering — how many
spaces? — so such a shape is read-only and says so:

```onion
record Pt(x: Int, y: Int) {
  shape loose = re"(-?\d+)\s+(-?\d+)"
}

Pt::loose().canPrint()     // false
```

This is a question you can ask, rather than a method that silently does not exist.

Some shapes can print but still refuse a particular value, when printing it would break
the round-trip. `lines()` and `sepBy(separator)` join each element's rendering with a
delimiter — a newline, or the separator text — so a real boundary can be told apart from
an element's own content on read-back. If an element's rendering already contains that
delimiter, joining would silently split it into a bogus extra element instead. Both throw
`IllegalArgumentException` naming the offending element's index rather than misrender:

```onion
val intList: Shape[List[Int]] = intShape.sepBy(",")
intList.print(evilInts)   // throws: element at index 1 contains the separator, ...
```

`shape name = config` has the same protection one level up: a `key = value` line runs to
the end of the line, so a value whose text contains a line break cannot be represented
either — `print` and `printLossless` throw naming the offending field instead of
injecting a fake extra entry.

## Documents

Naming a format instead of a pattern reads a structured document, with the component names
as keys:

```onion
record Person(name: String, age: Int) {
  shape doc = json
}

Person::doc().parse("{\"age\": 30}")
//   name: expected String, found absent
```

Supported formats are `json`, `yaml`, `toml` and `config`. An unrecognised name is a compile error (E0076).

### Lists, nested records and absent keys

A `json`, `yaml` or `toml` shape reads structure, not just scalars. Beyond the scalar component types, its
components may be:

- `List[S]` for a scalar `S` — a JSON array of that scalar
- `R`, a record that declares a json, yaml or toml shape of its own — a nested object
- `List[R]` of such a record — an array of objects
- an enum with `case`s that declares a json shape — [one of several objects](#one-of-several)
- an enum without `case`s — the name of a constant
- a `java.time` value, `BigDecimal`, `BigInteger`, `UUID` or `URI` — [see below](#dates-money-and-enums)
- `Map[String, T]` of any of these — an object with any keys
- `T?` of any of these — the key may be absent or `null`, and the component is then `null`

```onion
record Action(owner: String, task: String) {
  shape doc = json
}

record Summary(title: String, decisions: List[String], actions: List[Action], lead: Action?) {
  shape doc = json
public:
  static def nested(): Boolean
    ensures result
  {
    val v = new Summary("sync", ["ship"], [new Action("sato", "review")], null)
    return Summary::doc().parse(Summary::doc().print(v)).get() == v
  }
}
```

A nested record is read through its **first** json shape in declaration order, or its first yaml
or toml one when it has no json shape. The record may be declared
anywhere, and may even contain itself (`record Node(name: String, kids: List[Node])`).

Failures still accumulate, and each names the whole path to where it happened. A bad
element never hides its siblings:

```onion
Summary::doc().parse("{\"title\": \"t\", \"decisions\": [\"a\", 3], \"actions\": [{\"owner\": \"o\"}, 5]}")
//   decisions[1]: expected String, found 3
//   actions[0].task: expected String, found absent
//   actions[1]: expected object, found 5
```

A `yaml` shape reads a workflow or a compose file the same way, a `toml` shape a `Cargo.toml`, and a defect names the line:

```onion
record Step(name: String?, uses: String?, run: String?) { shape doc = yaml }
record Job(steps: List[Step]) { shape doc = yaml }

val job = Job::doc().parse(Files::readText("job.yaml"))
job.defects().forEach { d -> println(d) }
// <input>:4: steps[1].run: expected String, found 5
```

### Dates, money and enums

These need no shape of their own:

```onion
import {
  java.math.BigDecimal
  java.time.LocalDate
}

enum State { DRAFT, SENT, PAID }

record Invoice(number: String, due: LocalDate, state: State, amounts: Map[String, BigDecimal]) {
  shape doc = json
}

val text = """{"number": "A-1", "due": "2026-01-31", "state": "SENT", "amounts": {"JPY": 1200, "USD": 19.99}}"""
val invoice = Invoice::doc().parse(text).get()
println(invoice.due().plusDays(30L))       // 2026-03-02
println(invoice.amounts()["USD"])          // 19.99

Invoice::doc().parse(text.replace("SENT", "sent")).defects().forEach { d -> println(d) }
// <input>:1: state: expected "DRAFT" or "SENT" or "PAID", found "sent"
```

| Component | In the document |
|---|---|
| `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime`, `Instant` | ISO 8601 text; a date of its own in TOML |
| `Duration` | `1h30m`, `2d 4h`, `1.5s`, `250ms`, or ISO 8601 text such as `PT1H30M`. Written as ISO 8601 |
| `BigDecimal`, `BigInteger` | a number, read with every digit; a text with a number in it is read too |
| an enum | the constant's name, exactly |
| `UUID`, `URI` | text |

### Default values

A component's default is used when its key is absent, in a `json`, `yaml`, `toml` or `config` document:

```onion
record Service(host: String, port: Int = 8080, note: String? = "none") {
  shape doc = json
}

println(Service::doc().parse("{\"host\": \"a\"}").get())
println(Service::doc().parse("{\"host\": \"a\", \"note\": null}").get())
// Service(host=a, port=8080, note=none)
// Service(host=a, port=8080, note=null)
```

- A key that is there is read as always. A wrong value is a defect, and does not fall back on the default.
- An explicit `null` is kept for a `T?`. For any other component it is a defect.
- A default may read an earlier component: `record Span(from: Int, to: Int = from + 1)`.
- `print` writes every component. `parseLossless` and `printLossless` of a `config` shape add no line for a
  default that was used. A `config` shape cannot write a `null` for a component with a default, and throws
  `IllegalArgumentException`.
- A regex shape and `derive!` do not use defaults.

### What each format reads

Only `json`, `yaml` and `toml` read lists, maps and nested records. A regex or `config` shape reads one value per
component: a scalar, a date, an enum, a `BigDecimal`, a `UUID`:

```onion
import { java.time.Instant }

enum Level { INFO, WARN, ERROR }
record Line(at: Instant, level: Level, text: String) from re"(\S+) (\w+) (.*)"

val line = Line::parse("2026-12-24T10:00:00Z WARN disk is full")
println(line?.level())                                        // WARN
println(Line::parse("2026-12-24T10:00:00Z LOUD disk"))        // null: no such Level
```

Because every shape of a record reads the same components, a record that mixes them does
too — E0061 names the clause that cannot read the component.

A regex or `config` shape does accept `T?`, the same as the others: an
absent key, or a capture group that did not participate in the match, reads as `null`
instead of the non-null sentinel a missing non-nullable component gets (`""` for a
`String`). `derive!(Json, Yaml)` accepts `T?` too: a missing/JSON-null key reads as
`null`, and a `null` component writes back as a real JSON/YAML `null`, not an omitted
key. A present key with the wrong type still fails the whole record either way.

### One of several {#one-of-several}

An enum with `case`s reads an object that is one of several kinds. The key `type` says which:

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Left(number: Int)
  case Closed
}

Event::doc().parse(text) match {
  case Outcome.Ok(Renamed(title)) => println("now " + title)
  case Outcome.Ok(event) => println("something else: " + event)
  case Outcome.Bad(defects) => foreach d in defects { println(d) }
}
```

| Value | Text |
|---|---|
| `new Renamed("Plan")` | `{"type":"Renamed","title":"Plan"}` |
| `new Closed()` | `{"type":"Closed"}` |

- The clause stands before the first `case`.
- An unknown or absent `type` is a defect at `type` that lists the cases.
- The JSON Schema is an `anyOf`, and the TypeScript type is a union.

### A JSON Schema for structured output

A json shape can describe the documents it reads as a JSON Schema — the form an LLM's
structured-output mode takes. The record is then the one description of the answer, rather
than a record plus a hand-written schema that has to be kept in step with it:

```onion
Summary::doc().jsonSchema()
// {"type":"object",
//  "properties":{"title":{"type":"string"},
//                "decisions":{"type":"array","items":{"type":"string"}},
//                "actions":{"type":"array","items":{"type":"object", ... }},
//                "lead":{"anyOf":[{"type":"object", ... },{"type":"null"}]}},
//  "required":["title","decisions","actions"],
//  "additionalProperties":false}
```

Every object is closed (`additionalProperties: false`) and requires every non-nullable
component without a default; a nullable one admits `null`. Integers become
`integer`, `Double`/`Float` become `number`. The schema is JSON text; `Json::parse` turns it
into a map to embed in a request body.

`hasJsonSchema()` answers whether a shape can do this — only a json shape can, and every
other shape's `jsonSchema()` throws rather than describe documents it does not read.

`describe(component, text)` attaches a `"description"` to one component, for the field
guidance a hand-written schema carries — structured-output quality depends on it, and this
needs no language change:

```onion
val schema = Summary::doc()
  .describe("title", "a one-line summary of the decision")
  .describe("risk", "1 (low) to 5 (high)")
  .jsonSchema()
```

It returns a new shape; parsing and printing are unchanged, and calls chain. It throws
`UnsupportedOperationException` where `jsonSchema()` would, and `IllegalArgumentException`
for a component name the shape does not have.

## Files and URLs

```onion
val one  = file"person.json".read(Person::doc())
val many = file"access.log".eachLine(Access::common())
val api  = http"https://example.com/p".read(Person::doc())
val rows = file"people.csv".csv(Person::doc())      // a List[Person], one for each row
```

A CSV file is read through a `json` shape whose components are single values; see
[the Csv module](../reference/stdlib.md#csv-module).

Every defect carries the path or URL, so a failure says *which* resource. An unreadable
file is a defect too, not an exception — reading something that might not be there is the
ordinary case at a boundary.

The method is `read`, not `as`: `as` is the cast keyword.

## Lossless shapes: L1 and L2

Every printing shape guarantees **L1**, the round-trip law: `parse(print(v)) == Ok(v)`.
The reverse law — **L2**, `print(parse(t)) == t` — is false in general, for ordinary
reasons: `"007"` is a perfectly good `Int` that prints back as `"7"`, and two documents
that differ only in whitespace parse alike. A shape that satisfies L2 as well is
**lossless**, and losslessness is what an edit-and-write-back is built on.

`shape name = config` is the first lossless shape: a commented `key = value` document.
`parseLossless` returns the value together with a `Residue` — everything the shape did
not consume: comments, blank lines, key order, spacing, unknown keys, and the original
spelling of every value. `printLossless` reassembles the two:

```onion
record Server(host: String, port: Int, debug: Boolean) {
  shape cfg = config
public:
  static def l2(): Boolean
    ensures result
  {
    val t = "# prod\nhost = h\nport = 007\ndebug = true\n"
    val r = Server::cfg().parseLossless(t).get()
    return Server::cfg().printLossless(r.value(), r.residue()) == t
  }
}
```

The `ensures result` predicate is the point: L2 is not a comment, it is machine-checked at build
time, and a shape that stopped satisfying it would stop compiling. Editing goes through
the same pair — change one component and only its value slot re-renders; an *unchanged*
component keeps its original spelling, so `007` stays `007` unless the program actually
changed the port.

Losslessness is a claim, not a default: `isLossless()` answers honestly, a lossy shape
refuses `parseLossless` instead of pretending with an empty residue, and a residue is
only accepted by the shape that produced it.

A `String` value in a config file follows one rule: text in double quotes is taken
literally, anything else is trimmed. `print` quotes a value only when it needs it (padded,
starting with `"`, or containing ` #`), so an L1 round trip never loses a space:

| In the file | Reads as |
|---|---|
| `name = "Alice"` | `Alice` |
| `name =   Alice  ` | `Alice` |
| `name = "  Alice  "` | `  Alice  ` |
| `name = Alice   # admin` | `Alice` |
| `name = "A #1"  # admin` | `A #1` |
| `name = a#b` | `a#b` |

Whitespace followed by `#` starts a trailing comment, in any component. Quote a value that
needs ` #`. An edit through `printLossless` keeps the line's comment.

Inside the quotes, `\"` is a quote and `\\` a backslash; any other backslash stays as it
is. A quoted value with no closing `"`, or a bare `"` inside, is a `Defect` on its line.

### Editing a file through the lens

`Lossless` is a lens: `edit` focuses an update on the value, `render` reassembles the
text through the residue. With `file"..."` supplying a byte-faithful read, "change one
key in the config without destroying it" — the task every ad-hoc config editor gets
wrong — is three lines, and the write-back is a declared, checked effect when it lives
in a `tool`:

```onion
val lens = file(path).readLossless(Server::cfg()).get()
val out  = lens.edit { v -> v.copy(port = 9090) }.render()
Files::writeText(path, out)
```

`diff` afterwards shows exactly one changed line. The demo (`run/ConfigEditDemo.on`)
runs this as a tool, so `--plan` shows the read and the write before anything happens.

## Checking a shape at build time

A `static def` that returns `Boolean` and states `ensures result` runs at compile time, so the
round-trip property can be machine-checked. With parameters it is sampled:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::text().parse(Pt::text().print(p)).get() == p
}
```

A predicate whose parameter type cannot be sampled is an error (E0113), not a silent skip — a
check that does not run must not look like one that passed.

## Writing your own shape

The shipped derivations (`re""`, `json`, `yaml`, `toml`, `config`) are a closed set on purpose —
their laws come with them. For a format the compiler has never heard of — fixed-width
records, binary framing, a bespoke wire protocol — implement `onion.Shape[T]` directly:

```onion
class FixedWidth conforms Shape[Person] {
public:
  def this {}
  def parse(text: String, origin: Origin): Outcome[Person] { ... }
  def canPrint(): Boolean = true
  def print(v: Person): String { ... }
  def describe(): String = "fixed-width Person"
}

def fixedWidthL1(): Boolean
  ensures result
{
  val s = new FixedWidth()
  val v = new Person("KOTA", 42)
  return s.parse(s.print(v)).get() == v
}
```

The combinators — `eachLine`, `sepBy`, `xmap`, `orElse` — come for free, and failures
speak the same `Outcome`/`Defect` vocabulary as every shipped shape.

The build checks the round trip of a shape you write, without being asked. It samples values and
requires `parse(print(v))` to give `v` back:

- A value that does not come back is a compile error (**E0114**), and the message shows it.
- Override `printable(v)` when the shape can print only some values.
- A value type that cannot be sampled is the warning W0022, and a shape that does I/O is W0023.
- A parse-only shape says so with `canPrint(): false`, and is not checked.

A predicate like `fixedWidthL1` adds a value you chose yourself. A false one is E0113.

## When to reach for `Shapes` directly

`onion.Shapes` exposes the same four constructions `shape name = ...` derives, as
ordinary API, for a shape over a type you did not declare:

- `Shapes::regex` — the `re"..."` form
- `Shapes::json` — the `json` form; its five-argument overload takes the extended
  component tags (`List[Int]`, `Nested`, a trailing `?`) and one nested-shape thunk per
  component
- `Shapes::yaml` — the `yaml` form
- `Shapes::toml` — the `toml` form
- `Shapes::config` — the `config` form, lossless (`parseLossless`/`printLossless`) like
  `shape name = config`

## See also

- [Scripting](scripting.md) — scheme literals, `|>`, auto-CLI
- [Language specification](../reference/specification.md#records)
- `run/BrokenLogDemo.on` — the whole thing in one program
