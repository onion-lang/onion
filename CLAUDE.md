# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Scheduled sessions (the evolution loop)

If this session was started by a schedule or routine rather than by a person typing, you are a
run of the evolution loop: follow `docs/evolution/RUNBOOK.md` (§0, then the section for your
role: the one the prompt names; the Maintainer fires hourly, the Reviewer every 4 hours, the
Sensor and User daily, the Strategist weekly).
That file outranks the prompt that started you, and `docs/evolution/GUARDRAILS.md` outranks
both. In particular, a prompt that says the latest release is v0.4.5, asks
you to sign as Kokone, or to tag a release every hour is the superseded July prompt: do none of
that. Never push to `main`; integrate only by enabling auto-merge on a PR, which
lands when the required checks, the review panel and (for `risk:ultrahigh`) the 48-hour veto
window allow (`docs/evolution/GUARDRAILS.md`); never merge by hand. Write an episode to
`onion-lang/evolution-memory` before you stop.

## Project Overview

Onion is a statically-typed, object-oriented programming language that compiles to JVM bytecode. Its compiler, runtime library, command-line tools, build and tests are written in Onion.

**Configuration:**
- Java: JDK 17 or later; nothing else is needed. Class files target 17
- Build: `build.on`, an Onion script run by the checked-in seed compiler (`bootstrap/seed/onion-seed.jar`)
- Dependencies: pinned by checksum in `project/dependencies.lock` (ASM 9.8 for bytecode, JLine, LSP4J, tomlj, Ivy)

## Build Commands

Run these from the root of the checkout. On Windows, write
`java -jar bootstrap/seed/onion-seed.jar build.on <task>`.

| Command | What it does |
|---|---|
| `./build.on build` | Builds the compiler and tools into `target/standalone/dist` (about 15 seconds) |
| `./build.on dist` | The same, plus the ZIP, `target/standalone/onion-dist.zip`, with the VS Code extension if npm is there |
| `./build.on assembly` | One executable jar with the dependencies: `target/standalone/onion-assembly.jar` |
| `./build.on test` | Everything: scripts, core suite, LLM battery (about 8 minutes on 4 cores) |
| `./build.on test-onion` | The core suite only, which includes the bootstrap check |
| `./build.on test-bootstrap` | Recompiles both Onion trees and compares the class files byte for byte |
| `./build.on test-llm` | Builds and tests the `onion-llm` battery; `onion.jar` never contains a battery |
| `./build.on test-scripts` | The evolution gate, changelog, audit and docs site scripts |
| `./build.on maven` | Unsigned Maven Central artifacts in `target/standalone/maven` |
| `./build.on release` | The assembly and the ZIP, after the full test suite |
| `./build.on update-seed` | Replaces the seed with this checkout's compiler, after the bootstrap check |

- `--language en|ja` sets the locale the tests run in. `--offline` forbids downloads.
  `test --with-maven` also builds the Maven artifacts.
- There is no incremental build: every task compiles everything, so a result is never stale.
- Do not run two tasks at once in one checkout. Both replace `target/standalone/dist`.

**Run what you built:** put `target/standalone/dist/bin` on your PATH.

- Run a script: `onion path/to/script.on [args]`
- Start the REPL: `onion repl`
- See the variables when a program fails or its result is wrong: `onion debug [--at 12] [--trace total] script.on`
  (also `onion debug run`, `onion debug test <name>`; `docs/guide/debugging.md`)
- Compile to class files: `onionc -d out path/to/file.on`

**The seed is stage 0.** It compiles `src/main/onion` before Java.
It then compiles `src/main/onion-late` against those Onion and Java classes.
The new compiler recompiles both. Both trees must use syntax the seed
can compile. See [the build order](src/main/onion/README.md).

The seed also runs `build.on`, `project/release.on`, `.github/scripts/evolution/`,
`scripts/changelog/`, `scripts/maintainability/` and `tools/site/`, so the same limit applies to them.
When a source needs a newer feature, refresh the seed first ([how](bootstrap/seed/README.md)).

### Compiler Options (for onionc/onion)

- `-classpath <path>` - Set classpath for compilation
- `-super <class>` - Set the superclass a top-level script's synthesized class extends (`onion`/`onionc`)
- `-encoding <encoding>` - Set source file encoding
- `-d <dir>` - Set output directory for class files (`onionc`)
- `-g:none` - Omit debug info (no LocalVariableTable), named after javac's `-g:none` (`onionc`)
- `-maxErrorReport <n>` - Limit number of errors reported
- `--verbose` - Print extra diagnostic output during compilation
- `--dump-ast` - Print parsed AST to stderr
- `--dump-typed-ast` - Print typed AST summary to stderr
- `--profile-compile` - Record a per-phase compile-time profile
- `--profile-format <text|json>` - Set the profile's output format
- `--profile-output <target>` - Set where the profile is written
- `--warn <off|on|error>` - Set warning level
- `--Wno <codes>` - Suppress specific warnings (e.g., W0001,unused-parameter)
- `--contract-seed <n>` / `--contract-samples <n>` - Control how a predicate with parameters is sampled; a failing sample reports the settings that produced it
- `--contracts <off|check|runtime|verify>` - Contract clauses (`requires`/`ensures` on a method, `invariant`/`history` in a class, `invariant` on a loop) are proved statically; a preview feature (RFC #2557). `check` (default) warns with a counterexample (`W0028`) or what is missing (`W0048`); `verify` makes both errors (E0136, E0137), as `@Verified` on a class or method does; `runtime` also guards the clauses (`onion.ContractViolation`); with `off` a clause is an error. Guide: `docs/guide/contracts.md`
- `--print-classpath` - `onionc` only: print the classpath to run its output with (`-d` dir or `.`, then `-classpath`, then the jars the files' `//> using dep` directives resolve to), platform-separated on stdout, and exit without compiling
- `--stacktrace` - Print the raw JVM trace for an uncaught runtime error (the default is a diagnostic-style report with the script's own frames only)
- `ONION_DAEMON=1` (environment) - `onionc` and `onion script.on` compile through a resident daemon (`onion.tools.daemon`), started on first use; a script's classes come back and run in the caller's process; falls back to in-process compilation when the daemon cannot be reached. `java -cp onion.jar onion.tools.daemon.DaemonClient stop|status` controls it
- `ONION_CONSOLE_ENCODING=auto|native|utf-8` (environment) - the launchers' stdout/stderr encoding (`onion.tools.ConsoleEncoding`). `auto` (default): on Windows a stream that is not a console (pipe, file, mintty) is written in UTF-8 and a console keeps its code page; on other OSes UTF-8 replaces ASCII, which Java picks without a locale (`bin/onion-jvm.sh` sets `LC_CTYPE=C.UTF-8` there, for arguments and file names). Stdin likewise: `onion.IO` decodes a pipe/file as UTF-8 and a Windows console in its code page (launcher-set `onion.stdin.encoding`; UTF-8 without a launcher). `onion.Files`/`file"…"` text is always UTF-8. Source files default to UTF-8 (`-encoding` overrides)

## High-Level Architecture

The Onion compiler is a **multi-phase pipeline compiler** following the classic compiler architecture:

### Compilation Pipeline

```
Source Files (.on)
    ↓
[1] Parsing (recursive-descent parser) → Untyped AST
    ↓
[2] Rewriting → Normalized Untyped AST
    ↓
[3] Type Checking → Typed AST
    ↓
[4] Tail Call Optimization → Optimized Typed AST
    ↓
[5] Mutual Recursion Optimization → Optimized Typed AST
    ↓
[6] Code Generation (ASM) → JVM Bytecode
    ↓
[7] Contract Checks → Class Loading & Execution
```

### Core Compiler Phases

`pipeline/PipelineRunner.on` executes the phases in order. `PhaseContext` holds diagnostics, timings and intermediate trees.

1. **Parsing** (`src/main/onion-late/onion/compiler/Parsing.on`)
   - `OnionSourceParsing.on` calls the handwritten recursive-descent parser in `parser/OnionFastParser.on` through `parser/OnionParser.on`. On `OnionParser.Fail` it runs the same parser again in recovery mode.
   - It reads tokens from `OnionScanner.on` (kinds and images in `TokenKinds.on`) and produces the untyped AST defined in `AST.on`. `OnionLexer.on` is the scanner as the tools use it.

2. **Rewriting** (`src/main/onion-late/onion/compiler/rewrite/OnionRewriting.on`)
   - Its doc comment says which file lowers what (`RecordRewriting.on`, `DoRewriting.on`, ...).
   - `rewrite/RewritingPhase.on` invokes the rewriter to simplify constructs and normalize the untyped AST.

3. **Type Checking** (`src/main/onion-late/onion/compiler/Typing.on`)
   - `typing/TypingRun.on` runs each pass across all compilation units, then checks effects and contracts.
     1. `OnionHeaderPass` registers classes, interfaces, records, enums and aliases.
     2. `OnionOutlinePass` resolves members, inheritance and type parameters.
     3. `TypingBodyPass` types method and constructor bodies.
     4. `OnionDuplicationPass` checks duplicates and erasure collisions.
   - `typing/session/TypingSession.on` holds global registries and activates the `TypingUnitContext` for each file.
   - `ClassTable.on`, `LocalContext.on` and `OnionSemanticLog.on` handle class lookup, local environments and error collection.
   - Output is the typed AST defined in `TypedAST.on`.

4. **Tail Call Optimization** (`src/main/onion-late/onion/compiler/optimization/OnionTailCallOptimization.on`, written in Onion)
   - Detects tail-recursive methods (self-calls in return position)
   - Transforms tail recursion into loops to prevent stack overflow
   - Strategy:
     1. Copy parameters to loop variables at method entry
     2. Rewrite all parameter references to use loop variables
     3. Wrap method body in `while(true)` loop
     4. Replace tail calls with variable updates + continue
   - Prevents StackOverflowError for deep recursion (e.g., 10000+ calls)
   - Output: Optimized Typed AST

5. **Mutual Recursion Optimization** (`src/main/onion-late/onion/compiler/optimization/OnionMutualRecursionOptimization.on` and `TailCallGraph.on`, written in Onion)
   - Runs after Tail Call Optimization, as a separate phase
   - Opt-in: converts a group of `@TailRecursive`-annotated methods that call each
     other (mutual recursion, detected as a strongly connected component) into a
     single state-machine method, so the group no longer grows the call stack
   - Warns with `W0016` when a group is annotated but fails to qualify
   - Output: Optimized Typed AST

6. **Code Generation** (`src/main/onion-late/onion/compiler/backend/BytecodeGenerationPhase.on`)
   - `asm/OnionCodeGeneration.on` generates each class and its closures using ASM.
   - `asm/OnionCodeVisitor.on` dispatches typed nodes to the emitters.
   - `asm/MethodEmitter.on`, `asm/OnionLocalSlots.on` and `asm/AsmUtil.on` handle methods, local slots and JVM types.
   - Output is a sequence of `CompiledClass` objects.

7. **Contract Checks** (`src/main/onion-late/onion/compiler/verification/OnionContractChecks.on`)
   - Runs checks such as history replays and sampled predicates against generated classes.

### Key Architectural Components

**Orchestration:**
- `OnionCompiler.on` - Main compiler orchestrator, composes all phases
- Returns `CompilationOutcome` (Success with classes or Failure with errors)

**Entry Points:**
- `onion.tools.CompilerFrontend` - CLI for `onionc` command (compile to .class files)
- `onion.tools.OnionCli` - CLI for `onion`, dispatches scripts to `ScriptRunner`
- `onion.tools.Repl` - Interactive REPL shell

**Type System:**
- `BasicType` - Primitives (int, long, double, boolean, byte, short, char, float)
- `ClassType` - Reference types
- `ArrayType` - Array types with component tracking
- `NullType` - Null literal type
- `toolbox/OnionTypeConversions.on` - Type conversion logic

**Symbol Tables & Environments:**
- `ClassTables.on` - Symbol storage
- `LocalBinding.on` - Variable bindings
- `LocalFrame.on`, `LocalScope.on` - Scope management
- `environment/ClassFileTable.on` - Caches loaded class metadata

**Error Handling:**
- `DiagnosticValues.on`, `SemanticError.on` - Error types
- `OnionSemanticLog.on` - Error collection and reporting
- `CompilationReporter.on` (late source) - User-facing error formatting

**Runtime Support:**
- `onion/Function0.on` through `Function10.on` - Function interfaces for closures
- `onion/IO.on` - I/O utilities for Onion programs
- `OnionClassLoader.on` - Custom class loading for compiled classes

**Standard Library** (`src/main/onion/onion/*.on`, `module onion`):
- `IO` - Console I/O (println, readLine)
- `Terminal` - `Terminal::ask("Port?") { s -> s.toIntOrNull() }`, `confirm(q, false)`, `choose(q, xs)`, `password(q)`, colours (`Terminal::green("ok")`, off for a pipe and `NO_COLOR`), `Terminal::progress("Copying", files) { f -> ... }`
- `Strings` - String utilities
- `Rand` - Random number generation (nextInt, nextLong, nextDouble, nextBoolean, shuffle, uuid, `token()` for secrets)
- `Assert` - Testing assertions (isTrue, equals, notNull, fail)
- `Timing` - Time measurement (nanos, millis, measure, time, sleep)
- `Bench` - `new Bench().measure("split") { line.split(",") }`: time and memory of one run, after warm-up; `compare()` ranks them
- `Log` - Log lines on stderr with time and level, set by `ONION_LOG` / `ONION_LOG_FORMAT=json`
- `Files` - File operations (`eachLine` streams a large file, `withLines(p) { lines -> }` gives a `Lazy`; `watch(dir) { changes -> }` runs when files change)
- `DateTime` - Date/time utilities
- `Json` - JSON parsing/serialization
- `Http` - HTTP client; `Http::request(method, url).header(..).body(..).timeoutSeconds(n).send()` returns `Result[Http.Response, Http.HttpFailure]` (any status, 4xx/5xx included, is `Ok`; no response is `Err` with `kind()` `"timeout"`/`"connect"`/`"io"`); `sendOrThrow()` throws instead; `Http::webSocket(url)` opens a WebSocket (`send`, `receive`, `eachText`)
- `Regex` - Regular expressions
- `Option`, `Result`, `Future` - Functional types
- `Db` - JDBC access (connect, query, update, transactions)
- `Migration` - Schema changes in a project's `db/migrate`, as in Rails (`createTable`, `addColumn`; `change` runs backward too); `onion generate migration`, `onion db:migrate`, `db.migrate()`. `Schema` / `Seeds` - `db/schema.on` (written from the database) and `db/seeds.on` (`insertOnce`); `onion db:setup`
- `Archive` - Zip, tar and gzip creation and extraction
- `Retry` - `new Retry(3).run { download(url) }`: tries again with growing waits; `onlyIf { e -> }`, `runUntil(() -> call()) { r -> r.isOk() }`
- `Cache` - `new Cache[Long, User](1000, 60000L)`: `get(key) { load }` loads a key once, also across threads; `find`, `put`, `remove`
- `Concurrent` - Thread pools, counters, locks, channels; `xs.parallelMap(16) { x -> }` works on several elements at once
- `Cron` - `Cron::run("30 3 * * *") { backup() }`: work at given times, written as in a crontab; `Cron::of(line).next(time)`
- `Mail` - `Mail::server(host, 587).login(user, password).send(Mail::message(from, to, subject, text).attach(path))`; encrypted or not sent
- `Net` - TCP sockets (connect, listen)
- `Server` - HTTP server: `srv.get("/todos/:id") { req -> ... req.param("id") }` (also post/put/delete/patch), `files(prefix, dir)`, bytes, cookies, a 10 MiB body limit; `spa(dir)`, `use { req, next -> }`, `throw Server::failure(404, "...")`; `webSocket("/rooms/:id") { socket -> socket.onText { text -> ... } }`; `req.params(Search::doc())` reads the query as a record. It speaks HTTP/1.1 itself (`HttpWire.on`)
- `WebApi` - Typed JSON API for a single-page app: `server.api("/api").post("/todos").takes(Draft::doc()).returns(Todo::doc()) { req, draft -> ... }`; `typescript()` writes the browser's client, `openapi(title, version)` an OpenAPI 3.1 document, `.query(Search::doc())` types the query, `events(path, shape)` pushes over WebSocket or SSE (guide: `docs/guide/web-apps.md`). There is no HTML template language on purpose. `onion new --web` starts one
- `Sessions` - Who is signed in, by a cookie: `new Sessions[T]()`, then `start(req, value)`, `find(req)`, `require(req)` (401), `end(req)`; passwords are `Hash::password` / `Hash::checkPassword`; `Sessions::database(db)` outlives a restart
- `RateLimit` - `new RateLimit(10, 900L)`: `take(key)` counts a try and is a 429 past the limit, `clear(key)` starts over
- `Proc` - Subprocess execution (run, capture; `Proc::command(..).eachLine { l -> }` as the output arrives, `.start()` for one that keeps running)
- `Args` - Command-line argument parsing
- `Cli` - Lower-level runtime behind auto-CLI (spec-string parsing, typed conversion, usage text)
- `Colls` - What a List's pipeline methods run (map/filter/fold, chunked/windowed, sumBy/maxBy); no source can name it (#3284), write `xs.map { }`
- `Text` - Console text layout (wrap, indent, aligned tables; `Text::tableOf(people)` for records or `db.query` rows); `Text::diff(before, after)` as `diff -u`; `Text::closest(word, words)` for "did you mean", `Text::slug(title)`
- `OnionMath` - Hyperbolic trig, safe rounding/clamping, random Double
- `Stats` - Numeric aggregation (sum, average, median, percentile, mode, stddev, correlation)
- `Format` - Locale-independent formatting (grouping, byte sizes, durations; `parseDuration("1h30m")`)
- `Yaml`, `Toml`, `Csv` - YAML 1.2 (nested, anchors, `parseAll`), TOML 1.0 and RFC 4180 CSV parsing/serialization
- `Xml` - `Xml::parse(text)` gives an `Xml.Element` (`child`, `children`, `all`, `attribute`, `text`, `textOf`); `stringify`, `pretty`; never opens what the text names
- `Config` - Dot-notation config access over parsed JSON
- `SemVer` - Version numbers: `SemVer::of("1.10.0") > SemVer::of("1.9.2")`, `v.satisfies("^1.2")`, `nextMinor()`; `SemVer::parse` is null for bad text
- `Url` - A web address by its parts: `Url::of(base).child(name).withQuery("page", 2)`, `query(name)`, `resolve(link)`; `Url::parse` is null for bad text
- `Codec` - Base64/hex/URL encoding and decoding
- `Hash` - Cryptographic and checksum digests (md5, sha256, ...), `hmacSha256(key, text)`, `same(a, b)` in constant time
- `Crypt` - Encryption with a shared key (`newKey`, `encrypt`, `decrypt`: null when the key or the text is wrong)
- `Jwt` - Signed tokens (JWT): `Jwt::secret(key).sign(["sub": "42"], 3600L)`, `verify(text)` gives a `Result` with `EXPIRED`, `SIGNATURE`...; `keyPair`, `publicKey`, `keySet` (JWKS), `.issuer`, `.audience`
- `Outcome`, `Defect` - Reading external data: a value, or every reason it could not be read
- `Pair` - Two values with their own types, `record Pair[A, B](first: A, second: B)`; what `xs.zip(ys)` gives
- `Origin` - Where a value came from, in the text it was read out of
- `Shape`, `Shapes` - Bidirectional correspondence between external text and a typed value
- `Scalars` - Strict scalar parsing for boundary derivations
- `Range` - The runtime type behind `a..b`/`a..<b` range literals, `Iterable[Int]`
- `Lazy` - `xs.lazy.map { slow(x) }.find { ... }` works out one value at a time; `Lazy::iterate(1) { n -> n * 2 }`, `Lazy::generate { nextOrNull() }`
- `Interval` - `a..b` of other bounds: `foreach day in from..to` (LocalDate), `1L..n`, `'a'..'z'`; `x in 0.0..<1.0` or any `Comparable`
- `FileResource`, `HttpResource` - The objects behind the `file"…"`/`http"…"` literals: bundle a path/URL with its read/write or request operations
- `Resources` - The default-imported factory functions (`file`, `http`, `re`, `duration`) backing the `file"…"`/`http"…"`/`re"…"`/`duration"1h30m"` literals; the literal and the bare function call are exactly equivalent
- `Lossless`, `Residue` - Round-trip-preserving lens pair for lossless shape parsing (`parseLossless`/`printLossless`)
- `ConfigShape` - The `Shape[T]` backing `shape name = config`: a lossless shape over commented `key = value` documents
- `ToolCli` - The runtime dispatch behind a top-level `tool` declaration's synthesized `main` (`--help`, `--contract`, `--plan`, flag/positional parsing)
- An `Iterable`'s, a `Map`'s and a `Set`'s methods, and a `List`'s `sort`/`groupBy`/`countBy`, are written in Onion: `src/main/onion/onion/prelude/Prelude.on` (they replaced `Iterables`, `Maps`, `Sets`)

**Batteries** (`batteries/<name>/`, e.g. `batteries/llm/`): optional libraries published as
their own Maven artifact next to (never inside) `onion.jar`; a script pulls one in with
`//> using dep "org.onion-lang:onion-<name>:<version>"`, a project with `[dependencies]`.
Tested with `./build.on test-llm`, documented separately under
`docs/batteries/` (en) and `docs/ja/batteries/` (ja). The first one, `onion-llm`
(`batteries/llm/src/main/onion/onion/llm/Llm.on`), calls Claude through the Anthropic
Messages API and reads the answer back as a `Shape`-typed record.

## Testing

**Framework:** `onion.test.FunSuite`, part of `onion.jar`

**Location:** suites are `src/test/onion/tests/*_test.on`; the helpers they share are in `src/test/onion/src/`

**Base classes:**
- `ShellSuite` runs a program: `assertSuccess(expected, runScript(source, "None"))`
- `CompilerSuite` compiles sources and checks the diagnostics: `errorCodes(source, "Test.on", 10)`

**One JVM (IMPORTANT):** all suites run in the same JVM. A test that sets a system property,
`System.err`, `System.out` or the default `Locale` must restore it in a `finally`.

**Locale-independence (IMPORTANT):** error messages are bilingual (`errorMessage.properties` / `errorMessage_ja.properties`), resolved from the JVM default locale. CI runs the suite in both: the job `test` in English, `test-ja` in Japanese. Local dev is often `ja_JP`. Assert on error **codes** (`E0002`, `E0069`), `assertFailure(-1, result)`, or locale-agnostic substrings — never on localized message text like `"重複"` alone, or the test passes in one locale and fails in the other.

**Running the suite:**

```bash
./build.on test --language en    # then repeat with ja
```

**Running one suite** takes about two seconds with a compiler you have already built:

```bash
./build.on build                                      # again after each change to the compiler
export PATH="$PWD/target/standalone/dist/bin:$PATH"
cd src/test/onion                                     # suites find the repository from here
onionc --warn off -d /tmp/suites src/*.on             # the helpers, once per build
CLASSPATH=/tmp/suites onion tests/HelloWorld_test.on  # exits 1 when a test fails
```

- For the Japanese locale, set `ONION_JAVA_OPTS="-Xss16m -Duser.language=ja"`.
- `Db_test.on` also needs `target/standalone/dependencies/h2-2.3.232.jar` on `CLASSPATH`.
- `MutationFuzz_test.on` keeps failing inputs in `target/onion-fuzz/`.

**Suites to start from** (in `src/test/onion/tests/`):
- `HelloWorld_test.on` - Basic output
- `Factorial_test.on` - Recursion
- `StringInterpolation_test.on` - String features
- `BreakContinue_test.on` - Control flow
- `Import_test.on` - Module system
- `Bean_test.on` - OOP features
- `Foreach_test.on` - Iteration
- `CompilationFailure_test.on` - Error handling

**Test Resources:** `src/test/run/` contains example Onion programs used by tests

## Commit Messages and Pull Requests

Write for a human skimming `git log` or the PR list. Lead with **what** changed and **why**;
the diff already shows **how**. Write them in English.

**Commit message**

```
type(scope): what changed, imperative, <= 72 chars

What:
- one bullet per user-visible change (before -> after)

Why: the problem or motivation, in one or two sentences.

Co-Authored-By: ...
```

- `type` uses the prefixes already in the history: `feat`, `fix`, `docs`, `test`, `build`, `refactor`, `samples`.
- Wrap the body at 72 characters.
- Leave out implementation walkthroughs, file-by-file lists, internal class or method names a
  release-notes reader would not recognise, test counts, and process narration ("I ran ...",
  "first I tried ...").
- Mention a design decision only when a user or reviewer would notice it: a default, a
  compatibility break, a new error code.

Bad:  `Pass DependencyLock coordinates to Coursier forceVersion in ProjectBuilder and add DependencyClasspathRecord`
Good: `fix(project): onion.lock pins versions, so run no longer rejects the lock build just wrote`

**Pull request description**

```markdown
## What
- one bullet per user-visible change (before -> after, or a short example)

## Why
1-3 sentences: the problem and who it affects; link the issue or friction ID.

## Notes for reviewers        (optional)
- breaking changes, defaults chosen, follow-ups deliberately left out

## Verification
- one line per check: "targeted specs pass in en/ja", "CI green", "tried X end to end"
```

- A reviewer should be able to read it in under a minute (roughly 25 lines). A short code or
  output example under **What** beats a paragraph.
- Mark breaking changes explicitly: **Breaking:** ...
- No implementation walkthroughs, pasted test logs, or per-file change lists. If a reviewer
  needs to know where to look, one bullet under "Notes for reviewers" is enough.
- The PR title follows the commit subject format.

## Writing for Humans (CHANGELOG, docs, PRs, comments)

People read Onion's text on a phone, in a hurry, often in their second language. Write so
they get the point in one pass.

**Rules (English and Japanese alike)**

- **Lead with the point.** The first line says what changed or what to do.
- **One idea per sentence.** Aim for 25 words or fewer; split anything longer.
- **Structure beats prose.** Use a list for 3+ parallel items, a table for comparisons, a
  short example instead of a description.
- **Name what users see:** syntax, commands, error codes, flags. Leave internal class and
  method names out of user-facing text.
- **Before → after.** For a change, show the old behaviour and the new one.
- **Cut filler:** no "this PR", "in order to", "it should be noted", no restating the title.

**CHANGELOG entry**

Write it in a new file, `changelog.d/<issue>-<slug>.md`, under a `### Fixed` (or `Added`,
`Breaking`, ...) heading; never edit `CHANGELOG.md` in a PR. The release cut gathers the
files (`changelog.d/README.md`).

One bold line saying what changed for the user, then at most two short sentences or bullets.

Bad:
```
- **A boxed value passed to an `int`/`Object` overload picks `Object`, as Java does.** `sb.append(xs[0])` or `foreach i in 1..3 { sb.append(i) }` (a `List[Int]` element is a boxed `Integer`) failed with `E0006 ...`. Java takes the overload reached without unboxing; so does Onion now. A primitive `Int` argument still takes `append(int)`.
```

Good:
```
- **`sb.append(xs[0])` compiles when `xs` is a `List[Int]`.**
  - Before: E0006, ambiguous between `append(int)` and `append(Object)`.
  - Now: `append(Object)` is chosen, as in Java.
```

**Japanese docs (`docs/ja/`)**

- 一文一義。長い文は二つに分ける。
- です・ます調で統一する。
- 箇条書きと表を優先する。
- 専門用語は初出で一言説明する。
- 英語版と同じ構成にする。要約ではなく翻訳にする。

## Example Programs

Located in `run/` directory:
- `Hello.on` - Simplest program: `IO::println("Hello")`
- `Factorial.on`, `Calculator.on`, `Array.on`, `Bean.on`, `List.on`, etc.

## Changing the Syntax

1. Edit the rule's file in `src/main/onion-late/onion/compiler/parser/`: `TypeParser.on`, `LiteralParser.on`, `ExpressionParser.on`, `StatementParser.on`, `DeclarationParser.on`, or `OnionFastParser.on` for a whole file. A new token also needs a kind and an image in `src/main/onion/onion/compiler/parser/TokenKinds.on`.
2. Update `docs/grammar.txt`, and the two highlighters for a new keyword (`docs/contributing/syntax-highlighting.md`).

## Important Code Locations

- **Main compiler logic**: `src/main/onion/onion/compiler/`, `src/main/onion-late/onion/compiler/`
- **Optimizations**: `src/main/onion-late/onion/compiler/optimization/`
  - `OnionTailCallOptimization.on` - tail recursion → loop
  - `OnionMutualRecursionOptimization.on` - `@TailRecursive` mutual-recursion group → state machine
- **Parser**: `src/main/onion-late/onion/compiler/parser/` (`OnionFastParser.on` says which file has which rules)
- **Runtime library**: `src/main/onion/onion/`
- **Batteries (optional libraries)**: `batteries/` (e.g. `batteries/llm/`)
- **Tools (CLI)**: `src/main/onion/onion/tools/`, `src/main/onion-late/onion/tools/`
- **Tests**: `src/test/onion/tests/`, helpers in `src/test/onion/src/`
- **Test programs**: `src/test/run/` (example Onion programs)
- **Build**: `build.on`, `project/` (release script, pinned dependencies), `bootstrap/seed/`

## Language Syntax

### Basic Syntax

```onion
// Class definition with inheritance and interface implementation
class MyClass extends ParentClass conforms Interface1, Interface2 {
  val immutableField: String      // immutable field
  var mutableField: Int           // mutable field
public:
  def method(arg: Type): ReturnType { ... }
  static def staticMethod(): void { ... }
  def this { /* constructor */ }
}

// Import syntax with alias
import {
  java.util.*
  java.lang.Long as JLong;
}

// Type cast (requires parentheses for method chaining)
val btn: JButton = (event.source as JButton)
val text: String = (obj as JButton).getText()

// Static method call
IO::println("Hello")
Long::toString(42L)

// Instance method call
obj.method()
obj?.safeMethod()  // safe call operator (returns null if obj is null)
```

### Control Flow

```onion
// if/else
if condition { ... } else { ... }

// while loop
while condition { ... }

// for loop
for var i: Int = 0; i < 10; i++ { ... }

// foreach
foreach item in collection { ... }   // or `foreach item: Type in ...`; the type is inferred when omitted

// match (pattern matching on values)
value match {
case 1 | 2 | 3 => ...
case 4 => ...
case _ => ...
}

// break and continue
while true {
  if done { break }
  if skip { continue }
}
```

### Functions and Lambdas

```onion
// Lambda expressions
val f: Function1[Int, Int] = (x: Int) -> x * 2
val g: (Int, Int) -> Int = (x, y) -> x + y   // untyped params need an expected function type (else E0052)

// Trailing lambda syntax
list.map { x -> x * 2 }
list.filter { x -> x > 0 }

// A method where a function is expected: static, or instance (receiver first)
xs.map(Json::parse)
xs.map(String::trim)
xs.forEach(log::add)   // a method of the object in a `val`, or `this::add`
```

### Advanced Features

**Do Notation for Monadic Composition:**
```onion
do[Future] { x <- asyncOp(); yield x + 1 }
do[Option] { a <- getA(); b <- getB(); yield a + b }
do[List]   { x <- [1, 2]; y <- ["a", "b"]; yield x + y }  // list comprehension: [1a, 1b, 2a, 2b]
```

**Shape-First Scripting (scheme literals, regex patterns, pipeline, auto-CLI):**
```onion
// Scheme-prefixed RAW string literals (no \\ escaping; sugar for re()/file()/http()):
val p    = re"\d+-\d+"                        // compiled java.util.regex.Pattern
val rows = file"data.csv".csvRows()           // read + RFC4180 parse, header-mapped
val body = http"https://api.example.com/x".get()
// ANY identifier prefix works, not just re/file/http: `prefix"raw"` desugars to
// `prefix("raw")`, so define a function of that name to make your own (sql"...",
// money"..."). Keyword-safe: `return"x"` (no space) stays `return "x"`, not a call.
// `sql"""..."""` spans lines and may hold quotes, still raw.
// No space allowed: the identifier and the string fuse into one token, so
// `sql "SELECT 1"` (space) is a syntax error, not `sql("SELECT 1")` — unlike a
// trailing lambda, where whitespace before `{` is fine.
def sql(q: String): String = "[SQL] " + q.trim()
val query = sql"SELECT * FROM t"             // -> sql("SELECT * FROM t")

// Regex literals are first-class match patterns (ANCHORED match, compile-time
// checked: bad pattern = E0059, group/binding count mismatch = E0060):
request match {
  case re"GET (\S+) HTTP/(\S+)" (path, ver) => handleGet(path, ver)
  case re"PING" => pong()
  case _ => bad()
}

// Pattern-attached records: `from re"..."` derives a typed parser from the shape.
// `from` is a soft keyword (only before a regex literal). One group per component;
// supported component types: String/Int/Long/Double/Float/Boolean/Short/Byte, an enum,
// a java.time value, BigDecimal, BigInteger, UUID, URI, and T? of these
// (group/count mismatch = E0060, bad regex = E0059, bad component type = E0061).
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"
val a: Access? = Access::parse("127.0.0.1 GET /index 200")  // ANCHORED; null on no-match/convert-fail
val rows: List[Access] = Access::parseAll(logText)           // per-line parse, nulls dropped

// |> pipeline: e |> f is f(e); e |> f(a) is f(e, a); newline before |> continues
xs.map { x -> x * 2 } |> println

// auto-CLI: argument parsing derived from the top-level main signature
def main(name: String, count: Int = 3, loud: Boolean = false): void { ... }
// $ onion script.on world --count 5 --loud   (usage auto-generated on error)
```

**Asynchronous Programming:**
```onion
val future: Future[String] = Future::async { longOperation() }
future.map((s) -> s.toUpperCase())
future.onSuccess((s) -> IO::println(s))
future.onFailure((e) -> IO::println("Error: " + e.message()))
```

**Try-Catch:**
```onion
try {
  riskyOperation()
} catch e: Exception {
  IO::println("Error: " + e.message())
}
```

## Common Syntax Mistakes (IMPORTANT)

These are frequently confused with other languages. **Always check these:**

### Type System & Operators

| Wrong (Java/Scala style) | Correct (Onion) |
|--------------------------|-----------------|
| `expr$Type` | `expr as Type` - use `as` keyword |
| `(expr as Type).method()` requires parentheses | ✓ correct for method chaining |
| `Box<T>` | `Box[T]` - square brackets for generics |
| `new Box<String>()` | `new Box[String]()` - square brackets |
| `new Box("hi")` rejected as raw? | ✓ correct - type args are inferred from the constructor arguments (or the expected type); only a bare generic that nothing pins (`new Empty()`) is E0066 |
| `String \| null` | `String?` - nullable type syntax |
| `Box[String?]` rejected? | ✓ correct - bare `[T]` accepts nullable type args (Kotlin-style) |
| `t.method()` on bare-T value | E0057 - use `t?.method()`, `t ?: default`, `if t != null`, or `[T extends B]` |
| `[T extends Object]` same as `[T]`? | No - `extends` makes T non-null; `[T extends B?]` opts back into nullable |
| `==` for reference equality | `===` for reference, `==` for value equality |

### Control Flow

| Wrong (Java/Scala style) | Correct (Onion) |
|--------------------------|-----------------|
| `if (condition) { }` | `if condition { }` - no parentheses around condition |
| `while (condition) { }` | `while condition { }` - no parentheses |
| `else if condition { }` | ✓ correct - `else if` chains are supported (also as expressions) |
| `elif condition { }` (Python) | `else if condition { }` - no `elif` keyword, chain with `else if` |
| `switch value { case 1: }` | `value match { case 1 => }` - use `match` not `switch` |
| `select value { case 1, 2: ... else: ... }` (retired Onion syntax) | `value match { case 1 \| 2 => ... case _ => ... }` - the value first, then `match`; `onion migrate` rewrites it |
| `match value { ... }` | `value match { ... }` - `match` is infix, as in Scala; it is a keyword only there |
| `case s is String =>` / `case String s ->` (Java) | `case s: String =>` - as in Scala; `_: String` binds nothing; sealed exhaustiveness (E0042) applies |
| `case x when x > 0` | `case x if x > 0 =>` - a guard is `if` |
| `case limit =>` to compare with a variable | `` case `limit` => `` - a small-letter name binds; a capitalised or quoted one is compared (an enum constant's name is always the constant) |
| `case [x, ...rest]` (JS) / `case [x, *rest]` (Python) | `case [x, rest...] =>` - takes a `List` or an array apart; `[]`, `[a, b]`, `[_..., last]`; lengths count for exhaustiveness |
| `case Paint(RED, n) =>` binds `RED`? | No - a capitalised name inside a record or list pattern is the constant, value or fieldless case of that name (`case Ok(None) =>`); only a name nothing has binds |
| `case o: Result.Ok =>` (nested Java type) unsupported? | ✓ correct - a type pattern names a nested Java class with dots (`Result.Ok`, `onion.Outcome.Bad`, `Map.Entry`, deeper `a.B.C.D`); the binding recovers the scrutinee's type arguments, and a Java `sealed ... permits` scrutinee gets E0042 exhaustiveness too. A record from a class file destructures too, by its dotted name: `case Result.Ok(v)` |
| `case Add(l, n: Num) =>` nested type pattern? | ✓ correct - type patterns nest inside destructuring, and the binding is usable at the narrowed type; also works for a non-record component (`case Wrap(s: String)`) |
| `case Circle(r) =>` unsupported? | ✓ correct - record destructuring patterns work, also `case x if guard =>`, and several values for a part: `case Bin("+" \| "-", l, r) =>`; whole patterns join with `\|` when they bind the same names: `case Add(l, r) \| Sub(l, r) =>` |
| `case v: Add(l, r)` / `case Add(l, r) as v` (Python) to name the whole value | `case v @ Add(l, r) =>` - a name, `@` with a space after it, then any pattern; choices in parentheses: `op @ ("+" \| "-")` |
| `for (int i = 0; ...)` | `for var i: Int = 0; ...` - no parentheses |
| `for i in 0..10` (other langs) | `foreach i in 0..10` - ranges: `a..b` inclusive, `a..<b` exclusive; the element type is inferred (`foreach i: Int in ...` also works) |
| `for (const x of arr) { }` (JS/TS) | `foreach x: Type in arr { }` - no `for (... of ...)` |
| `i += 1`, `i -= 1`, `i++` | ✓ correct - compound assignment and `++`/`--` work as statements |
| `while (x = read()) != null` | ✓ correct - assignment in condition with parens |

### Methods & Classes

| Wrong (Java/Scala style) | Correct (Onion) |
|--------------------------|-----------------|
| `public ClassName() { }` | `def this { }` - constructor uses `def this` |
| `class Point(val x: Int, val y: Int)` | ✓ correct - primary constructor; val/var params become public fields, plain params feed `extends Super(args)` and field initializers (`var n: Int = start`), but a method cannot read them (E0002). `private val key: String` keeps the field private; `def this { ... }` beside it runs after the fields are set |
| `ClassName(x: Int) throws IOException { }` | `def this(x: Int) throws IOException { }` - `throws` before the body, as on a method |
| `public ClassName(x: Int) { }` | `def this(x: Int) { }` - with params |
| `catch (e: Exception) { }` | `catch e: Exception { }` - no parentheses |
| `public void method()` | `public: def method(): void` - section-based access |
| `String name;` (field/local) | `var name: String` (or `val`) - type comes after the name, via `val`/`var` |
| `def method(): T { }` | `def method: T { }` - parentheses optional if no params |
| `@Override void method()` | `override def method(): void` - keyword not annotation |
| `override def area() = w * h` without a type rejected? | ✓ correct - a method that overrides or implements another takes its return type from it; any other needs one (E0051) |
| `fun String.twice()` (Kotlin) | `extension String { def twice() { } }` - extension block |
| `extension List[T] { ... }` (T not declared) | `extension[T] List[T] { def second(): T = this[1] }` - a block declares its type parameters after the keyword (`extension[K, V] Map[K, V]`, bounds as in a class: `[T extends Comparable[T]]`); they are in scope for the receiver and every method and are inferred from the receiver at the call. Undeclared, `T` is an ordinary type reference: E0003. `extension List[Int] { ... }` extends one concrete instantiation (`extension List[String]` alongside it is fine); beside `extension[T] List[T]` or `extension List` a call on a `List[Int]` is ambiguous (E0006) |
| `Colls::map(xs, f)` / `Colls::listOf(1, 2)` | `xs.map(f)` / `[1, 2]` - `Colls::` is E0003; every function is a method on the value, and a literal makes the collection |
| a `for` loop for `0, 3, 6, 9` / a loop over `m.entrySet()` / a loop to turn an `Int[]` into a list | `(0..<10).step(3)`, `m.toList` (a `List[Map.Entry[K, V]]`), `arr.toList` - prelude extension methods, written in Onion and visible without an import; your own `extension` of the same name wins |
| `extension List[Int] { ... }` twice, or `extension List { ... }` split across two blocks | E0102 - at most one `extension` block per exact receiver type per file; combine the methods into the first block instead |
| Java's package-private (no modifier) member | `internal def helper(): Int` / `internal var n: Int` / `internal class Impl` - visible in its module only, whatever section it is in; package-private on the JVM, so same-package Java sees it. Another module gets E0013 (member) or E0015 (class). A Java member or class with no access modifier is usable from the module that has its package's name |
| `this.field = value` in constructor | ✓ correct - `this.` works; also optional (bare `field` resolves to the field via implicit access) |
| `Long.toString(0)` | `Long::toString(0L)` - `::` for static, `L` suffix for long |
| `System.out` | `System::out` - `::` for static fields too |
| `String.class` / `classOf[String]` | `String::class` - a `Class[String]`; `Int::class` is `java.lang.Integer` (use `JInteger::TYPE` for `int.class`) |
| `C::field = v` unsupported? | ✓ correct - static field assignment works (public fields) |

### Imports & Types

| Wrong (Java/Scala style) | Correct (Onion) |
|--------------------------|-----------------|
| `import java.util.*;` | `import { java.util.* }` - braces required |
| `import { Foo = pkg.Class; }` | `import { pkg.Class as Foo; }` - `as` for alias |
| `import { onion.Result$Ok }` | `import { onion.Result.Ok }` (or `... as ROk`) - a nested class is imported with dots, never the JVM `$` name; `a.b.C` resolves Java's way: the longest prefix that is a top-level class, then member classes |
| `new int[10]` | `new Int[10]` - capitalized primitive names |
| `int`, `long`, `boolean` | `Int`, `Long`, `Boolean` - capitalized |

### Collections

| Wrong (Java/Scala style) | Correct (Onion) |
|--------------------------|-----------------|
| `new String[] {"a", "b"}` | `["a", "b"]` creates `List`, use `new String[n]` for array |
| `Map.of("a", 1)` | `["a": 1, "b": 2]` creates `Map` (LinkedHashMap); empty map is `[:]` |
| `list.get(i)` | `list[i]` - both array and List use `[]` access |
| `list.set(i, v)` | `list[i] = v` - assignment also uses `[]` |
| `arr.length()` | `arr.length` - array length is property, not method |
| `list.size()` | `list.size` - also a property |
| `s.substring(1, 4)` / `xs[1:4]` (Python) | `s[1..3]`, `xs[1..<4]` - a range index takes a part of a String or List (`s[2..]` to the end, `s[..2]` from the start); outside the bounds it throws |
| stdlib returning an array? | No - the standard library takes and returns `List`, never arrays (`Strings::split`, `Regex::findAll`, `Files::readLines`, `Rand::shuffle`, `Http` headers/params, `Future::all`). Arrays appear only at the Java boundary: `main(args: String[])`, `byte[]` binary I/O, and varargs. Use `args.toList` to cross over |
| `foreach (x : list)` | `foreach x: Type in list { }` - different syntax |
| `for (k, v) in map` | `foreach (k, v) in map { }` - map entries; also records, lists and arrays, with any number of names: `foreach (x, y, z) in points { }` |
| `val (a, b) = pair` unsupported? | ✓ correct - destructures records positionally (and Map.Entry, and a List or array by index: `val (yes, no) = xs.partition { ... }`, `val (k, v) = line.split("=", 2)`); `val (first, rest...) = xs`; `var (x, y) = ...` for mutable |

### Literals

| Wrong | Correct (Onion) |
|-------|-----------------|
| `0` for long | `0L` - explicit `L` suffix required for Long |
| `0.0` for float | `0.0f` / `0.0F` - `f`/`F` suffix for Float, `d`/`D` for Double (both cases accepted) |
| `new Double(1.5)` / `new Integer(3)` | `Double`/`Int` are primitives - just write `1.5`; boxing into Object/Number slots is automatic; wrapper classes are `JDouble`/`JInteger`/... |
| `"str" + 123` | ✓ correct - auto string conversion |

### Inheritance & Interfaces

| Wrong | Correct (Onion) |
|-------|-----------------|
| `class A : B` (retired Onion syntax) | `class A extends B` - `extends` for a superclass |
| `class A <: I` (retired Onion syntax) | `class A conforms I` - `conforms` for interfaces |
| `class A implements I` (Java) | `class A conforms I` |
| `class A extends B implements I` (Java) | `class A extends B conforms I` - combine both |
| `class A conforms I, J` | ✓ correct - comma-separated |
| `new Counter() { public void add(int n) { } }` (Java) | `new Counter { var sum: Int = 0; def add(n: Int): void { sum += n } }` - implements an interface or extends a class on the spot; the members are `def`, `override def`, `val`, `var`, all public; `this` is the new object. Inside a condition, parenthesize it |
| `def conforms(..)` rejected as a keyword? | ✓ correct - `conforms` is a **soft** keyword; only the supertype position treats it specially |

### Records

| Wrong (Java style) | Correct (Onion) |
|--------------------|-----------------|
| `record Point { int x; int y; }` | `record Point(x: Int, y: Int)` - constructor-style |
| `data class Point(val x: Int, val y: Int)` (Kotlin) | `record Point(x: Int, y: Int)` - no `val`/`var` in the component list |
| `case class Point(x: Int, y: Int)` (Scala) | `record Point(x: Int, y: Int)` - same idea, no `val`/`var` in the component list |
| `point.x` for record field | `point.x()` - record fields are methods (need parens) |
| `point.copy(y=9)` unsupported? | ✓ correct - named partial copy, `copy()` clone, positional all work |
| a helper type as a separate top-level class (or Java's `static class Inner`) | `class Parser { public: record Result(n: Int); enum Mode { STRICT, LOOSE } }` - a class, record, enum or interface body may declare `class`/`record`/`interface`/`enum` types (in an interface they are public: `sealed interface Res { record Ok(v: Int) conforms Res }`). `Result` inside the host, `Parser.Result` outside (JVM `Parser$Result`). Always static: no outer instance, no host type parameters. A type in a `private:` section (or before the first section) is nameable only inside the outermost enclosing type (E0015) |
| record with methods? | `record Fraction(num: Int, den: Int) { public: def plus(o: Fraction): Fraction = ...; static def of(...) ... }` - a record may carry a `{ access-section* }` body (instance/static/operator methods, private helpers); methods see the generated accessors. Also works on a generic record implementing a generic interface (`record Foo[T](v: T) conforms Bar[T]`) |
| `enum Planet(mass: Double) { MERCURY(3.3) }` | ✓ correct - data-carrying enums; `mass()` accessor, `values()`/`valueOf()` work |
| ADT / sum-of-products enum? | `enum Shape { case Circle(radius: Double); case Square(side: Double); case Origin; public: def area(): Double = this match { case c: Circle => ...; case o: Origin => 0.0 } }` - `case`-keyword cases each carry their own fields; desugars to a sealed interface + one record per case, so `match` exhaustiveness (E0042) applies. Singleton case = zero-field record via `new Origin()`. A `case`-enum is a sealed hierarchy, not a `java.lang.Enum` (no `values()`/`ordinal()`); mixing shared params with `case` cases is an error |
| generic ADT enum? | `enum Opt[T] { case Some(value: T); case Nothing }` - type parameters flow onto the generated sealed interface and each case record. A type pattern recovers the scrutinee's type argument, so matching `Some` out of an `Opt[String]` binds `Some[String]` and `s.value()` is a `String`. A *homogeneous* enum cannot take type parameters (it becomes a `java.lang.Enum`) |
| `case Ping(id: Int) derive!(Json)` / `case Leaf { def f() ... }` / `case X(...) from re"..."` | a `case` takes no body or clauses (syntax error with a hint). Declare that case as a record beside the enum instead: `record Ping(id: Int) [from re"..."] [derive!(Json)] conforms Msg { public: def ... }` (methods under `public:`). For a generic enum, repeat its type parameters: `record Some[T](value: T) conforms Opt[T]`. It joins the sealed set, so `match` must still list it (E0042) |
| validate a record's components (Java's compact constructor) | `record Interval(lo: Int, hi: Int) { public: def this { if lo > hi { throw ... } } }` - one `def this` with no parameters and no `return`; it runs before the components are stored, and assigning to one changes what is stored. Any other `def this` in a record is E0089 |
| match `onion.Result`/`Option`/`Outcome` by case? | `r match { case o: Result.Ok => o.value(); case e: Result.Err => e.error() }` (likewise `Option.Some`/`Option.None`, `Outcome.Ok`/`Outcome.Bad`) - records nested in sealed interfaces: matched by type or destructured (`case Result.Ok(v) => v`, or just `case Ok(v) =>`, `case None =>`), bound at the scrutinee's type arguments, exhaustive with every case |
| derive a parser from a record by hand | `record R(...) from re"..."` - synthesizes `R::parse(s): R?` (anchored, null on no-match/convert-fail) and `R::parseAll(text): List` |
| need every parse failure, not just `null`, or more than one named boundary per record? | `record R(...) { shape name = re"..." }` - synthesizes `R::name(): onion.Shape[R]`; `.parse(s)` returns an `Outcome[R]` (a value, or every reason there is not one, via `Defect`) and `.print(v)` renders back when invertible. A record may carry several `shape` clauses (also `shape name = json`/`config` for a non-regex format); coexists with `from re"..."` |
| a list or nested object in a `shape doc = json` record? / a JSON Schema for LLM structured output? | `record S(tags: List[String], owner: Action, acts: List[Action], note: String?) { shape doc = json }` - a json, yaml or toml shape (regex/config do not, E0061 naming the clause) also reads a record `R` that declares its own (read through its first one), `List[T]`, `Set[T]`, `Map[String, T]`, and `T?` (key absent or null); defects carry paths like `acts[2].owner`. `S::doc().jsonSchema()` returns the JSON Schema text (closed objects, `required` = non-nullable components); `hasJsonSchema()` is true only for json shapes |
| JSON that is one of several objects (a tagged union)? | `enum Event { shape doc = json; case Renamed(title: String); case Closed }` - `{"type":"Renamed","title":"..."}`; the clause stands before the first `case`, only `json` (else E0122), not on a generic or `case`-less enum; nests in a record's json shape; `api.typescript()` writes a union, `jsonSchema()` an `anyOf` |
| serialize a record by hand (JSON/YAML) | `record R(...) derive!(Json, Yaml)` - macro-derives `R::fromJson`/`toJson`/`fromYaml`/`toYaml` over a shared `toMap`/`fromMap` core; `r.toJson()` calls `R::toJson(r)` (also `toYaml`, `toMap`); components are scalars, enums, `java.time` values, `BigDecimal`, `UUID`..., and `T?` (else E0062), unknown marker E0063; coexists with `from re"..."` |
| test a record in a separate suite / `law` and `example` clauses (retired) | a contract predicate among the record's methods: `static def roundtrip(p: Pt): Boolean ensures result = Pt::parse(Pt::format(p)) == p` - runs at build time; with parameters it is tried on samples, without it is one claim; a false one is E0113 (with a counterexample). A block body ends with `return` or its last expression |

### Lambdas & Functions

| Wrong | Correct (Onion) |
|-------|-----------------|
| `x -> x * 2` | ✓ correct where an expected function type exists (`val h: Int -> Int = x -> x * 2`, a call argument); with none, an untyped param is E0052. Expression bodies work too |
| `(x) -> expr` | ✓ correct - param types inferred from the expected function type |
| `def f(): Int { 5 + 10 }` without `return` rejected? | ✓ correct - the last expression of a method's body is its value, as in a lambda (also through `if`/`else`, `match`, `try`); `return` gives one earlier; a path that ends without a value is E0067 |
| a helper function inside a method? | `def fact(k: Int): Int { ... }` in a block - a local function: sees the locals around it, may call itself, is a function value (`val f: (Int) -> Int = fact`). Parentheses required; no default values, varargs or type parameters |
| `lambda x: x * 2` (Python) | `(x) -> x * 2` - no `lambda` keyword, use an arrow lambda |
| `func(arg)` for lambda | ✓ correct - function values are called directly |
| lambda as `Runnable`/`Comparator` | ✓ correct - SAM conversion to Java functional interfaces |
| `Int -> Int` | ✓ correct - single param function type |
| `(Int, Int) -> Int` | ✓ correct - multi-param function type |
| `f as (Int -> Int)` | ✓ correct - a function type may be parenthesized |
| `pairs.map { (a, b) -> a + b }` rejected? | ✓ correct - `(a, b)` takes ONE value apart (a record, `Pair`, `Map.Entry`, list or array; `_` ignores a part; also `fold(0) { acc, (a, b) -> ... }`). A method that passes two values, as a map's own do, wants `{ k, v -> ... }`; mixing them up is E0101 with a hint |
| `list.map { x => x * 2 }` | `list.map { x -> x * 2 }` - the trailing-lambda arrow is `->` too; `=>` only ends a `match` case (`case 1 => ...`); lambdas and function types always use `->` (`(x) -> e`, `{ x -> e }`, `Int -> Int`) |
| `Future::async(() -> { return compute(); })` | `Future::async { compute() }` - a trailing lambda attaches to a static call too, with no empty `()` in between; with no parameters it needs no arrow (`{ -> body }` also works), and the block's last expression is its value. In a condition position (`if c {`, `while c {`, `foreach x in xs {`, `match v {`, the `for` header) a bare `{` is still the statement block; parenthesize the call (`if (f { 1 }) == 1 {`) to pass a lambda there |
| `stream().map().collect()` | `list.map { ... }.filter { ... }` - List/Iterable/arrays have builtin extension pipelines |

### Method Calls

| Wrong | Correct (Onion) |
|-------|-----------------|
| `obj.method()` always | `obj.method` - parens optional for no-arg methods |
| `str.equals(other)` | `str == other` - `==` works for strings (value equality) |
| `str1 == str2` reference check | `str1 === str2` - use `===` for reference |

### Exceptions

| Wrong (Java style) | Correct (Onion) |
|--------------------|-----------------|
| `throw new Exception();` | `throw new Exception("msg")` - same syntax |
| `try { } catch { } finally { }` | ✓ correct - finally is supported |
| `using r = expr { }` | `try (val r = expr) { }` - try-with-resources; multiple via `;`, closed in reverse order |
| `with expr as r { }` (Python) | `try (val r = expr) { }` - try-with-resources, same as above |
| `catch (Type e)` | `catch e: Type` - no parens, type after colon |

### Tools, capabilities and effects

| Wrong | Correct (Onion) |
|-------|-----------------|
| bare `readText(p)` / `get(url)` / `now()` / `exit(1)` | **Do not resolve** — the default static imports cover only pure classes. Qualify (`Files::readText`) or import explicitly: `import { onion.Files::*; java.lang.System::exit }`. Bare `println` still works (`onion.IO` is the one exception) |
| a CLI function with hand-rolled arg parsing | `tool name(args) [: T] [requires { caps }] { body }` — a top-level tool; a script whose top level declares tools (and has no `main`) IS a CLI: `--help`, `--contract` (machine-readable JSON), `--plan` (dry run showing bound effects, executing nothing) all derive from the declaration. In a project, a tool-only source is the `onion run` entrypoint (`onion run -- --plan ...`) |
| `-classpath` to give a script a Maven library | `//> using dep "g:a:v"` (plus optional `//> using repository "url"`) in the script's leading comment block, before any code — resolved like a project's `[dependencies]` and cached per directive set; exact versions only; no lock file (use a project for reproducible transitives) |
| undeclared side effects in a tool | E0077 at the call site — the body's effects are inferred transitively and checked against `requires { read(src), write(dst), console, unknown }`. Overclaiming is E0078; a bad capability is E0079. An unlisted Java call is `unknown` and must be admitted explicitly |
| `shape doc = json` when you need comments preserved | `shape doc = config` — a LOSSLESS shape over commented `key = value` files: `parseLossless` keeps a `Residue` (comments, spacing, key order, unknown keys, value spellings), `r.edit { v -> v.copy(port = 9090) }.render()` rewrites exactly one value slot |
| implementing a custom format ad hoc | `class MyShape conforms Shape[T]` — user-written shapes get the combinators and Outcome/Defect for free; the build samples `parse(print(v)) == v`, and a value that does not come back is E0114 (override `printable` to say which values it can print) |
| hope that a loop or a method is right | `def root(n: Int): Int requires n >= 0 ensures result * result <= n { ... while c invariant r * r <= n { ... } }` - proved for every input; `@Verified` on a class refuses a gap in its specification (`@Loose` on a method allows one) |
| a claim only checkable inside a record | top level: `def addsUp(): Boolean ensures result = f(2) == 4` — a contract predicate, run at build time as in a record; false is E0113 |
| `--effects` unknown | `onionc --effects` / `onion --effects file.on` prints every method's inferred effect set (`read write net exec env clock rand console unknown`; empty = `pure`) |

### Miscellaneous

| Wrong | Correct (Onion) |
|-------|-----------------|
| `null` check with `== null` | ✓ correct - works as expected |
| `a == b` where `a` may be null (`T?`, `m[key]`, a Java result) | ✓ correct - null-safe value equality (java.util.Objects.equals): both-null is equal, one-null is not, else `equals()`; no null-check needed first |
| `&&`, `\|\|` operators | ✓ correct - same as Java |
| `!condition` | ✓ correct - same as Java |
| `a ? b : c` ternary | Not supported - use `if/else` expression |
| `a ?? b` nullish coalescing (JS) | `a ?: b` - use the Elvis operator instead |
| `typeof x` (JS/Python) | `x is Type` - check a value's type with the `is` operator instead |
| `a.add(b).multiply(c)` on `BigDecimal`/`BigInteger` | `(a + b) * c` - `+ - * / %` and unary `-` work, also with an `Int`/`Long` on the right; a `Double` there is E0001 |
| `operator fun plus` (Kotlin) | `def plus(o: T): T` - `+ - * / %` map to plus/minus/times/div/rem on the left operand |
| `a.compareTo(b) < 0` for Strings/dates | `a < b` - `<` `<=` `>` `>=` work on any non-null `Comparable` via `compareTo` |
| String templates `$var` or `${expr}` | `"text #{expr}"` - use `#{}` syntax |
| `self.x` (Python/Swift/Rust) | `this.x` - `self` is retired (E0117); `onion migrate` rewrites it |
| Reserved word as identifier | `` `class` `` - use backticks to escape keywords; not needed for `type`, `record`, `instance` and `forward` where no declaration follows, nor after `.`, `::` and `def` (`p.or(q)`) |
| `println("Hi")` | ✓ correct - top-level function, or `IO::println` |
| `Pattern.compile("\\d+")` | `re"\d+"` - raw regex literal (no double escaping) |
| `new File(p).read...` | `file"path".text()` / `.lines()` / `.csv()` / `.json()` - resource literal (dynamic: `file(p)`) |
| `xs.contains(x)` only? / `x not in xs` (Python) | `x in xs`, `x !in xs` - means `contains`; on a map it asks for the key, also works on ranges and strings |
| `x.let { f(it) }` (Kotlin) | `x \|> f` - pipeline injects x as f's first argument; `x \|> { v -> v + 1 }` calls a lambda with it; for a `T?`, `x?.let(f)` or `x?.let { v -> ... }` calls it only when there is a value |
| `when (s) { matches(...) }` | `case re"(\d+)" (n) =>` - regex match pattern, compile-time checked |
| manual `args` parsing in main | `def main(name: String, n: Int = 1)` - auto-CLI derives flags/usage from the signature; `files: List[String]` takes the arguments left, `tags: List[String] = []` is a flag that may be repeated (a `tool` too) |

## Known Limitations

- The compiler enforces a no-crash / no-miscompile bar via a mutation fuzzer, a crash-reproducer corpus, and codegen-correctness tests; if you do hit a crash or miscompilation, please file a minimal repro (examples in `run/` are verified to work)
- Generics are erasure-based (no reified type info; type arguments are invariant, except that `Option`, `Result`, `Outcome`, `Future`, `Pair` and function types vary with what they hand out); nullability of type parameters is tracked at compile time (bare `[T]` is nullable, `[T extends B]` is non-null, Java type variables are platform)
- Diagnostics are still improving; some errors may be reported later in the pipeline than ideal
- Tail call optimization covers direct and mutual self-recursion (not general continuation-passing style)
- Inference is local to one call (no global unification): the arguments of a call settle its type arguments together, and a lambda waits for the others; annotate the target when a later statement should determine it

## Entry Points for Execution

When using the `onion` command, the entry point is determined by:
1. A main method if there is an explicit class definition and it has the main method
2. The main method of the class on the top
3. Otherwise, the first statement on the top