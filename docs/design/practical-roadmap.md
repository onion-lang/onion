# Roadmap: a language for daily work

Started 2026-12-22. This page lists what still stands between Onion and everyday use, in the
order it is being done. Each item names the evidence behind it.

It complements the [evolution loop](https://github.com/onion-lang/onion/issues/3525), which finds
small frictions one script at a time. This page covers the gaps a single script does not show.

## Where Onion stands

Measured on 2026-12-22 on a 4-core machine with JDK 21, at `3eb7471`.

| Question | Result | Verdict |
|---|---|---|
| How long does a small script take to start? | 0.35 s; 0.14 s with `ONION_DAEMON=1` | Good |
| How long does a 300-file, 38,000-line project take to build? | 6 to 9 s in full, 0.5 s when nothing changed | Good |
| Is the generated code as fast as Java? | Recursion, arrays and maps: close. A matrix product with `foreach` over ranges: 4 times slower | Item 1 |
| Can one write a web service on a database? | Yes, after four wrong guesses about the library | Item 2 |
| Does the editor help? | Diagnostics yes. It did not list a type's members, find references or see other files | Item 3 |
| Can the result be handed to someone? | No. A project cannot produce a jar, and cannot use another project | Item 4 |

## The items

### 1. Code that compiles is fast and runs

- [x] `foreach i in a..b` counts in a local and boxes nothing. The matrix product went from 732 ms
      to 214 ms; Java takes 168 ms.
- [x] A bare call no longer reaches a private helper of the standard library, which compiled and
      then failed with `IllegalAccessError`.
- [x] `benchmarks/runtime/Idioms.on` compares natural code with hand-written loops, so a slowdown
      can be measured.

- [x] Everyday text and file work needs no Java class: `s[0]`, `foreach c in s`, `println()`,
      `Proc::run(list)`, `Files::createTempDir`, `Files::deleteDir`.
- [x] A method can be passed where a function is expected: `xs.map(Json::parse)`,
      `xs.map(String::trim)`.

### 2. A service on a database, without surprises

- [x] A row is read by column name in any case. H2 and Oracle report `ID` for `id`, so `row["id"]`
      was `null`.
- [x] `insert` returns the generated key.
- [x] A row becomes a record without writing the conversion by hand.
- [x] Requests handled in parallel can share a database: a connection pool.
- [x] `;` after a block (`if c { ... };`) is accepted, as in Java, Kotlin and JavaScript.
- [x] The service used for this survey is `dogfood/notes-service`, so CI keeps it working.

### 3. An editor that knows the program

- [x] Completion after `.` and `::` lists the members of the type.
- [x] Diagnostics see the whole project, including files that are not saved.
- [x] Go to definition and hover work across files.
- [x] Find references, then a rename that follows scopes and files.
- [x] A documented way to set a breakpoint and step through a program.

### 4. Programs that can be shipped and shared

- [x] `onion package` makes one runnable jar.
- [x] A project can depend on another project by path.
- [x] A project can depend on one in a git repository, by tag or commit.
- [x] `onion publish` puts a library on Maven Central.
- [x] `onion search` finds libraries in a public list.
- [x] `onion add group:artifact:version` edits `onion.toml`.
- [x] `onion test <name>` runs the matching tests only.
- [x] `onion init` adopts an existing directory.

### 5. A promise people can build on

- [ ] 1.0, when the evolution loop's exit criteria hold (RUNBOOK §5.4). The date is the loop's
      decision, and the release needs the owner's veto window.

## Second round

Planned 2026-12-22, from about twenty programs written the way a newcomer would write them: a log
report, a REST service, a ledger, a site generator, a crawler, a deployment script. Each item is a
place where one of them stopped.

| The program | Where it stopped |
|---|---|
| A ledger with typed errors | `return Result::err(new Insufficient(n))` was refused where the method returns `Result[Int, TxError]` |
| The same ledger, with money | `+` and `*` did not work on `BigDecimal` |
| A REST service | No `GET /todos/:id`, no image or file response, no download |
| A deployment script | A command could not be given its input, its environment or a time limit |
| A report over a large log | The whole file had to fit in memory |
| A site generator | A regex replacement could not be computed by a function; `s[1..3]` did not exist |
| Any service | No log with levels and times |
| Its tests | A failed multi-line comparison printed two blobs and a JVM trace |

### 6. Typed errors and money

- [x] `Result::err(new Insufficient(n))` fits a `Result[Int, TxError]`, and so does any generic
      call whose expected type names a supertype.
- [x] `+ - * / %` and unary `-` work on `BigDecimal` and `BigInteger`.
- [x] `s[1..3]` and `xs[1..<3]` take a part of a `String` or a `List`.
- [x] `val (key, value) = line.split("=", 2)` takes an array apart.

### 7. A web service without workarounds

- [x] Routes by method, with path parameters.
- [x] Binary requests and responses, downloads to a file.
- [x] Static files, a body size limit, cookies.

### 8. Scripts that run other programs and read large files

- [x] A command takes standard input, environment variables and a time limit.
- [x] A file is read line by line without loading it.
- [x] `Regex::replace` takes a function of the match.

### 9. Knowing what a program did

- [x] `Log`: levels, times and exceptions, set from the environment.
- [x] A failed test says which lines differ, and where, without the JVM's own frames.

### 10. Everyday loops and lookups

Found by a second set of programs: an inventory, an expression parser, a game of life, a CSV report.

- [x] `foreach (x, y) in points` takes records, lists and arrays apart, not only Map entries.
- [x] A recursive memo works: `memo.getOrPut(n) { fib(n - 1) + fib(n - 2) }`.
- [x] `c.isDigit()`, `c.toUpperCase()` on a `Char`.
- [x] `xs.zip(ys) { x, y -> ... }` keeps the types of both lists.
- [x] `synchronized lock { ... }` works at the top level of a script, and with a plain name as the lock.

### 11. Found on the way, still open

- [x] A standard library call that can return null says so in its type, such as `req.header("X")`
      on the server and `socket.readLine`. A breaking change.
- [x] A record from a compiled library keeps its default values and `copy(name = ...)`.

### 12. An app that many people use at once

Found by [`dogfood/sheet`](https://github.com/onion-lang/onion/tree/main/dogfood/sheet), a spreadsheet edited by many people at the same time.

- [x] A feed serves many rooms, and says who comes and goes.
- [x] The page learns that its connection broke, and gets it back after an error status.
- [x] `m[key] == x` does not throw when the key is absent, nor does `match m[key]`.
- [x] A JSON shape for "one of these": an enum with `case`s, as a TypeScript union.
- [x] A feed that does not use up a connection for each tab: it goes over a WebSocket. Before, the
      seventh tab of an app hung.
- [x] Query parameters with types, read and checked like a body.
- [x] The error for `xs.sort { a, b -> ... }`, Java's method that returns nothing, names `sortedBy`.
- [x] A null check of a local no longer changes the type of a field of the same name.

## Third round

Planned 2026-12-22: what a professional programmer expects around a language before using it at
work. The question for each item was "what would a team ask for in its first week?".

| The question | The answer before this round |
|---|---|
| Can my AI agent write it? | It guesses from Java and Scala, and nothing tells it the errors or the library |
| What do I run before a commit, or in CI? | `onion build`, which skips the tests and runs contract predicates |
| Which of my libraries are out of date? | Open each one's page on Maven Central |
| How do I change a table that holds data? | By hand; nothing records what was run |
| Which lines do my tests not reach? | No answer |
| How do I deploy, monitor and debug it? | Spread over five pages, or missing |

### 13. Checks for people, CI and agents

- [x] `onion check` finds the errors of a project, tests included, and runs nothing. It also
      writes JSON and GitHub annotations.
- [x] `onion explain E0066` says what a code means, offline.
- [x] `onion mcp`: an MCP server, so that an AI agent can check code, run it and look things up.
- [x] `onion debug`: the variables at an exception, a line or each line of a function, in one report
      and without stepping; also a tool of `onion mcp`.

### 14. Libraries over time

- [x] `onion outdated`, `onion update` and `onion remove`: see newer versions, take them, drop a library.
- [x] Schema migrations as in Rails: `db/migrate`, `onion generate migration`, `onion db:migrate`, `onion db:rollback`,
      with `db/schema.on` and `db/seeds.on` for a new database.

### 15. Tests and the editor

- [x] `onion test --coverage`: line coverage, as a page for people and a file for CI.
- [x] Quick fixes and inlay hints in the editor, a debugger configuration for VS Code.

### 16. Pages and automation for teams

- [x] Guides for Java, Kotlin and Python programmers; testing, databases, debugging, operation.
- [x] A GitHub Action that installs Onion.

## Fourth round

Started 2026-12-23: a program split into a library and an application, or tested from `tests/`,
keeps what the language offers in one file.

### 17. Compiled code keeps Onion's features

- [x] Defaults, named arguments, `copy` and inferred type arguments of compiled classes, records and functions.
- [x] Extension methods of a library, and of `src/` in a project's tests.
- [x] Type aliases, and bare enum constants in `match`.
- [x] Top-level values: set before another file reads them, and read by name from it.
- [x] `import { geo.* }` brings the top-level functions and values of a compiled library.
- [x] A class of one's own module or library comes before `onion.*`'s class of the same name.

## Fifth round: what a billing batch ran into

- [x] A function passed by its name: `xs.map(parse)`.
- [x] A trailing lambda after arguments left to their defaults: `retry(3) { ... }`.
- [x] Dependencies that only the tests use: `[test-dependencies]`, `onion add --test`.
- [x] `maxBy` and `minBy` of any ordered value, such as an amount or a date.

## Sixth round: what a long-running service ran into

- [x] A transaction with a result: `val id = db.transaction { t -> t.insert("...") }`.
- [x] Work that repeats, `Concurrent::every(60000L) { ... }`, and goes on after a failure.
- [x] Closing the database after the last request: `server.onStop { db.close() }`.
- [x] Settings from the environment, read into a record, with every missing one named at once.

## Seventh round: what a command-line tool ran into

- [x] An enum as a tool's parameter: `tool list(dir: String, order: Order = Order::SIZE)`.
- [x] A list plus a list of a subtype: `shapes + circles`.
- [x] When a file changed: `Files::lastModified(path)`, which a tool may call with `read`.
- [x] The call that performs an undeclared effect, however deep: `Scanner.files -> onion.Files::walk`.
- [x] A test file that never starts its suite: `onion test` names the line to add.

## Eighth round: what a data sync ran into

- [x] A lambda's list literal types the result: `xs.flatMap { x -> [x] }` is a `List[Int]`.
- [x] `added + removed`, two lists of cases, as a list of what both are.
- [x] `[new Added(a), new Removed(b)]` as a list of what both are.
- [x] `mapNotNull`, and `+` and `-` on sets and maps.
- [x] The exit code of a typed `main`: `def main(url: String): Int`.

## Ninth round: types that had to be written twice

- [x] A number inside a typed list, map or `Option`: `val xs: List[Double] = [1, 2.5]`.
- [x] Two arguments that share a type: `pick(new Circle(1), new Square(2))`.
- [x] `xs.fold([]) { acc, x -> acc + [x] }` without a declared type.
- [x] A fallback of another type: `circle ?: new Square(2)`, `option.getOrElse(new Square(2))`.

## Tenth round: a rule engine with classes of its own

- [x] `groupBy`, `sortedBy`, `maxBy` and the like on a range, a `Set` or an `Iterable` of one's own.
- [x] `new Lru(2, (k: String) -> k.length())` without its type arguments.
- [x] A field's type from its value: `val lock = new ReentrantLock()`.
- [x] A value inside a destructuring pattern: `case Bin("+", l, r)`.
- [x] A `match` that covers only some values of a component is an error, not a silent 0.

## Eleventh round: algorithms, a log report, a payment flow, a matrix, a small service

- [x] An empty literal beside a value: `m[key] ?: []`, and `[]` as one `case` or `catch`.
- [x] A range, a `Set` and an `Iterable` of one's own have what a `List` has: `reduce`, `take`, `zip`, `chunked`.
- [ ] `flatMap` with a function that returns an array: `lines.flatMap { l -> l.split(" ") }`.
- [x] A range as a pattern: `case 1..3 =>`.
- [x] An interface with several methods implemented on the spot: `new L { ... }`.
- [x] `zip` with a typed pair instead of `List[Object]`.
- [x] `find`, `first` and `last` on a list say in their type that they may give null.
- [x] A field that no constructor sets does not give a silent null.
- [x] Arithmetic as methods: `n.abs()`, `a.max(b)`, `2.pow(10)`, `d.round(2)`.
- [x] `Text::table(header, rows)` with numbers on the right; `date.format("yyyy-MM-dd")`.
- [x] `[["a", 1], ["b", null]]` is a list of lists, not a `List[Object]`.
- [x] `Yaml` reads and writes nested data: compose files, workflows, Kubernetes manifests.
- [x] `shape doc = yaml` reads lists and nested records, and a defect names its line.
- [x] `Xml` reads and writes XML.
- [x] A lambda takes its parameter types from the other lambdas of the call: `chain(3, (x) -> x + 1) { y -> y > 3 }`.
- [x] `Retry` tries again with growing waits; `Cache` keeps slow results, loaded once across threads.
- [x] `Crypt` encrypts with a key; `Hash::hmacSha256` signs; `Rand::token()` makes a secret.
- [x] `Toml` reads and writes TOML; `shape doc = toml` reads it into records.
- [x] A `json`, `yaml` or `toml` shape reads dates, money (`BigDecimal`), enums, `UUID` and `Map[String, T]`.
- [x] `Files::withTempDir`, `Files::replaceText` (all or nothing), `join` with a prefix and a suffix.
- [x] A null check holds for a `var` that a lambda declares and changes itself.
- [x] `case null =>` in a `match` on a `T?`.
- [x] `class Parser(private val src: String)`, and `def this { ... }` beside a primary constructor.
- [x] A record is a Java record: Jackson and other libraries read and write it.
- [x] `Event.Added` names a case of `enum Event`, and a bare `Closed` is answered with `new Closed()`.
- [x] A field that holds a function is called like a method: `parser.run(text)`.
- [x] `Files::watch("src") { changes -> .. }` runs when files change.
- [x] `xs.toMap { x -> new Pair(k, v) }` makes a map in one step.
- [x] An override of a Java method may return `T?`.
- [x] `Http::webSocket(url)` opens a WebSocket: `send`, `receive`, `eachText`.
- [x] `s[2..]` and `s[..2]`; `s.replaceAll(re"..") { m -> .. }`, `s.findAll(re"..")`, `s.map { c -> .. }`.
- [x] A regex inside a list or record pattern; `[a, b] match { .. }` covers two values at once.
- [x] `Csv::parseEach` keeps the good rows beside the bad ones; `timeout * 2` on a `Duration`.
- [x] No false W0015 for the parts of a `Pair`, a map entry or a parameter's elements.
- [x] `Url`: addresses by their parts; `Format::parseDuration("1h30m")`, also in a document's `Duration`.
- [x] `xs.filterIsInstance(Circle::class)`; `reversed`, `removeLast` and `addFirst` on Java 17 too.
- [x] `adder(1)(2)` and `steps[0](x)` call the function an expression gives.
- [x] `2.9.toInt()`; `m.maxBy { k, v -> v }`, `minBy`, `sumBy`, `sortedBy` on a map.
- [x] A comma after the last element of a list, a map, arguments or parameters.
- [x] A file with only imports or comments runs, and does nothing.
- [x] `user.toJson()` on a `derive!(Json)` record; `pairs.toMap()`, `scan`, `"abc".take(2)`.
- [x] Every Onion example in the documentation compiles, and a test keeps it so.
- [x] `case Bin("+" | "-", l, r) =>`: several values for one part of a record or list pattern.
- [x] After `if shape is Closeable`, `shape` is still a `Shape`; `tree is Node` keeps the type arguments.
- [x] A `T?` in a generic interface implemented for a number: `record User(id: Long?) conforms Entity[Long]`.
- [x] `case WEEKLY if n > 1 =>` on an enum constant; a `match` statement whose cases end in unlike branches.
- [x] `2.0 * v` through an `extension Double`; `val x: Object = if c { true } else { 1.5 }`.
- [x] A call settles the types of the calls and lambdas inside its arguments: `show(xs.fold([]) { ... })`,
  `chain(f, retrying(3), memo())`; `set + [3]`, `removeSurrounding`, `toLocalDate`.
- [x] No false W0015 for `foreach x in xs` over a `List[Int]` field or a record's list.
- [x] A runtime error names the right line for a top-level `var` and a field, and the top-level statement that began it.
- [x] A `Set[T]` in a record read from JSON, YAML or TOML; `m[k] ?: [].toSet`; `as` between a boxed number and `Char`.
- [x] `compose([(req, next) -> ..., log], req -> "ok")`: a list or map of lambdas beside a lambda; `handlers << { e -> ... }`.
- [x] `q.add(Option::none())` inside a generic class or function; `val m: Map[String, Int] = new TreeMap()`,
  also at the end of a lambda: `rooms.getOrPut(name) { new TreeMap() }`.
- [x] `case xs: List[_]`; text in a date format, `#{at:yyyyMMdd'T'HHmmss'Z'}`; a hint for `{ [a, b] -> ... }`.
- [x] `filters[name] ?: s -> s`: a lambda beside a function value needs no types, nor does `new Spec("a", i -> i > 0)` as an argument; `m.map { k, v -> ... }` on a `Map[Int, ?]`.
- [x] An error on a call with a lambda says which argument is wrong; a failed local `val` hides the outer one.
- [x] `events.fold(new Empty()) { s, e -> evolve(s, e) }` with a wider state; a default before a `T...`; `"\u{1F600}"`; `file"C:\users\x"`.
- [x] A null in a covered `match` throws; `is` narrows a `var`; `Option::of(s)` and `collect(Collectors::toList())` find their type; a function of the project before a default import.
- [x] `s.isNullOrBlank()` on a `String?`, which is a `String` past the check; `var state = State::IDLE` and `val pool = Executors::newFixedThreadPool(4)` as fields; hints for `a ??= b`, `Regex::compile` and lists beside arrays.
- [x] Hints for `xs.append(4)`, `runCatching { }`, `x: Int | String`, `enum A { X = 1 }` and a dozen more; `foreach i in xs.reversed()` without a false W0015.
- [x] `retry(3, load)` and `val f: () -> Int = load` for a function without parameters.
- [x] A `val path = "tasks.json"` beside `tool`s: the script is still a command-line program (W0045 where it is not).
- [x] `new L { def name() = "a" }`: the return type comes from `L`; W0046 for a server the program does not wait for.
- [x] `case Add(l, r) | Sub(l, r) =>`: alternatives that bind the same names.
- [x] `f.andThen(g)`, `xs.join(", ") { x -> ... }`, `val n: Int? = f { null }`, extension blocks for several function types.
- [x] `extension String { def shout(): String = toUpperCase() + "!" }`: the receiver's members without `this.`.
- [x] `val r: Result[Int, String] = xs.fold(Result::ok(0)) { ... }` and `val b: Box[List[Int]]? = new Box([])`: the declared type fills what the arguments leave open.
- [x] `case v @ TVar(id) =>`: a name for the whole value beside the names of its parts.
- [x] `port?.let { p -> open(p) }`: a function called only when there is a value.
- [x] `override def area() = w * h`: a method takes its return type from the one it overrides or implements.
- [x] `new R(new TreeMap(), [])` for a `Set` is E0021, not a crash at run time; W0047 warns of `names + name`, which gives a text.
- [x] `Yaml::stringify` writes what PyYAML and other YAML 1.1 tools read back unchanged: `"no"`, `"0x1F"`, control characters.
- [x] `Collectors::toMap(Emp::name, Emp::pay, (a, b) -> a + b)`: Java's collectors take functions by their names.
- [x] `map.compute(k, (key, n) -> (n ?: 0) + 1)`: a lambda copes with the null that Java passes for a number.
- [x] `counts.sortedByDescending { word, n -> n }.take(3)`, `m - ["a"]`, `m.join("&") { k, v -> .. }` and more on a `Map`.
- [x] `Text::tableOf(people)` prints records, or the rows of `db.query(..)`, as a table.
- [x] `while true { .. at = next }`: a variable that every turn leaves non-null keeps what was checked before the loop.
- [x] `f()` calls the parameter `f` that holds a function, before a function of the file with that name.
- [x] `==` compares two `BigDecimal` values by value, so a balance of `0.00` is `BigDecimal::ZERO`.
- [x] `[1, 2.5]` is a `List[Double]`, and a `Result[Int, String]` beside a `Result[User, String]` a list of results; `if s?.isEmpty() ?: true { return }` settles that `s` is there; `val seen: Set[N] = [].toSet`.
- [x] Java libraries called from scripts: Reactor's `subscribe { x -> .. }`, jOOQ's `transaction { c -> .. }`, JDBI's `withHandle { h -> .. }`, chained assertions of AssertJ, Logback beside the slf4j of Onion's tools; a busy repository is named.
- [x] `t(List[E])` is called before `t[T](T)`, as in Java (breaking).
- [x] A lambda goes to a `Supplier` parameter before an `Object` one, as in Java (breaking), and to a method whose `T...` is left out: Spring's `registerBean`.
- [x] Java's own forms work as written: `ArrayList::new`, `String[]::new`, `String[]::class`, `L.super.m()`, `java.lang.Double`, `transient`, `toCollection(TreeSet::new)`; `match` covers a Java enum whose constants have bodies; `o.name = "a"` calls `setName` beside a private field.
- [x] Java callers may leave out default arguments: a class file has an overload for each trailing default.
- [x] A project may mix `.java` files under `src/` with Onion.

## Not planned

- **Incremental compilation.** A full build of 38,000 lines takes seconds. Revisit when a real
  project waits longer than ten.
- **A package registry of our own.** Git and Maven Central serve Onion libraries, and a list makes
  them easy to find.
- **A second backend.** The JVM is the platform.

## How an item gets done

An item is done when a program that needed it works without the workaround, a test holds it, and
both the English and the Japanese pages describe it. A new item needs the same kind of evidence as
the ones above: a program someone tried to write.
