# Scripting

Onion is built to replace shell scripts when they outgrow bash. This
page tours the scripting toolkit end to end.

## Running Scripts

```bash
onion script.on arg1 arg2     # compile in memory and run
onion --watch script.on       # rerun on every save
onion repl                    # interactive REPL
```

Scripts can use a shebang:

```onion
#!/usr/bin/env onion
println("hello")
```

Top-level statements run in order; `args` holds the command line.
Compile errors exit with a non-zero status.

## Command-Line Arguments

```onion
val opts = Args::parse(args)

if opts.flag("verbose") { ... }          // --verbose (-v is flag("v"))
val out = opts.option("output", "a.txt") // --output=x or --output x
val n = opts.intOption("count", 1)       // numeric with default
val files = opts.positional()            // everything else
```

Ask `flag(..)` and `option(..)` **before** `positional()`. `--verbose a.txt` could be a flag
plus a file or an option with a value; the parser decides when you ask. If `flag("verbose")`
is the only question, `a.txt` goes back to `positional()`. Read `positional()` first and
`a.txt` is not there yet.

## Running External Commands

```onion
val branch = Proc::run("git", "branch", "--show-current")  // capture stdout, throw on failure

val r = Proc::capture("sh", "-c", "ls missing")            // never throws
if r.failed() { println(r.stderr()) }

val code = Proc::exec("make", "build")                     // inherit console, exit status
```

`Proc::runIn(dir, ...)` variants take a working directory. `Proc::command("make").eachLine { l -> ... }`
gives the output as it arrives, and `Proc::command("node", "api.js").start()` runs a command
[beside the script](../reference/stdlib.md#proc-module).

## Questions, Colours and Progress

```onion
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }
if Terminal::confirm("Start on #{port}?", true) { println(Terminal::green("started")) }
Terminal::progress("Copying", Files::glob(".", "*.txt")) { f -> Files::copy(f, f + ".bak") }
```

They behave in a pipe and in CI: no colours, no bar, and a question with a preset takes it.
See [the Terminal module](../reference/stdlib.md#terminal-module).

## Files and Globs

```onion
val text = Files::readText("config.txt")
Files::writeText("out.txt", text.toUpperCase())

foreach f: String in Files::glob(".", "*.on") {
  println(f)
}
Files::glob("src", "**/*.java")    // recursive
```

## JSON and HTTP

```onion
val body = Http::get("https://api.github.com/repos/onion-lang/onion")
val v = Json::value(body)
println(v["name"].asString() + " stars=" + v["stargazers_count"].asInt())
```

`Json::value` returns a navigable value: index into objects and arrays,
then convert with `asString` / `asInt` / `asDouble` / `asBoolean`;
`isNull()` reports missing paths instead of throwing.

## Scheme-Prefixed Literals

`re"..."` / `file"..."` / `http"..."` are RAW string literals (backslashes
pass through — no `\\d` escaping) that desugar to the calls `re(...)`,
`file(...)`, `http(...)`:

```onion
val p    = re"\d+-\d+"                        // compiled Pattern
val rows = file"data.csv".csvRows()           // read + RFC 4180 parse, header-mapped
val text = file"notes.txt".text()             // also: lines() / json() / write() / append()
val body = http"https://api.example.com".get() // also: getJson() / post() / postJson()
```

The literal and the function form are equivalent, so dynamic values just
use `file(path)` or `http("#{base}/users")`. `http"#{base}/users"` is W0013, because the text is raw.

The prefix is not limited to `re`/`file`/`http` — **any identifier** immediately
followed by a raw string is a scheme literal that desugars to `prefix("...")`, so
you can define your own by defining a function of that name (no new machinery):

```onion
def sql(query: String): String = "[SQL] " + query.trim()
def money(raw: String): Double = Double::parseDouble(raw.substring(1))

sql"SELECT * FROM users WHERE id = 5"   // -> sql("SELECT ...")
money"$19.99"                            // -> money("$19.99") -> 19.99
```

With three quotes the text may span lines and hold quotes, still raw:

```onion
def sql(query: String): String = query.trimIndent()

val query = sql"""
  SELECT "id", name
  FROM users
  """
val quoted = re""""(\w+)""""            // a word between quotes
```

The identifier must be immediately adjacent to the quote (`prefix"..."`); with a
space (`prefix "..."`) it is an ordinary identifier followed by a string. A
reserved keyword immediately followed by a string is unaffected — `return"x"`
stays `return "x"`, not a scheme call. An undefined prefix is a normal "method
not found" error, not a lexer error.

## Pattern-Attached Records

Attach a regex to a record and a typed parser is derived from the shape —
capture groups convert to the component types:

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val hits = Access::parseAll(file"access.log".text())   // List[Access], bad lines skipped
val one  = Access::parse(line)                          // Access? (null on no match)
```

To learn why a line failed instead of getting `null`, use a `shape` clause. The shapes guide
has a table of [which one to use](shapes.md#from-re-or-shape).

## Deriving Serialization with `derive!`

`derive!(Json)` / `derive!(Yaml)` synthesize both directions of a format from the
record's shape — no hand-written serializer. `derive!` is a macro (the `!` marks
expansion at the use site), not a type class. Write with `u.toJson()`, and read
with `User::fromJson(s)`.

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

u.toJson()                   // {"name":"ko","age":3}
val a = User::fromJson(s)    // User?  (null on bad input)
u.toYaml()                   // name: ko\nage: 3
val b = User::fromYaml(s)    // User?
```

Every format shares one `toMap` / `fromMap` core, so adding a format is just an
stdlib type with `parse` / `stringify` over the shared `Map` — the macro is
unchanged. `derive!(...)` and a `from re"..."` clause can coexist on one record.
Supported component types are the scalars String / Int / Long / Double / Float /
Boolean / Short / Byte, an enum, a `java.time` value, `BigDecimal`, `BigInteger`, `UUID`, `URI`,
and `T?` of one; a list or a nested record is a compile error (E0062). An
unknown marker is E0063.

## Checks the Build Runs

The compiler runs a `static def` that returns `Boolean` and states `ensures result`, each time
it builds the script. The specification lives next to the code, not in a separate test suite:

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

- **No parameters:** the method must return `true`.
- **With parameters:** the compiler generates sample values, and the method must return `true`
  for all of them. `roundtrip` checks that `parse` reads back what `format` wrote.
- **A failed check** is a compile error (E0113). The message shows the values that failed.
- **A parameter type that cannot be sampled** is also E0113, not a silent skip.

## Pipeline Operator

`e |> f` calls `f(e)`; `e |> f(a)` injects `e` as the first argument. A
newline before `|>` continues the pipeline:

```onion
file"access.log".lines()
  .map { l -> classify(l) }
  .groupBy { c -> c }
  .mapValues { xs -> xs.size }
  |> println
```

A lambda takes the value on the spot, when a step needs it more than once or a name for it:

```onion
val initials = "Ada Lovelace"
  |> { name -> name.split(" ") }
  |> { parts -> parts[0][0..<1] + parts[1][0..<1] }
println(initials)   // AL
```

## Auto-CLI

A top-level `main` with typed parameters derives its whole command-line
interface: required parameters are positional, defaulted parameters become
`--name` flags (`Boolean` defaults become switches), and a usage line is
generated on error:

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void {
  var msg = "hello " + name + " x" + count
  if loud { msg = msg.toUpperCase() }
  println(msg)
}
```

```console
$ onion greet.on world --count 5 --loud
HELLO WORLD X5
$ onion greet.on world --count=5 --loud     # --name=value form works too
HELLO WORLD X5
$ onion greet.on --help                      # prints usage and exits 0
usage: greet.on <name> [--count VALUE] [--loud] [--help]
$ onion greet.on
error: missing argument: name
usage: greet.on <name> [--count VALUE] [--loud] [--help]
```

Flags accept both `--name value` and `--name=value`; `--help` (or `-h`) prints
the generated usage and exits. A camelCase parameter is a kebab-case flag as well:
`def main(makeSample: Boolean = false)` accepts `--make-sample` (shown in the
usage) and `--makeSample`.

A `List` takes several values. Without a default it collects the arguments that are left; with one it
is a flag that may be repeated:

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void {
  println("#{files.size} files, tags #{tags}, depth #{depth}")
}
```

```console
$ onion index.on a.md b.md --tags x --tags y
2 files, tags [x, y], depth 3
```

An `Int` that `main` returns is the exit code, so a shell or a CI job can tell a failure:

```onion
def main(path: String): Int {
  if !Files::exists(path) {
    System::err.println("no such file: " + path)
    return 1
  }
  println(Files::readLines(path).size)
  return 0
}
```

## Putting It Together

```onion
#!/usr/bin/env onion
record Hit(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

def main(log: String, minStatus: Int = 500): void {
  Hit::parseAll(file(log).text())
    .filter { h -> h.status() >= minStatus }
    .groupBy { h -> h.path() }
    .mapValues { xs -> xs.size }
    |> println
}
```
