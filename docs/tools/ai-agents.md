# Onion with an AI Agent

An AI agent such as Claude Code or Codex guesses at Onion from Java, Scala and Kotlin, and guesses
wrong. `onion mcp` lets it ask instead: it checks code, looks up methods and reads the
documentation of the version you have installed.

## Set it up

Install Onion, newer than 0.170.0, then the plugin for your agent:

| Agent | What to do |
|---|---|
| Claude Code | `claude plugin marketplace add onion-lang/onion`, then `claude plugin install onion@onion-lang` |
| Codex | `codex plugin marketplace add onion-lang/onion`, then `codex plugin add onion@onion-lang` |
| Antigravity | `git clone --depth 1 https://github.com/onion-lang/onion`, then `agy plugin install ./onion/plugins/onion` |
| Others | Start `onion` with the argument `mcp`, over standard input and output |

The plugin brings:

| Part | What it does | Where |
|---|---|---|
| Skill | Teaches the language on one page, only when the agent writes Onion | All three |
| Skill `audit` | Lets a model of another maker [look for holes in the contracts](../guide/contracts.md#let-another-ai-look-for-holes) | All three |
| MCP server | The tools below | All three |
| Check after each edit | Runs `onion check` on the project and hands the errors to the agent, which fixes them without asking | Claude Code, Codex |
| Language server | Go to definition, find references | Claude Code |

- **Codex asks once** whether to trust the check. Look at it with `/hooks`.
- **The check says nothing** when there are no errors, and starts nothing for files other than `.on`.
- **Without the plugin,** `claude mcp add onion -- onion mcp` or `codex mcp add onion -- onion mcp` adds
  the tools alone.

To share the tools with everyone who works on a project, commit a `.mcp.json` at its top:

```json
{
  "mcpServers": {
    "onion": { "command": "onion", "args": ["mcp"] }
  }
}
```

`onion` must be on the `PATH`. Otherwise write its full path.

## What the agent gets

| Tool | What it does |
|---|---|
| `check` | The errors and warnings of a snippet, files or the whole project. Runs nothing |
| `run` | Runs a snippet, a script or the project; returns the exit code and the output |
| `test` | Runs the project's tests, or the ones with a given name |
| `debug` | Runs it and shows the variables: at an exception, at a line, or for each line of a function |
| `members` | The methods of a type with their signatures, such as those of `List[Int]` |
| `docs` | Searches this documentation and returns the parts that answer. Also a page, or one section of it |
| `explain` | What an error code means |

- **Relative paths** start from the directory the server was started in.
- **`run`, `test` and `debug` run code with your rights.** Agents normally ask before they call them.
  `onion mcp --read-only` leaves them out.
- **They stop by themselves:** after 60 seconds, or the limit the agent gives, up to 10 minutes. The
  output is cut at 30,000 bytes for each stream.
- **`check` may download** the libraries that a project or a `//> using dep` line names.

## Instructions for a project

Agents read a file such as `AGENTS.md` or `CLAUDE.md` first. A few lines are enough:

```markdown
This project is written in Onion. Before writing it, load the onion skill, or read
the page tools/ai-agents, section "The language on one page", with the `docs` tool of the onion MCP server.
After each edit run `onion check`. Before you finish run `onion test`.
When a result is wrong, look at the variables with `onion debug` instead of adding println.
```

## Looking inside a program

An agent cannot click through a debugger. `debug` answers in one call instead: it runs the program,
notes the variables where it is told to, and goes on.

| The question | The arguments |
|---|---|
| Why does it throw? | `{"path": "cart.on"}` |
| What are the values here? | `{"path": "cart.on", "at": ["7 if sum > 100"]}` |
| Which line makes the result wrong? | `{"path": "cart.on", "trace": ["total"]}` |
| Why does this test fail? | `{"tests": ["empty cart"], "at": ["cart.on:7"]}` |
| Where does it hang? | `{"path": "cart.on", "timeoutSeconds": 5}` |

The command line has the same: [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping).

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

## Checking from another agent

`onion check --hook` reads what the agent just did, as JSON on standard input, and checks the `.on`
files it names. With errors it prints them to standard error and exits with `2`.

| Agent | The event it reads |
|---|---|
| Claude Code | `{"tool_input": {"file_path": "/work/cart.on"}}` |
| Codex | `{"cwd": "/work", "tool_input": {"command": "*** Update File: cart.on ..."}}` |

## Without MCP

The same answers come from the command line: [`onion check`](project-cli.md#onion-check)
with `--format json`, [`onion explain`](project-cli.md#onion-explain), and
[`onion debug`](../guide/debugging.md#see-the-variables-without-stepping).
