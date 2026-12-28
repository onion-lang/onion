# Project CLI

The `onion` command creates, builds, runs, tests and shares projects. A project is a directory with
an `onion.toml`, its sources in `src/` and its tests in `tests/`. There is nothing else to set up.

A single file needs no project: `onion file.on` [runs it](script-runner.md).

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
onion test [--verbose] [--coverage] [--update-snapshots] [--report-xml <path>] [<name>...]
onion check [--format text|json|github] [--deny-warnings] [<path>...]
onion audit [--with <agent>] [--model <name>] [--author <agent>] [--rounds <n>] [--answer <file>] <source.on>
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

Writes the results as JUnit XML, so that CI can show which tests failed:

```bash
onion test --report-xml target/test-reports/junit.xml
```

The summary and the exit code stay the same. A report that cannot be written is an error of its own.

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

### `onion audit`

Shows the contracts of a file to another AI model, which looks for a wrong implementation that they allow.
See [Let another AI look for holes](../guide/contracts.md#let-another-ai-look-for-holes).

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

Indents the code and tidies its spacing. In a project it formats everything under `src/` and `tests/`:

```bash
onion fmt
```

With paths it formats those files and directories, also outside a project:

```bash
onion fmt scripts/
```

`--check` writes nothing, lists the files that would change, and exits with `1` if there are any. Use it in CI:

```bash
onion fmt --check
```

```onion
def main(args: String[]): void {
val total=args.length+1
    if total>1 {
  println("many")
      } else { println("one") }
}
```

becomes

```onion
def main(args: String[]): void {
  val total = args.length + 1
  if total > 1 {
    println("many")
  } else { println("one") }
}
```

The rules:

| What | How |
|---|---|
| A block | Two spaces further in than the line it belongs to |
| `public:`, `private:` | At the level of the `class` |
| `case` | Two spaces further in than `match`; what it does, two more |
| `else`, `catch`, `finally` | Under their `if` or `try` |
| A line that goes on with the one above (`.map`, an argument, a value after `=`) | Keeps its distance from it |
| A comment on its own line | Stands with the code below it |
| A tab at the start of a line | Becomes spaces |
| Operators, commas, braces | `a+b` becomes `a + b`, `f(a ,b)` becomes `f(a, b)`, `{x}` becomes `{ x }` |
| A minus sign | `f(- 1)` becomes `f(-1)` |
| A missing newline at the end of the file | Added |

It leaves these alone:

- **Line breaks.** A line break can end a statement, so moving one could change the program.
- **Several spaces in a row, and spaces inside `( )`.** They often line up columns.
- **The indentation of a file with a syntax error.** Fix the error first; `onion check` shows it.

Before it writes a file, it checks that the new text has the same tokens and comments as the old one.
If not, the file stays as it was and the command reports a bug.

### `onion migrate`

Rewrites code that an older Onion took, so that it compiles today. It changes the files in place and
prints each change:

```bash
onion migrate scripts/
```

```text
scripts/old.on:5:3: ret -> yield
Migrated 1 of 4 file(s)
```

| What | Before | After |
|---|---|---|
| Pattern matching | `select n { case 1, 2: a() else: b() }` | `n match { case 1 \| 2 => a() case _ => b() }` |
| The object itself | `self` | `this` |
| A function type | `Function1[Int, Int]` | `Int -> Int` |
| A `do` block's final value | `ret a + b` | `yield a + b` |
| A random integer | `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)` |
| A record's `law` | `law rt(p: Pt) { e }` | `public: static def rt(p: Pt): Boolean ensures result = e` |
| An `example` | `example { e }` | `static def example1(): Boolean ensures result = e` |

- **Name the files of one program together:** `onion migrate src/ tests/`. Migrate unrelated scripts
  one at a time. A directory is searched for `.on` files.
- **`--check`** writes nothing, prints what would change, and exits with `1` if anything would.
- **Only code changes.** Strings, comments and spacing stay as they are. Code inside a string's `#{...}`
  is changed too.
- **The compiler decides.** Where an old word such as `ret` or `self` may be a name of yours, the file is
  changed only if it does not compile as written and does compile afterwards.
- **It does not guess.** What it cannot decide is printed with its line and the compiler's error, and the
  file stays as it was. The exit code is then `1`. Fix that error, or change the line by hand.
- **`-classpath <path>`** names the classes that come from elsewhere, such as a library's jar.

[Migrating to 1.0](../migration/pre-1.0.md) explains every change, including those with no automatic rewrite.

### `onion doc`

Writes API documentation as HTML. In a project it documents `src/` into `target/doc`:

```bash
onion doc
```

`-d <dir>` writes somewhere else. With source files it also works outside a project:

```bash
onion doc -d api src/main.on src/util.on
```

The pages show the comments `/** … */` on classes, interfaces, records, enums and methods.

### Where commands work, and exit codes

The project commands look for `onion.toml` in the current directory and then in each one above it. So they
also work from `src/` or any other directory of the project.

| Exit code | Meaning |
|---|---|
| `0` | It worked |
| `1` | The project, the manifest, the build, a test or the program failed |
| `2` | The command line is wrong |

## Manifest

`onion.toml` needs `[package]` with two keys:

- `name`: a letter, then letters, digits, `_` and `-`.
- `version`: a [SemVer 2.0](https://semver.org/spec/v2.0.0.html) version, such as `0.1.0`.

A key or table that Onion does not know is an error, so a misspelled one does not go unnoticed.

### `[dependencies]`

Libraries from Maven, one per line, as `"group:artifact" = "version"`:

```toml
[package]
name = "report"
version = "0.1.0"

[dependencies]
"org.postgresql:postgresql" = "42.7.3"
"com.fasterxml.jackson.core:jackson-databind" = "2.17.0"
```

- **Quote the name,** because it contains a colon.
- **Versions are exact.** A range (`[1.0,2.0)`), `1.+`, `LATEST`, `RELEASE` and `latest.*` are errors.
  A `-SNAPSHOT` version is accepted.
- **The libraries that a library needs** come along, when compiling and when running.
- **A library that cannot be found** fails the build, with a message that names it.

A single script writes `//> using dep "group:artifact:version"` at its top instead: see
[Script Runner](script-runner.md).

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

More Maven repositories. They are searched in the order written, **before** Maven Central:

```toml
[[repositories]]
url = "https://nexus.example.com/repository/maven-public"
```

The URL is absolute and starts with `http`, `https` or `file`. Write one `[[repositories]]` for each.

### Where libraries are kept

Downloaded libraries are kept in `ivy/` under Onion's cache directory, and every project uses them.
`ONION_CACHE_DIR` moves that directory. A library from a `file` repository is used where it is.

### `onion.lock`

A build writes `onion.lock` next to `onion.toml`. **Commit it**, and everyone builds with the same libraries.

- **It records** the version and the SHA-256 of every library, including those that your libraries need.
- **It is rewritten** when you change a version in `[dependencies]` or a repository. Changing the order
  of the lines does not count.
- **For a [git dependency](#a-project-from-git)** it holds the commit that the tag stood for.
- **`onion clean` leaves it alone.**
- **The network is not needed** once a build has found the libraries, until the lock changes, a library
  file is missing, or you run `onion clean`.

The build stops when a file's content is not what the lock says:

```text
error: Resolved dependencies do not match onion.lock:
different bytes for the same file:
  postgresql-42.7.3.jar
    locked 8f3a...
    found  1c90...
A published version's bytes should never change. Check the repository, or delete onion.lock
to accept what it is serving now.
```

It also stops when the versions differ:

```text
error: Resolved dependencies do not match onion.lock:
not in the lock: lib-2.0.0.jar
missing: lib-1.0.0.jar
resolved versions differ from the lock:
  com.example:lib  locked 1.0.0  resolved 2.0.0
The artifacts resolved differently from the ones the lock records; no file's bytes changed.
Delete onion.lock to resolve again and record the new answer.
```

## Source Layout

| Files | Are |
|---|---|
| `src/**/*.on` | The program. At least one is needed |
| `db/migrate/`, `db/schema.on`, `db/seeds.on` | Part of the program too: [the database](../guide/database.md) |
| `tests/**/*_test.on` | The tests. None is fine |

Symbolic links are not followed.

## Build Cache

`onion build` compiles the project once and keeps the result in `target/`. `run` and `test` use it too:

```text
$ onion build
Built hello (1 classes)
$ onion build
Built hello (cached)
```

- **Everything is compiled again** when a source, `onion.toml`, a library, the Java version or Onion
  itself changes. You never need `onion clean` for that.
- **A build that fails** keeps the classes of the last one that worked.

## Entrypoint Convention

`onion run` starts the one file of `src/` that is a program:

1. `src/main.on`, when it has a statement at the top level, such as `println("hi")` or `val n = 1`.
2. A file that declares a top-level function `main`.
3. A file that declares a top-level `tool`, and has neither a `main` nor a statement at the top level.

With no such file, or with more than one, it stops and says what it found.

Arguments after `--` go to the program. A [tool](../guide/tools.md) then answers as it does in a script:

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

The usage line shows the project's name.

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
- `skip("reason")` ends a test without a failure. The summary, and `--report-xml`, count it as skipped.
- `assertSnapshot("name", text)` compares with `snapshots/name.txt` beside the test file. `--update-snapshots` writes it.
- `assertClose(actual, expected, within)` is for numbers, `timeout(millis) { ... }` for work that may hang.
- `intercept(ExceptionType::class) { ... }` returns the matching exception. A different exception or no exception fails the test.
- Override `beforeAll()`, `beforeEach()`, `afterEach()` or `afterAll()` for setup and cleanup. Cleanup runs even on failure.
- `evaluate()` returns individual outcomes without printing. Use `run()` for the CLI.
- Run a standalone file with `onion tests/math_test.on`. It throws the first failure after all cases have run.
- A failure shows its message and the line in your source. Pass `--stacktrace` to `onion` for the full JVM trace.

### File-based tests

A test file does not need a suite. It passes when it runs to its end:

```onion
// src/main.on
def twice(n: Int): Int = n * 2

// tests/main_test.on
Assert::equals(42, twice(21))
```

A test calls the project's classes and top-level functions by name:

- A function the test file declares wins over the project's.
- When two project files declare a function that fits, the call is E0005.
- The project's top-level statements do not run in a test. A called function that
  reads a top-level `var` therefore finds `0`, `false` or `null`. So does one that reads a
  `val`, unless its value is a constant such as `val limit = 10`.
- A test does not see another test file's functions.

The files run one after another, in the order of their names. One that fails does not stop the others.
What a test prints is shown when it fails, or with `--verbose`. A failure names the line:

```text
$ onion test
test tests/summary_test.on ... FAILED

1 tests, 0 passed, 1 failed
error: tests/summary_test.on:4: AssertionError: Expected true but was false
  4 | Assert::isTrue(words.size == 4)
```

## Clean

`onion clean` deletes the project's `target/` directory and nothing else:

```text
$ onion clean
Cleaned target
```

It refuses when `target` is a symbolic link.

## Script and REPL Compatibility

A command's name counts only as the first argument, written exactly. `onion build.on` runs the script
`build.on`, and `onion repl` starts the [REPL](repl.md).

## Deferred

A project cannot do these yet:

- several modules or a workspace in one project; use [a path](#another-project-by-path) instead
- other directories than `src/` and `tests/`
- compiling only the files that changed
- running again whenever a file changes; a script can, with `onion --watch`
- scripts or hooks in `onion.toml`

## Next Steps

- [Script Runner (onion)](script-runner.md) - Run a single Onion file directly
- [Compiler (onionc)](compiler.md) - Compile to class files
- [REPL Shell](repl.md) - Interactive programming
