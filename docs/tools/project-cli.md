# Project CLI (onion new/init/build/run/test/check/explain/search/add/remove/outdated/update/package/publish/clean)

The `onion` command also understands a small, convention-over-configuration
project workflow. It sits alongside the script runner and REPL: `new`, `init`,
`build`, `run`, `test`, `check`, `explain`, `mcp`, `search`, `add`, `remove`, `outdated`, `update`, `generate`, the `db:` commands, `package`, `publish`, and `clean` are reserved only when they are the exact
first argument, so every existing `onion [options] file.on [args...]` and
`onion repl` invocation keeps working unchanged.

## Quick Start

```bash
onion new hello
cd hello
onion run
onion test
```

`onion new hello` creates:

```text
hello/
├── onion.toml
├── src/
│   └── main.on
└── tests/
    └── main_test.on
```

Generated output lives under `hello/target/`, which `onion clean` removes.
No Git repository is initialized and no existing path is ever overwritten.

The generated manifest:

```toml
[package]
name = "hello"
version = "0.1.0"
```

The generated program:

```onion
def main(): void {
  println("Hello, hello!")
}
```

The generated test:

```onion
import { onion.test.FunSuite }

class MainSuite extends FunSuite {
public:
  def this {
    test("addition") {
      assertEquals(2 + 2, 4)
    }
  }
}

new MainSuite().run()
```

## Commands

```text
onion help [<command>]
onion new [--web] <name>
onion init [--web] [<name>]
onion build [--verbose]
onion run [--verbose] [-- <arguments...>]
onion test [--verbose] [--coverage] [--report-xml <path>] [<name>...]
onion check [--format text|json|github] [--deny-warnings] [<path>...]
onion debug [--at <place>] [--trace <function>] [...] <source.on> | run | test
onion explain <code>
onion mcp [--read-only]
onion search [<word>...]
onion add [--test] <group:artifact[:version]>
onion add --path <dir>
onion add --git <url> [--tag <tag> | --rev <commit>]
onion remove <name>...
onion outdated
onion update [--major] [<name>...]
onion generate migration <Name> [<column>:<type>...]
onion generate seeds
onion db:migrate [--to <version>] [--no-dump] [--database <url>]
onion db:rollback [--steps <n>] [--no-dump] [--database <url>]
onion db:migrate:redo [--steps <n>] [--no-dump] [--database <url>]
onion db:migrate:status [--database <url>]
onion db:schema:load [--database <url>]
onion db:schema:dump [--database <url>]
onion db:seed [--database <url>]
onion db:setup [--database <url>]
onion package [--native] [-o <file>]
onion publish [--dry-run | --release]
onion clean
onion doc [-d <dir>] [<source.on>...]
onion fmt [--check] [<path>...]
onion migrate [--check] [-classpath <path>] <path>...
```

### `onion help`

`onion help` lists every command with one line on each. `onion help <command>`, or
`onion <command> --help`, shows how it is written and what its options mean:

```text
$ onion help package
Write one jar that runs with java -jar, or one native program.

Usage:
  onion package [--native] [-o <file>]

Options:
  --native             Write a program that needs no Java and starts in milliseconds (needs GraalVM)
  -o <file>            Where to write it
```

A mistyped command gets a suggestion, and exits with `2`:

```text
$ onion buidl
error: `buidl` is neither an onion command nor a file.
Did you mean `onion build`?
`onion help` lists the commands.
```

What follows `--` belongs to the program: `onion run -- --help` shows the program's own help.

### `onion init`

Makes the current directory a project:

```text
$ cd notes
$ onion init
Created /home/me/notes/src/main.on
Created /home/me/notes/tests/main_test.on
Created /home/me/notes/onion.toml
```

- **The name** is the directory's, with other characters turned into `-`. `onion init <name>`
  sets it.
- **Nothing that exists is changed.** `src/main.on` is written only when `src/` has no `.on`
  file, and `tests/main_test.on` only when `tests/` has no test.
- **`.on` files outside `src/`** are listed, not moved. Move the ones that belong to the project.

### `onion new --web`

Makes a web app instead: a typed JSON API, a page that uses it, and a test. See
[Web Apps](../guide/web-apps.md).

- `onion init --web` makes it in the current directory.
- It refuses, writing nothing, when `src/`, `tests/` or `web/` exists.

### When `onion run` fails

An exception nobody caught is reported with its file, its line and the calls that led there. The
exit code is `1`:

```text
$ onion run
src/ink.on:2: error: IllegalArgumentException: negative count: ink
  2 |   if n < 0 { throw new IllegalArgumentException("negative count: " + name) }
  called from src/main.on:2 (main)
  (onion run --verbose shows the full JVM trace)
```

`--verbose` adds Java's stack trace.

### `onion test <name>...`

Runs only the tests whose name contains one of the given texts:

```text
$ onion test "adds two"
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
```

- **What is searched** is the name `onion test` prints: `<file> / <suite> / <test>`. Upper and
  lower case differ.
- **A file's path** runs the whole file: `onion test math_test`.
- **Files without a suite** run only when their path matches.
- **No match is an error**, with exit code `1`, so a misspelled name does not look like success.
- Every test file is still compiled. One that fails to compile is only noted, unless its path
  matches.
- A file that declares a suite is started to find its tests, so its own top-level code runs.

### `onion test --report-xml`

Writes the run as JUnit XML, which is what CI reads to annotate a build with the tests that
failed rather than only that something did:

```bash
onion test --report-xml target/test-reports/junit.xml
```

The summary line and the exit code are unchanged. A report that cannot be written is an
error in its own right — it does not silently turn a failing run into a passing one, and it
does not hide a genuine test failure behind an I/O problem.

### `onion test --coverage`

Shows which lines of `src/` the tests ran:

```text
$ onion test --coverage
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
Line coverage: 83.3% (35 of 42 lines)
Wrote /home/me/calc/target/coverage/index.html and /home/me/calc/target/coverage/cobertura.xml
```

| File | For |
|---|---|
| `target/coverage/index.html` | People: the share of each file, and its source with the lines that ran and the ones that did not |
| `target/coverage/cobertura.xml` | CI: the Cobertura format, which GitLab, Jenkins, Azure DevOps and Codecov read |

- **Only lines with code count.** A blank line, a comment or a closing brace is neither.
- **A line counts as run when any of its code ran.** `if a { b() } else { c() }` on one line does
  not say which branch ran.
- **With test names** the report covers those tests only. Each run replaces the report.
- **Not measured:** the tests themselves, dependencies, field initializers, and programs that a
  test starts as another process.
- The exit code still says only whether the tests passed.

### `onion check`

Finds the errors and warnings without running anything:

```text
$ onion check
src/main.on:3:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  3 | val x: Int = "s"
    |              ~~~
Checked 12 file(s): 1 error(s), 0 warning(s)
```

- **In a project** it checks every file under `src/` and `tests/`. `onion build` does not compile
  the tests.
- **With paths** it checks those scripts and directories. A file of a project is checked with its
  whole project, a script on its own.
- **Your code does not run,** and nothing is written into the project. Contract predicates that a
  build evaluates are not evaluated either: `onion build` can still report `E0113`. Other Onion
  projects it depends on by path or git are the exception: they are built first, as in a build.
- **The exit code** is `1` when there is an error. `--deny-warnings` makes it `1` for a warning too.
- **`--hook`** is for a coding agent, after an edit: [Onion with an AI Agent](ai-agents.md#checking-from-another-agent).

| `--format` | For |
|---|---|
| `text` | People. The default |
| `json` | Programs: `diagnostics` holds the file, position, severity, code and message of each |
| `github` | GitHub Actions, which shows each message on its line of the pull request |

### `onion debug`

Runs the project (`onion debug run`), its tests (`onion debug test <name>`) or a script, and reports
the variables at exceptions, lines and functions.
See [Debugging](../guide/debugging.md#see-the-variables-without-stepping).

### `onion explain`

Says what an error or warning code means, from the documentation of the installed version:

```text
$ onion explain E0066
`E0066` — Raw generic type not allowed

A generic type was used without type arguments. ...
```

It needs no network. In a Japanese locale the text is Japanese.

### `onion mcp`

Starts a Model Context Protocol server, so that an AI agent can check and run Onion code and look
things up. See [Onion with an AI Agent](ai-agents.md).

### `onion search`

Finds Onion libraries in a public list, and prints the command that adds each one:

```text
$ onion search claude
onion-llm - Calls Claude and reads the answer back as a typed record
  https://github.com/onion-lang/onion
  onion add org.onion-lang:onion-llm
```

- **Every word must match** the name, the description or the address. Upper and lower case are the
  same. Without a word, the whole list is printed.
- **Only Onion libraries are listed.** For Java ones, search
  [central.sonatype.com](https://central.sonatype.com).
- **To add your library**, open a pull request that adds a few lines to
  [libraries.toml](https://github.com/onion-lang/onion/blob/main/libraries.toml). It must be on
  Maven Central, or in a git repository with a version tag. Being listed is not a review of the code.

### `onion add`

Adds a dependency to `onion.toml`:

```text
$ onion add com.google.code.gson:gson
Resolving com.google.code.gson:gson:2.15.0
Added "com.google.code.gson:gson" = "2.15.0"
$ onion add --path ../greeter
Added greeter = { path = "../greeter" }
```

- **Without a version** it takes the newest one that is not a pre-release, from the project's
  repositories and then Maven Central. `group:artifact:version` names one.
- **It checks first.** A library that cannot be resolved changes nothing.
- **A library already there** gets the new version, in place.
- **`--test`** adds it [for the tests only](#test-dependencies).
- **`--path <dir>`** adds [another Onion project](#another-project-by-path) under its own name.
- **`--git <url>`** adds [an Onion project in a git repository](#a-project-from-git) under its own
  name. It takes the newest version tag, such as `v1.2.0`; `--tag` and `--rev` name one.
- **The rest of the file stays as it is**, comments included.

`onion.lock` is brought up to date by the next `build`, `run` or `test`.

### `onion outdated`, `onion update`

`outdated` lists the dependencies that have a newer version. `update` takes the ones that should
not break your code:

```text
$ onion outdated
Library                    Now       Compatible  Newest
com.google.code.gson:gson  2.10.1    2.15.0      2.15.0
com.google.guava:guava     31.1-jre  -           33.8.0-jre
$ onion update
Changed com.google.code.gson:gson from 2.10.1 to 2.15.0
com.google.guava:guava 33.8.0-jre may break your code. To take it: onion update --major com.google.guava:guava
```

- **Compatible** means the same first number: 2.10 to 2.15. Before 1.0 it means the same first
  two: 0.4.1 to 0.4.9. This is a convention; a library may not keep to it, so run your tests.
- **`--major`** takes the newest version whatever its number.
- **Names** limit the update: `onion update gson`. Write `group:artifact` when two libraries share
  the short name.
- **All or nothing.** If the new versions cannot be resolved together, `onion.toml` stays as it was.
- **A git dependency** moves to a newer version tag. One with `rev`, and one with `path`, is left alone.
- **Pre-releases are skipped**, unless you are on one. A variant stays itself: `-jre` never becomes
  `-android`.

### `onion remove`

Takes dependencies out of `onion.toml`:

```text
$ onion remove gson
Removed "com.google.code.gson:gson" = "2.15.0"
```

### `onion generate migration`, `onion db:`

Change the tables of a database step by step. The [database guide](../guide/database.md#change-the-schema)
shows how to use them, and the [reference](../reference/stdlib.md#schema-migrations) what a migration can say.

```text
$ onion generate migration AddEmailToUsers email:string:uniq
Created db/migrate/20261223093000_add_email_to_users.on
$ onion db:migrate --database jdbc:sqlite:app.db
```

- **The name says what to write.** `Create<Table>`, `Add<What>To<Table>` and `Remove<What>From<Table>` use the
  columns. Any other name gives an empty `change`.
- **A column** is `<name>:<type>`. `!` after the type forbids NULL. `:index` or `:uniq` at the end adds an index.
  The types are `string`, `text`, `integer`, `bigint`, `float`, `decimal`, `boolean`, `date`, `time`, `datetime`,
  `binary`, `json`, `uuid` and `references`.
- **The file's name** is the time in UTC and the class's name. A build fails when the class has another name.
- **The database** is `--database <url>`, or else `DATABASE_URL`. Both take a JDBC address,
  `postgres://user:password@host/name`, `mysql://...`, `mariadb://...` or `sqlite:<file>`. Its driver must be in
  `[dependencies]`.
- `db:migrate --to <version>` goes forward or back to a version. `--to 0` takes back everything.
- `db:rollback` and `db:migrate:redo` take `--steps <n>`.
- **`db/schema.on`** is written after each of these three when the tables changed. `--no-dump` leaves it alone, for
  a server that has no source tree. `db:schema:dump` writes it at any time.
- `db:schema:load` makes the tables of `db/schema.on` in an empty database. `db:seed` runs `db/seeds.on`, which
  `onion generate seeds` creates. `db:setup` does both.
- `--verbose` adds Java's stack trace to an error.

### `onion package`

Writes the project as one jar that runs with Java alone, version 17 or later. Onion does not
have to be installed there:

```text
$ onion package
Packaged /home/me/hello/target/hello-0.1.0.jar
$ java -jar target/hello-0.1.0.jar
Hello, hello!
```

- **The file** is `target/<name>-<version>.jar`. `-o <file.jar>` writes it somewhere else,
  relative to the current directory.
- **The jar holds** the project's classes, its resolved dependencies and Onion's runtime
  library. The compiler is left out.
- **It starts what `onion run` starts**, so the project needs exactly one
  [entrypoint](#entrypoint-convention). Arguments go straight to the program:
  `java -jar app.jar --help`.
- **The exit code** is `1` when `main` returns a nonzero number or throws. An uncaught
  exception prints Java's stack trace.
- **The same inputs give the same bytes.** Entries have a fixed time and order.

Dependency jars are merged into the one jar:

| In more than one jar | What happens |
|---|---|
| `META-INF/services/*` | The provider lists are joined |
| Any other file | The first one wins, in classpath order |
| A jar's signature, manifest or `module-info.class` | Left out |

#### A native program

`onion package --native` writes one executable file that needs no Java and starts in milliseconds:

```text
$ onion package --native
Building hello with native-image. This takes a minute or two.
Packaged /home/me/hello/target/hello
$ ./target/hello
Hello, hello!
```

It needs `native-image` from [GraalVM](https://www.graalvm.org/downloads/) for JDK 21 or later. Onion
looks in `GRAALVM_HOME`, then in `JAVA_HOME`, then on the `PATH`.

| | `onion package` | `onion package --native` |
|---|---|---|
| Runs on | Any system with Java 17 | The system and processor it was built on |
| Start | About 0.1 seconds or more | A few milliseconds |
| Long calculations | Faster: the JVM optimises while it runs | Often slower |
| Good for | Servers, data jobs | Command-line tools, small containers |

**A library that finds classes by name may fail at run time.** Many libraries bring the lists that
`native-image` needs. For one that does not, see
[its guide](https://www.graalvm.org/latest/reference-manual/native-image/metadata/). Onion's own
library, records and JSON need nothing.

### `onion publish`

Puts a library on Maven Central, where anyone can add it with `onion add group:name`. To share one
without an account, [a git repository](#a-project-from-git) is enough.

**Once:**

1. Sign in at [central.sonatype.com](https://central.sonatype.com) and verify a namespace. Signing
   in with GitHub gives you `io.github.<user>`.
2. Create a user token at [central.sonatype.com/usertoken](https://central.sonatype.com/usertoken).
   Set `CENTRAL_USERNAME` and `CENTRAL_PASSWORD` to its two halves.
3. Make a GPG key with `gpg --gen-key`, and send its public half to a key server:
   `gpg --keyserver keyserver.ubuntu.com --send-keys <key id>`. `gpg` asks for the passphrase;
   set `PGP_PASSPHRASE` where it cannot, as in CI.
4. Say what the library is, in `onion.toml`. Every key is required:

```toml
[publish]
group = "io.github.someone"
description = "Greets people"
license = "MIT"                      # an SPDX name; "MIT OR Apache-2.0" for a choice
repository = "https://github.com/someone/greeter"
developer = "Some One"
```

**For each version:**

```text
$ onion publish --dry-run
Checked io.github.someone:greeter:1.0.0. Nothing was signed or uploaded:
  target/publish/io/github/someone/greeter/1.0.0/greeter-1.0.0.jar
  ...
$ onion publish
Uploaded io.github.someone:greeter:1.0.0 as deployment 2f6c...
Maven Central accepted io.github.someone:greeter:1.0.0. Press Publish to release it, for good: https://central.sonatype.com/publishing/deployments
```

- **A release is permanent.** It can be neither changed nor deleted. So `onion publish` stops
  before the last step, and you press Publish on the page. `--release` does that too.
- **`--dry-run`** needs no account and no key. `target/publish` is then a Maven repository: name
  its `file:` URL in the [`[[repositories]]`](#repositories) of another project to try the library.
- **What is published:** the classes, a POM with the dependencies, the sources, and the pages
  `onion doc` makes. Users can call the library's top-level functions by name.
- **Every file needs a `module`.** Without one, a class could clash with another library's.
- **The project's own program is left out:** the file `onion run` starts. The library must not
  use it.
- **Dependencies must be published too.** `path` and `git` dependencies and snapshots are refused.

### `onion fmt`

Normalises spacing. With no arguments inside a project it formats everything under `src/`
and `tests/`:

```bash
onion fmt
```

A path may be a file or a directory, and a directory is walked for `.on` files, so it also
works outside a project:

```bash
onion fmt scripts/
```

`--check` writes nothing, lists the files that would change, and exits `1` if there are
any — the shape a CI step needs:

```bash
onion fmt --check
```

**What it changes is deliberately small**, and each boundary was measured rather than
guessed. It tightens the punctuation that binds to what it touches — `f(a , b)` to
`f(a, b)`, `"=" .rep(60)` to `"=".rep(60)`, `f(- 1)` to `f(-1)` — and adds a missing
newline at the end of a file. Everything else is reproduced byte for byte, tabs included.

It does **not** reindent. Onion's continuations are not bracketed: an expression body on
the line after `=`, a method chain led by `.filter`, an expression carried on by a trailing
`+`, a `from re"…"` clause under a record. Nothing lexical separates those from a
misindented line, so a formatter that computes indentation from brace depth reindents
correct code — measured against the sample programs, that design rewrote 36% of their
lines, almost all of it wrongly.

It does **not** move a line break. A line break can end a statement in Onion, so moving one
would be a semantic change rather than a cosmetic one.

It does **not** touch a bracket, in either direction, and the sample programs are why.
Closing `f( a )` up to `f(a)` reads like an improvement until you meet `new Employee( 1, …)`
sitting above `new Employee(10, …)`, where the space is a right-aligned ID column. Closing
`f (1)` up reads like an improvement until you meet an enum whose cases are padded so their
argument lists line up — with five spaces on one line and a single space on the next, so not
even "collapse a lone space" separates the typo from the intent. Across the 182 sample
programs those two rules fired dozens of times and every firing was damage.

The result is a small tool. Run over the whole sample corpus it changes four lines. That is
the honest size of the problem a formatter working from tokens alone can see here; the rest
needs a parser.

Before writing any file, the formatted text is re-lexed and compared token for token,
comments included, against the original. If they differ the file is left untouched and the
command reports it as a bug.

### `onion migrate`

Rewrites code written before a pre-1.0 breaking change so it compiles today. It edits the
files in place and prints each change:

```bash
onion migrate scripts/
```

```text
scripts/old.on:5:3: ret -> yield
Migrated 1 of 4 file(s)
```

- **Paths are required.** A file or a directory; a directory is walked for `.on` files.
- **`--check`** writes nothing, prints what would change, and exits `1` if anything would.
- **Only code changes.** Strings, comments and spacing stay byte for byte. Code inside a
  string's `#{...}` is code, so it is migrated too.
- **The compiler decides.** A file that compiles as written is never changed. A file that does
  not is rewritten only if every error in it is at a `ret` it would rewrite, and the rewritten
  file compiles.
- **It does not guess.** If neither version compiles, each place is printed with its line, and
  the file is left as it was. The summary counts it (`1 file(s) need a manual change`), and
  the exit code is `1`. The compiler's first error is printed too. Fix it, or the line by hand.
- **Files that use each other are fine.** Each file is also checked compiled together with
  every file you named. If it compiles that way as written (another file declares `ret`, say,
  in an `extension`), it is left alone. Name the files that make up one program:
  `onion migrate src/ tests/`.
  An error that is not at a `ret`, in any named file, decides nothing. Two unrelated scripts
  that both declare `class Helper` give one of them an `E0008`; then no file is rewritten,
  and each `ret` is reported. Migrate such scripts one at a time:
  `for f in scripts/*.on; do onion migrate "$f"; done`.
  A syntax error stops that compile before it can check anything. A file with a `ret` to
  decide then counts as needing a manual change, and the syntax error is printed. The
  exception is an old `ret [a, b]`, which does not parse today: that file is read with
  `yield`.
  A file that cannot be read (onion migrate reads UTF-8 only) is reported. It may declare
  a `ret`, so while one is left out no file is rewritten, and each `ret` is reported.
  A file named twice (`src` and `./src/Main.on`) is read once.
- **`-classpath <path>`** is where classes from outside the named files come from, such as a
  library's jar.

Rules so far:

| Rule | Before | After |
|---|---|---|
| A `do` block's final value | `ret a + b` | `yield a + b` |
| A record's `law` (removed in 0.151.0) | `law rt(p: Pt) { e }` | `public: static def rt(p: Pt): Boolean ensures result = e` |
| An `example`, in a record or at the top level | `example { e }` | `static def example1(): Boolean ensures result = e` (top level: `def`) |

A `ret` that starts the last clause of a `do` block may be the old keyword, or a name `ret`
declared elsewhere (an inherited method or field) followed by another clause. Only the
compiler can tell:

| The file | What `migrate` does |
|---|---|
| Compiles as written, alone or with the other named files | Leaves it, with a `note:`: `ret` is a name here |
| Does not compile, every error in the named files is at a `ret`, and it compiles with `yield` | Rewrites it to `yield` |
| Has another error, or does not compile with `yield` either | Reports it, with that error, and exits 1 |

A `ret` with another clause after it (`ret(a); yield a`) is always left alone, with a `note:`:
the old keyword was only legal last, so it is a call.

A `law` or `example` is rewritten the same way: only when the file does not compile as written
and does compile rewritten. A top-level `example { e }` also reads today as a call of a function
`example`, so a file where that call compiles is left alone. So is a top-level `example` in a
file with a `::*` import, which may bring in such a function; a `note:` says so. A false
predicate stays false: it is E0113 after the rewrite, so such a file is reported at that
clause's line, not rewritten.

See [Migrating to 1.0](../migration/pre-1.0.md) for each change.

### `onion doc`

Generates API documentation as HTML. With no arguments inside a project it documents the
production sources under `src/` into `target/doc`:

```bash
onion doc
```

`-d <dir>` writes somewhere else, and naming source files explicitly makes it work outside
a project entirely:

```bash
onion doc -d api src/main.on src/util.on
```

Doc comments (`/** … */`) on classes, interfaces, records, enums and methods are carried
across, not just the signatures.

`build`, `run`, `test`, `add`, `remove`, `outdated`, `update`, `generate`, the `db:` commands, `package`, `publish`, `doc`, `fmt`, and `clean` start at the current directory and walk
upward until they find `onion.toml`, so any of them also work from `src/`,
`tests/`, or another nested subdirectory of the project — there is no need to
`cd` back to the project root first.

Exit codes are stable across every project command:

- `0` — the command completed successfully.
- `1` — a project, manifest, build, test, or runtime failure.
- `2` — invalid command-line usage.

## Manifest

The manifest requires `[package]`, with exactly two required string keys: `name`
(matching `[A-Za-z][A-Za-z0-9_-]*`) and `version` (a valid
[SemVer 2.0](https://semver.org/spec/v2.0.0.html) version). Unknown keys or tables,
duplicate keys, malformed TOML, and invalid names or versions are all reported as errors,
with a line and column when the TOML parser can supply one. No source-root overrides,
entrypoint overrides, compiler flags, or scripts are accepted.

### `[dependencies]`

Maven coordinates, one per line, as `"group:artifact" = "version"`:

```toml
[package]
name = "report"
version = "0.1.0"

[dependencies]
"org.postgresql:postgresql" = "42.7.3"
"com.fasterxml.jackson.core:jackson-databind" = "2.17.0"
```

The key has to be quoted, because a Maven coordinate contains a colon. Versions are
exact — no ranges, no `latest`. The manifest rejects, naming the dependency and its
line, a Maven range (`[1.0,2.0)`, `(,1.0]`, or anything else with `[`, `]`, `(`, `)`
or `,`), a dynamic revision ending in `+` (`1.+`), and the moving aliases `LATEST`,
`RELEASE` and `latest.*` (`latest.release`, `latest.integration`). A `+` inside SemVer
build metadata (`1.0.0+build.5`) and a `-SNAPSHOT` version are accepted. A script's
`//> using dep` directive applies the same rule. Transitive dependencies are resolved and land on the
classpath for `build`, `run` and `test` alike, so a library you compile against is also
there when the program runs.

The **resolved** set — transitives included — is part of the build fingerprint, not just
the manifest text. A transitive moving underneath you invalidates the cache and forces a
recompile, rather than serving classes compiled against the old classpath as current.

A coordinate that cannot be resolved fails the build with Ivy's message, which names
the coordinate it could not find.

A single-file script declares the same thing with `//> using dep "group:artifact:version"`
lines at its top (see [Script Runner](script-runner.md)). A script
has no `onion.lock`, so its transitive versions are not pinned; when that matters, make it
a project.

### `[test-dependencies]`

Libraries that only the tests use, written as in `[dependencies]`:

```toml
[test-dependencies]
"com.h2database:h2" = "2.3.232"
```

`onion add --test com.h2database:h2` writes the entry for you.

- **`onion test` and `onion check`** use them for the files in `tests/`, and so does the editor.
- **`build`, `run`, `package` and `publish`** ignore them. They are not downloaded, not in the
  packaged jar, and not asked of the users of your library.
- **The program's versions win.** When both need a library, the tests run with the version that the
  program runs with. The first run prints a note when that is not the one you wrote.
- **`onion.lock` pins them** in a part of its own, `[test]`. A changed `[dependencies]` drops that
  part, so run `onion test` before you commit the file.
- A library in both tables is an error. So is a project by path or git: write it in
  `[dependencies]`.

### Another project by path

`[dependencies]` can also name another Onion project by its directory:

```toml
[dependencies]
greeter = { path = "../greeter" }
```

The key is the `name` in that project's `onion.toml`. The path is relative to this
project's `onion.toml`.

```onion
// greeter/src/greet.on
def shout(s: String): String = s.toUpperCase()

// app/src/main.on
println(shout("hello"))
```

- **What you can use:** its classes, and its top-level functions by name. The functions in its
  own program (the file `onion run` would start) are left out.
- **When it is built:** `build`, `run`, `test` and `package` build it first, as `onion build`
  in its directory would. A change there rebuilds this project too.
- **Its own dependencies come along**, both paths and Maven coordinates. This project's
  `onion.lock` records the Maven ones. When two projects ask for different versions of a
  library, the newer one is used.
- **Class names must differ.** A class in both projects is an error that names it. A file's
  top-level code counts as a class: `util.on` in both projects clashes as `utilMain`. Rename
  one, or start it with `module <name>`. Two `src/main.on` programs are fine, as long as
  nothing else uses the library's one.
- Projects that depend on each other in a circle are an error.

### A project from git

An Onion project in a git repository is a dependency too. Nobody has to publish it anywhere:

```toml
[dependencies]
greeter = { git = "https://github.com/someone/greeter", tag = "v1.0.0" }
```

```text
$ onion run
Fetching https://github.com/someone/greeter v1.0.0
Hello, app
```

It is used like [a project named by path](#another-project-by-path). To share a library this way,
push it with its `onion.toml` at the top of the repository, and tag the commit.

- **`tag` or `rev`:** give one. `rev` is a full commit, 40 hexadecimal digits. A branch is not
  accepted, because it moves.
- **The URL** is `https://`, `ssh://`, `git@host:path` or `file://`. Private repositories work with
  your own ssh keys and git credential helper. A password in the URL is refused.
- **`onion.lock` records the commit** of each tag. A tag that is moved later changes nothing until
  you delete `onion.lock`.
- **The `git` command must be installed.** It is asked only for a commit this machine does not have
  yet. The files are kept in Onion's cache directory, so `onion clean` does not fetch again.
- **Two libraries that ask for different versions** of a third one are an error. Add the one to use
  to your own `[dependencies]`; your entry wins. It can also be a `path`, to try a change of your own.
- A library may name other projects by path only inside its own repository. Git submodules are not
  fetched, and symbolic links are not followed.

### `[[repositories]]`

Extra Maven repositories, searched **before** Maven Central and in the order written:

```toml
[[repositories]]
url = "https://nexus.example.com/repository/maven-public"
```

Maven Central stays available; these are added to it rather than replacing it. Only
absolute `http`, `https` and `file` URLs are accepted — a relative or misspelled entry is
rejected here rather than surfacing later as a resolution failure blamed on a dependency.

This is an array of tables rather than a plain `repositories = [...]` array on purpose. A
bare key-value pair belongs to whatever table header precedes it, so written after
`[package]` it would quietly become `package.repositories`; a table header can go anywhere
in the file.

### Where libraries are kept

If the recorded classpath cannot be reused, Onion resolves the dependencies with
Apache Ivy. It searches the declared repositories in order, then Maven Central.
Downloaded artifacts are cached under `ivy/` in Onion's cache directory
(set with `-Donion.cache.dir` or `ONION_CACHE_DIR`), separately for each repository
order. Local file repositories supply jars in place.

### `onion.lock`

A build writes `onion.lock` next to `onion.toml`, and later builds resolve from it.
**Commit it.**

`[dependencies]` names direct dependencies at a version each, which is not enough to
reproduce a build: a transitive dependency's version is chosen at resolution time, so two
builds of a byte-identical `onion.toml` can compile against different jars the moment a
transitive publishes a release. That failure appears on one machine, cannot be reproduced on
another, and nothing in the project changed.

The lock records the whole transitive coordinate set, and a later build resolves
`[dependencies]` with every one of *those* versions forced, rather than re-deriving them. They
are forced onto the manifest's own graph, not resolved as a flat list of roots: flattening
takes a transitive out from under the POM that manages its version (`<dependencyManagement>`,
a parent BOM) and can pick a different one. The lock also records a SHA-256 for each
artifact, compared before anything is compiled. Different bytes for a version that was
already published stops the build:

```text
error: Resolved dependencies do not match onion.lock:
different bytes for the same file:
  postgresql-42.7.3.jar
    locked 8f3a...
    found  1c90...
A published version's bytes should never change. Check the repository, or delete onion.lock
to accept what it is serving now.
```

A different *set* of artifacts is a resolution difference rather than changed bytes, and the
error says so, listing the versions that moved instead of blaming the repository:

```text
error: Resolved dependencies do not match onion.lock:
not in the lock: lib-2.0.0.jar
missing: lib-1.0.0.jar
resolved versions differ from the lock:
  com.example:lib  locked 1.0.0  resolved 2.0.0
The artifacts resolved differently from the ones the lock records; no file's bytes changed.
Delete onion.lock to resolve again and record the new answer.
```

Once a build has resolved and verified a lock, it records the resulting classpath in
`target/.onion/dependency-classpath.json`, keyed by the lock's contents. The next
`build`/`run`/`test` with the same lock takes that classpath without asking Ivy at all,
provided every recorded jar still exists and its SHA-256 still matches the lock (a jar is
re-hashed when its size or modification time has changed). Anything else — a different lock,
a missing or changed jar, no record — falls back to resolving. The record holds absolute
paths into this machine's cache, which is why it lives under `target/` and is not committed;
`onion clean` removes it. The language server reads the same record, read-only.

Change a version in `onion.toml`, or add a repository, and the lock no longer describes what
you are asking for -- it is discarded and rewritten rather than enforced against a different
question. Reordering `[dependencies]` is not a change and does not discard it. `onion clean`
does not remove it: it is an input to the next build, not an output of this one.

For a [git dependency](#a-project-from-git) the lock holds the commit its tag stood for.

The lock pins versions and checks jar contents. Resolution may still access the
network when the recorded classpath cannot be reused.

## Source Layout

Production sources are every `.on` file under `src/`, and the database's:
`db/migrate/`, `db/schema.on` and `db/seeds.on`; tests are every
`_test.on` file under `tests/`. Both are discovered recursively, sorted by
their project-relative path, and never follow symbolic links. An empty
production source set is a build error; a missing or empty `tests/`
directory is a successful test run with a zero-test summary.

## Build Cache

`build` compiles once and caches the result under `target/`. A second `build`
(or the build that `run` and `test` perform first) reuses that output when a
SHA-256 fingerprint over the compiler's identity, the Java version, the exact
manifest bytes, and every source path and its bytes still matches:

```text
$ onion build
Built hello (1 classes)
$ onion build
Built hello (cached)
```

Any source addition, removal, rename, or content change invalidates the
cache and triggers a full rebuild.

The compiler's identity is its version plus a digest of the jar (or class
directory) it was loaded from, so a new compiler rebuilds the project even when
it reports the same version: an upgraded or locally rebuilt `onion.jar`, or a
changed compiler resource such as the effect table. New diagnostics and effect
checks then run on the next `build`, with no `onion clean` needed. Hashing the
jar is not repeated on every build: its digest is cached under the user cache
directory (`-Donion.cache.dir`, `$ONION_CACHE_DIR`, or the platform default),
keyed by the jar's path, size and modification time.

A failed rebuild never destroys the
previous successful `target/classes` or build-state file — the new output is
staged and only promoted after every artifact is written successfully.

## Entrypoint Convention

Because the compiler always emits a JVM `main` for every top-level source, a
class file alone can't tell a real entry point from a helper source. Project
builds instead look at the parsed source:

1. `src/main.on` is a candidate whenever it has at least one top-level
   statement (including a bare expression or variable declaration).
2. Any production source that declares a top-level function named `main` is
   a candidate.
3. Any production source that declares a top-level `tool`, and has neither a
   `main` nor a top-level statement, is a candidate. That is exactly when the
   compiler synthesizes the source's tool CLI `main`, the same one a script
   gets, so `run` dispatches through it: `--help`, `--contract` and `--plan`
   all work.
4. Every other compiler-generated `main` is ignored.

`run` requires exactly one candidate. Zero candidates fail with a hint to add
executable code to `src/main.on`, define a top-level `main`, or declare a
top-level `tool`; more than one candidate fails and lists every candidate's
source and location so the ambiguity can be resolved.

Arguments after `--` go to the program, so a tool project is driven like the
script it would otherwise be:

```text
$ onion run -- --help
usage: meeting-summary <notes> <out>
  ...
$ onion run -- samples/notes.md out.json --plan
plan: `summarize` would
  read    derived from notes = samples/notes.md
  write   derived from out = out.json
  ...
```

The usage line names the project's package (`[package].name`) where a script's
names its file.

## Testing

### Named tests in Onion

Save this as `tests/math_test.on` and run `onion test`. The standard library
includes `onion.test.FunSuite`. No external test framework is required.

```onion
import { onion.test.FunSuite }

class MathSuite extends FunSuite {
public:
  def this {
    test("adds two integers") {
      assertEquals(2 + 3, 5)
    }

    test("rejects invalid input") {
      val error = intercept(IllegalArgumentException::class) {
        throw new IllegalArgumentException("negative size")
      }
      assertEquals(error.getMessage(), "negative size")
    }
  }
}

new MathSuite().run()
```

The constructor registers cases. `run()` executes them in declaration order.
A failed assertion does not prevent the next case from running. Each case gets
its own result in the terminal and in `--report-xml`. The file shares a single
output capture, shown once on failure or with `--verbose`.

- `assert(condition)` accepts an optional message. `fail(message)` fails immediately.
- `assertEquals(actual, expected)` and `assertNotEquals(actual, expected)` compare values, including arrays.
- `intercept(ExceptionType::class) { ... }` returns the matching exception. A different exception or no exception fails the test.
- Override `beforeAll()`, `beforeEach()`, `afterEach()` or `afterAll()` for setup and cleanup. Cleanup runs even on failure.
- `evaluate()` returns individual outcomes without printing. Use `run()` for the CLI.
- Run a standalone file with `onion tests/math_test.on`. It throws the first failure after all cases have run.
- A failure shows its message and the line in your source. Pass `--stacktrace` to `onion` for the full JVM trace.

### File-based tests

`test` builds production sources once, then compiles and runs each discovered
test file in sorted order, sequentially:

```text
$ onion test
test tests/main_test.on / MainSuite / addition ... ok

1 tests, 1 passed, 0 failed
```

A test calls the project's classes and top-level functions by name:

```onion
// src/main.on
def twice(n: Int): Int = n * 2

// tests/main_test.on
Assert::equals(42, twice(21))
```

- A function the test file declares wins over the project's.
- When two project files declare a function that fits, the call is E0005.
- The project's top-level statements do not run in a test. A called function that
  reads a top-level `var` therefore finds `0`, `false` or `null`. So does one that reads a
  `val`, unless its value is a constant such as `val limit = 10`.
- A test does not see another test file's functions.

A test's own `stdout`/`stderr` are shown only when it fails, unless
`--verbose` is given. One test's compile failure, assertion failure, runtime
exception, or nonzero numeric result is reported against that test alone —
every remaining test still runs, and a project with no tests at all succeeds
with a `0 tests, 0 passed, 0 failed` summary.

A failed assertion or runtime exception is reported at the line that raised it
— for an `Assert::` call, the line of that call, in the test or in a project
source it reached — followed by that line:

```text
$ onion test
test tests/summary_test.on ... FAILED

1 tests, 0 passed, 1 failed
error: tests/summary_test.on:4: AssertionError: Expected true but was false
  4 | Assert::isTrue(words.size == 4)
```

`onion script.on` reports a failed assertion the same way.

## Clean

`clean` removes exactly the project's canonical `target/` directory:

```text
$ onion clean
Cleaned target
```

It requires a valid, located project first, succeeds (printing the same
message) whether `target/` exists or not, and refuses to touch a `target`
that is itself a symbolic link rather than following it.

## Script and REPL Compatibility

`new`, `init`, `build`, `run`, `test`, `search`, `add`, `remove`, `outdated`, `update`, `generate`, the `db:` commands, `package`, `publish`, and `clean` are reserved only as the exact
first argument. Anything else — including a file that happens to be named
`build.on`, or `--` prefixed options — is passed through unchanged to the
existing script runner, and `onion repl [options...]` still starts the
interactive shell.

## Deferred

The following are intentionally out of scope for this first version, to keep
`onion.toml` from becoming another large build language before real usage
justifies it: offline resolution, multiple modules
or workspaces, configurable source/test/output/entrypoint paths, incremental
(per-file) or parallel compilation, a project watch mode, test annotations or
a new test framework, linter integration, lifecycle
hooks or manifest scripts, and terminal color.

## Next Steps

- [Script Runner (onion)](script-runner.md) - Run a single Onion file directly
- [Compiler (onionc)](compiler.md) - Compile to class files
- [REPL Shell](repl.md) - Interactive programming
