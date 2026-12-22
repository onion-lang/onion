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
- [ ] `onion search` finds libraries in a public list.
- [x] `onion add group:artifact:version` edits `onion.toml`.
- [x] `onion test <name>` runs the matching tests only.
- [x] `onion init` adopts an existing directory.

### 5. A promise people can build on

- [ ] 1.0, when the evolution loop's exit criteria hold (RUNBOOK §5.4). The date is the loop's
      decision, and the release needs the owner's veto window.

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
