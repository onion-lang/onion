<p align="center"><img src="docs/assets/onion-logo.svg" width="128" height="128" alt="Onion logo: a round, smiling onion with a small green sprout"></p>

## Onion — Scripts that grow into programs. [![Build Status](https://github.com/onion-lang/onion/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/onion-lang/onion/actions)

Onion is a statically typed language that runs on the JVM and calls Java directly. You run a
file with one command, and the compiler checks what your functions promise.

## The bug your test does not find

`middle` gives the number halfway between two others. `requires` says what it needs, and
`ensures` says what it gives back. Both are ordinary `Boolean` expressions.

```scala onion
// middle.on
def middle(lo: Int, hi: Int): Int
  requires 0 <= lo && lo <= hi
  ensures lo <= result && result <= hi
  = (lo + hi) / 2

println(middle(10, 20))
```

```console
$ onion middle.on
[W0028] middle.on:2:1: warning: 'middle' can break its ensures: for example when
lo = 536870914, hi = 1619001342, result = -1069547520. Strengthen its requires or an
invariant, weaken the ensures, or fix the body
1 warning(s)
15
```

The answer, 15, is right, and a test with these numbers would pass. The compiler looked at
**every** `Int` instead: `lo + hi` can pass the largest one and turn negative. Write
`lo + (hi - lo) / 2`, and the warning is gone. That is a proof, not a longer test.

**Let an AI write the code, and read the promise.** `@Verified` makes a broken promise an
error. It also refuses a promise with a gap:

```scala onion
@Verified
class Account {
  var held: Int = 0
  invariant held >= 0
public:
  def balance(): Int
    ensures result == held
    = held

  def withdraw(amount: Int): Boolean
    requires amount > 0
    ensures result == (amount <= old(balance()))
  {
    if amount > held { return false }
    held -= amount
    return true
  }
}
```

```console
$ onionc account.on
account.on:10:7: [E0137] the ensures of 'withdraw' leaves `balance()` open: more than one
value is allowed. Say which it is, or write `@Loose` on the method when that is meant.
For example when balance() = 9 or 8.
  10 |   def withdraw(amount: Int): Boolean
     |       ~~~~~~~~
1 error to fix.
```

`withdraw` says when it succeeds, but not what happens to the money. One more line closes the gap:

```txt
    ensures balance() == (if result { old(balance()) - amount } else { old(balance()) })
```

You write no proofs. A loop may need an `invariant`: one line that stays true in every round.

A promise can speak of a whole array. [This sort](run/VerifiedSearch.on) is proved to put the numbers
in order and to lose none, for arrays of every length.

**What it does not do.** What it cannot follow is reported as not proved, never as proved.

- It does not follow `Float` and `Double` arithmetic, the elements of a `Map`, or what adding to a
  `List` leaves in it.
- A proof covers a method that returns, not an endless loop or a thrown exception.
- Whether the promise is the one you wanted is still yours to read.

Contracts are a preview feature. [The guide](docs/guide/contracts.md) has the rest.

## From a script to a program

Start with a few lines. Keep the same file as it becomes a tool, a web service and a jar.

**1. A script.** No class, no project, no build step. It is type-checked before it runs.

```scala onion
// todo.on: list the TODOs under this directory
foreach f in Files::glob(".", "**/*.on") {
  foreach line in file(f).lines() {
    if line.trim().startsWith("// TODO") { println("#{f}: #{line.trim()}") }
  }
}
```

```console
$ onion todo.on
lib/util.on: // TODO: handle errors
```

**2. A command-line tool.** Name the data with a record and give `main` typed parameters.
The flags and `--help` come from its signature.

```scala onion
record Todo(file: String, line: Int, text: String) derive!(Json)

def find(dir: String, tag: String): List[Todo] {
  val found: List[Todo] = []
  foreach f in Files::glob(dir, "**/*.on") {
    foreach (i, line) in file("#{dir}/#{f}").lines().withIndex() {
      if line.trim().startsWith("// " + tag) { found << new Todo(f, i + 1, line.trim()) }
    }
  }
  return found
}

def main(dir: String = ".", tag: String = "TODO"): void {
  foreach t in find(dir, tag) { println("#{t.file()}:#{t.line()}: #{t.text()}") }
}
```

```console
$ onion todo.on --tag FIXME
lib/util.on:4: // FIXME: slow
$ onion todo.on --help
usage: todo.on [--dir VALUE] [--tag VALUE] [--help]
```

**3. A web service.** `derive!(Json)` already wrote `Todo::toJson`, so only `main` changes:

```scala onion
def main(dir: String = ".", tag: String = "TODO", port: Int = 8080): void {
  val server = Server::start("localhost", port)
  server.handle("/todos", (req) -> Server::json("[" + find(dir, tag).map(Todo::toJson).join(",") + "]"))
  server.await()
}
```

```console
$ onion todo.on &
$ curl localhost:8080/todos
[{"file":"lib/util.on","line":3,"text":"// TODO: handle errors"}]
```

**4. A program you can hand over.** Move the file into a project, unchanged:

```console
$ mkdir src && mv todo.on src/main.on
$ onion init todo      # adds onion.toml and a first test
$ onion test
$ onion package        # one jar; it needs Java, not Onion
$ java -jar target/todo-0.1.0.jar --port 9000
```

From there, `onion add` brings in Maven libraries, and the language server gives your editor
completion, references and rename.

## Installation

One command, on a machine with nothing on it. Without a JDK 17 or later, it brings one of its own.

```sh
# Linux and macOS
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh
```

```powershell
# Windows (PowerShell)
irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1 | iex
```

Run it again to update. The [VS Code extension](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang)
has errors, completion and a debugger on F5, and can install Onion for you. [Options, other ways to install, and how to remove
it](https://onion-lang.org/getting-started/installation/).

Once installed, run scripts directly — shebang scripts work too:

```sh
echo 'println("hello")' > hello.on
onion hello.on
```

```scala onion
#!/usr/bin/env onion
println("Hello, " + args[0] + "!")
```

Or start a multi-file project instead of a single script:

```sh
onion new hello
cd hello
onion run
onion test
```

See the [Project CLI guide](https://onion-lang.org/tools/project-cli/)
for the manifest, source layout, build cache, and test conventions.

## With an AI agent

A plugin teaches Claude Code, Codex and Antigravity to write Onion. It checks the code after each edit
and gives the agent tools to run, test, debug and look things up. In Claude Code:

```txt
/plugin install onion --marketplace onion-lang/onion
```

[The other agents, and what is in it](docs/tools/ai-agents.md).

## Language Snapshot

Local `val` / `var` declarations can omit types when an initializer is present, and control-flow constructs such as `if` are expressions.

```scala onion
val name = "Onion"
val label = if name.length > 0 { "ok" } else { "empty" }

val xs = [1, 2, 3]                       // List literal
val ages = ["alice": 12, "bob": 34]      // Map literal (insertion-ordered)

val double: Int -> Int = x -> x * 2      // lambdas: bare params, expression bodies
foreach i: Int in 0..<xs.size() {        // ranges: a..b inclusive, a..<b exclusive
  println("xs[#{i}] = #{xs.get(i)}") // interpolation (nested strings OK)
}

val cmp: Comparator[Integer] = (a, b) -> (b as Int) - (a as Int)  // SAM conversion
Collections::sort(mutable, cmp)

val branch = Proc::run("git", "branch", "--show-current")  // run external commands
val opts = Args::parse(args)                                // CLI flags & options
foreach f: String in Files::glob(".", "*.on") { ... }       // glob
// onion --watch script.on  -> rerun on every save

def add(x: Int, y: Int): Int = x + y

val double: Int -> Int = (x) -> { return x * 2; }
val inc = (x: Int) -> { return x + 1; }
println(double(21))
```

### Boundaries

A `shape` says once how text and a typed value correspond. The parser, the printer and the
list of what could not be read all come from it:

```scala onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}

val each = file"access.log".eachLine(Access::common())
foreach a: Access in Outcome::values(each) { println(a.status() + " " + a.path()) }
foreach d: Defect in Outcome::defects(each) {
  println("line " + d.origin().line() + ": " + d.expected())
}
```

A thousand-line log with five corrupted lines gives you 995 rows **and** the five you could
not read, each with its line number.

A property you state with `ensures result` is checked at build time:

```scala onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean ensures result =
    Pt::text().parse(Pt::text().print(p)).get() == p
}
```

The compiler really runs it, over generated samples. It is not on `Access` because it would
fail there: `\S+` cannot match an empty string, so an `Access` with an empty `ip`
prints text that does not parse back.

See [Shapes](https://onion-lang.org/guide/shapes/) for the whole story: named shapes per
record, `Outcome` instead of `null`, per-line reads that keep what failed, and `canPrint()`
answering whether a shape is reversible rather than the printing method silently not
existing.

### Null Safety

Kotlin-style null safety, including nullable-aware generics:

```scala onion
val name: String? = lookup()
val len = name?.length() ?: 0          // safe call + Elvis
val first = rows?[0]                   // safe indexing
val sure: String = name!!              // non-null assertion (throws on null)

if name != null {
  println(name.length())           // smart cast: name is String here
}

class Box[T] { ... }                   // bare [T] accepts String? too;
new Box[String?](name)                 // deref inside the body needs ?. / checks
```

### Records, Enums and Primary Constructors

```scala onion
record Pair[A, B](first: A, second: B)
val (a, b) = new Pair[String, Integer]("x", 42)   // destructuring

enum Planet(mass: Double) {
  MERCURY(3.3e23),
  EARTH(5.97e24)
public:
  def heavierThan(other: Planet): Boolean = this.mass() > other.mass()
}

class Point(val x: Int, val y: Int) {              // primary constructor
public:
  def dist(): Int = this.x * this.x + this.y * this.y
}

sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Rect(w: Int, h: Int) conforms Shape
shape match {                                     // exhaustiveness-checked
  case Circle(r) => println("circle " + r)
  case Rect(w, h) => println(w * h)
}
```

### Type Classes

```scala onion
trait Numeric[T] {
  def plus(a: T, b: T): T
  def zero(): T
}
instance Numeric[Int] {
  def plus(a: Int, b: Int): Int = a + b
  def zero(): Int = 0
}
def sum[T: Numeric](xs: List[T]): T { ... }
```

`trait` / `instance` with dictionary passing for constrained generics.

### Do Notation for Monadic Composition

Onion supports Haskell-style do notation for composing monadic operations (Option, Result, Future, etc.):

```scala onion
// Async computation with do notation
val result: Future[Int] = do[Future] {
  x <- Future::async { fetchUser() }
  y <- Future::async { fetchData(x) }
  yield x + y
}

// Option chaining
val user: Option[String] = do[Option] {
  id <- lookupId("alice")
  profile <- loadProfile(id)
  yield profile.name
}
```

### Trailing Lambda Syntax

Methods accepting a function as the last parameter can use trailing lambda syntax:

```scala onion
// Traditional call
list.map((x: Int) -> x * 2)

// With trailing lambda
list.map { x -> x * 2 }

// Multiple arguments + trailing lambda
list.fold(0) { acc, x ->
  acc + x
}

// No parameters: just the body; works on static calls too
val answer: Future[Int] = Future::async { compute() }
```

### Asynchronous Programming with Future

Built-in `Future[T]` type for async operations:

```scala onion
val future: Future[String] = Future::async {
  Http::get("https://api.example.com/data")
}

future.map { data -> parseJson(data) }
      .onSuccess { result -> println(result) }
      .onFailure { error -> println("Error: " + error) }
```

### Shape-First Scripting

Onion collapses the boilerplate layers a script usually needs. Scheme-prefixed
raw literals turn a shape into a value; `prefix"raw"` desugars to `prefix("raw")`
for **any** identifier, so `re`/`file`/`http` are built in and you can define your
own prefix just by defining a function of that name:

```scala onion
val p    = re"\d+-\d+"                          // compiled Pattern (raw: no \\ escaping)
val rows = file"data.csv".csvRows()             // read + RFC 4180 parse, header-mapped
def sql(q: String): String = "[SQL] " + q      // a user-defined prefix...
sql"SELECT * FROM t"                            // ...used as sql("SELECT * FROM t")
```

A record can derive a typed parser straight from a regex shape, and the pipeline
operator `|>` threads a value through functions:

```scala onion
record Hit(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

Hit::parseAll(file"access.log".text())          // List[Hit], bad lines skipped
  .filter { h -> h.status() >= 500 }
  .groupBy { h -> h.path() }
  |> println
```

A top-level `main` with typed parameters derives its whole command-line interface
(required params are positional, defaulted params become `--flags`, usage is
generated on error):

```scala onion
def main(name: String, count: Int = 3, loud: Boolean = false): void { ... }
// $ onion greet.on world --count 5 --loud
```

## Package classes with onionjar

Run `./build.on dist` and add the resulting distribution's `bin` directory to
your PATH. The launcher in this checkout also finds `target/standalone/dist/onion.jar`.

```sh
onionjar --create --file app.jar --main-class app.Main -C classes .
onionjar tf app.jar
onionjar uf app.jar -C resources config.txt
onionjar xf app.jar config.txt
```

The [Onion implementation](src/main/onion/onion/tools/OnionJar.on) handles ordinary
archive creation, listing, updates and extraction, including fixed dates, manifest
updates, argument files and reading or writing archives through pipes.
The build packages itself with only the `java.base` module. For extended operations (including module
descriptors, multi-release validation and help) and some errors,
`onionjar` runs the installed JDK's `jdk.jartool` module in a separate JVM.
Use a full OpenJDK-compatible JDK for those commands. No `jar` executable is needed
on PATH. Native extraction refuses symlinks and overwriting the input archive.

[Compatibility tests](src/test/onion/tests/OnionJar_test.on) use the running
JDK's `bin/jar` as the reference. They compare exit status and both output streams,
and compare fixed-date archives byte for byte.

## Architecture

Onion is self-hosting. Its compiler, runtime library, command-line tools,
build and tests are written in Onion. It compiles to JVM bytecode, so a JDK is all it needs.

```text
Parsing -> Rewriting -> Typing -> Tail call optimization
        -> Mutual recursion optimization -> ASM bytecode generation -> Contract checks
```

- [OnionCompiler](src/main/onion-late/onion/compiler/OnionCompiler.on) delegates execution and timing to [PipelineRunner](src/main/onion-late/onion/compiler/pipeline/PipelineRunner.on).
- [TypingRun](src/main/onion-late/onion/compiler/typing/TypingRun.on) processes declarations, members and bodies across all source files before checking duplicates, effects and contracts.

### Build from source

You need only a JDK (17 or later). [`build.on`](build.on) is an Onion script, run by a
[seed compiler](bootstrap/seed/README.md) from this repository. On Windows, write
`java -jar bootstrap/seed/onion-seed.jar build.on <task>`.

- `./build.on dist` builds `target/standalone/onion-dist.zip`. The first run downloads the dependencies pinned in `project/dependencies.lock`. Use `--offline` once cached.
- `./build.on assembly` creates a self-contained `target/standalone/onion-assembly.jar`. Run it with `java -jar target/standalone/onion-assembly.jar --help`.
- `./build.on test` runs everything: the repository's scripts, the core suites and the LLM battery against a local fake service. No API key is needed.
- `./build.on test-onion` runs only the [core suites](src/test/onion/tests), written with the built-in [FunSuite](docs/tools/project-cli.md#named-tests-in-onion).
- `./build.on test-llm` tests the LLM battery alone and writes `target/standalone/onion-llm.jar`.
- `./build.on test-bootstrap` checks that the new compiler reproduces the class files for both [Onion source trees](src/main/onion/README.md) byte for byte.
- `./build.on maven` builds and verifies binaries, source archives, API pages and POMs for both Maven modules under `target/standalone/maven`. The default version is `0.0.0-local`. This command does not sign or upload files.

## Tools

### onionc

#### Usage

```txt
onionc [options] source files...
```

####  Available options:

* -classpath <classpath> Set classpath of source files in compilation.
* -encoding <encoding> Set encoding of source files.
* -d <output directory> Set output directory of results.
* -maxErrorReport <error count> Set the maximum number of compilation errors reported.
* --dump-ast Print parsed AST to stderr.
* --dump-typed-ast Print typed AST summary to stderr.
* --profile-compile Emit a phase-by-phase compile profile.
* --profile-format <text|json> Set compile profile format.
* --profile-output <target> Write the profile to stderr, stdout, or a file.
* --warn <off|on|error> Set warning level.
* --Wno <codes> Suppress warnings (e.g., W0001,unused-parameter).

`onionc` compiles source files into class files in the directorys corresponding to module names
of source files rooted by "-d" option.  If "-d" is not specified, the value of "-d" is specified as the current directory.

For example, if source files which module name is "org.onion_lang" is compiled, class files are generated under:

* Unix-like OS : org/onion_lang
* Windows: org\onion_lang

### onion

#### Usage

```
    onion [options] source files... [command line arguments]
```

#### Available options
* -classpath <classpath> classpath of source files in compilation.
* -encoding <encoding> encoding of source files.
* -maxErrorReport <error count> the maximum number of compilation errors reported.
* --dump-ast Print parsed AST to stderr.
* --dump-typed-ast Print typed AST summary to stderr.
* --profile-compile Emit a phase-by-phase compile profile.
* --profile-format <text|json> Set compile profile format.
* --profile-output <target> Write the profile to stderr, stdout, or a file.
* --warn <off|on|error> Set warning level.
* --Wno <codes> Suppress warnings (e.g., W0001,unused-parameter).

### Project CLI

`onion new <name>` scaffolds a convention-over-configuration project with a
manifest, `src/`, and `tests/`; `onion build`, `onion run [-- args...]`,
`onion test`, `onion package` (one jar for `java -jar`), and `onion clean` then work from the project root or any
nested directory. See the
[Project CLI guide](https://onion-lang.org/tools/project-cli/) for the full
manifest, layout, cache, and test conventions.

### REPL

Use `onion repl` or `onion-repl` to start the interactive REPL. The promoted REPL supports multi-line input, persistent `resN` bindings, `:load`, `:time`, `:classpath`, `:type`, `:typed`, `:ast`, and `:bytecode`.

`onion` compiles source files into in-memory class files and execute them.  The entry point is:

1. A main method if there is an explicit class definition and it have the main method.
2. The main method of the class on the top.
3. Otherwise, the first top-level declaration or expression.

## Limitations

* The compiler enforces a no-crash / no-miscompile bar (mutation fuzzer, crash-reproducer corpus, codegen-correctness tests); if you find a crash or miscompilation, please file a minimal repro.
* Generics are erasure-based: no reified type info, and type arguments are invariant (no variance or wildcards).
* Tail-call optimization covers direct and mutual self-recursion (not general continuation-passing style).
* Diagnostics are still improving; some errors may be reported later in the pipeline than ideal.

## Contributing

[CONTRIBUTING.md](CONTRIBUTING.md) says how to report a bug, build Onion and open a pull request.
Report a security problem privately, as [SECURITY.md](SECURITY.md) describes.
