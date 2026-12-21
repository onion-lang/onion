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

Onion is a statically-typed, object-oriented programming language that compiles to JVM bytecode. Originally written in Java, it has been rewritten in Scala (except the parser, which uses JavaCC).

**Configuration:**
- Scala version: 3.3.7
- Java version: 17
- SBT version: 2.0.6 (`project/build.properties`)
- Main dependencies: ASM 9.8 (bytecode), JavaCC 5.0 (parser), ScalaTest 3.2.19 (testing)

## Build Commands

- **Compile project**: `sbt compile`
  - Automatically regenerates parser from `grammar/JJOnionParser.jj` if modified
- **Run tests**: `sbt test`
- **Run single test suite**: `sbt 'testOnly *HelloWorldSpec'`
- **Package JAR with dependencies**: `sbt assembly` (creates `onion-<version>.jar`)
- **Create distribution package**: `sbt dist` (creates ZIP with lib/, bin/, run/, onion.jar in target/)
- **Run Onion script**: `sbt 'runScript path/to/script.on [args]'`
- **Start REPL**: `sbt repl`
- **Clean build**: `sbt clean`
- **Build/test a battery** (optional library under `batteries/`, e.g. `onion-llm`): `sbt llm/test`, `sbt llm/publishM2` - the root project never aggregates or depends on a battery, so these never affect `sbt assembly`/`dist`/`test` or the size of `onion.jar`
- **Scala console**: `sbt console`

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
- `--contracts <off|check|runtime>` - Accept contract clauses (`requires`/`ensures` on a method, `invariant`/`history` in a class) and check them statically; a preview feature (RFC #2557), on by default (`check`), and with `off` a clause is an error rather than being ignored. `runtime` also guards each `requires` clause (it throws `onion.ContractViolation`); `verify` is reserved and refused
- `--print-classpath` - `onionc` only: print the classpath to run its output with (`-d` dir or `.`, then `-classpath`, then the jars the files' `//> using dep` directives resolve to), platform-separated on stdout, and exit without compiling
- `--stacktrace` - Print the raw JVM trace for an uncaught runtime error (the default is a diagnostic-style report with the script's own frames only)
- `ONION_DAEMON=1` (environment) - `onionc` and `onion script.on` compile through a resident daemon (`onion.tools.daemon`), started on first use; a script's classes come back and run in the caller's process; falls back to in-process compilation when the daemon cannot be reached. `java -cp onion.jar onion.tools.daemon.DaemonClient stop|status` controls it
- `ONION_CONSOLE_ENCODING=auto|native|utf-8` (environment) - the launchers' stdout/stderr encoding (`onion.tools.ConsoleEncoding`). `auto` (default): on Windows a stream that is not a console (pipe, file, mintty) is written in UTF-8 and a console keeps its code page; other OSes unchanged. Stdin likewise: `onion.IO` decodes a pipe/file as UTF-8 and a Windows console in its code page (launcher-set `onion.stdin.encoding`; UTF-8 without a launcher). `onion.Files`/`file"…"` text is always UTF-8. Source files default to UTF-8 (`-encoding` overrides)

## High-Level Architecture

The Onion compiler is a **multi-phase pipeline compiler** following the classic compiler architecture:

### Compilation Pipeline

```
Source Files (.on)
    ↓
[1] Parsing (hand-written fast path, JavaCC fallback) → Untyped AST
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
Class Loading & Execution
```

### Core Compiler Phases

All phases extend `Processor[A, B]` trait and can be composed using `andThen()`:

1. **Parsing** (`src/main/scala/onion/compiler/Parsing.scala`)
   - Fast path: the handwritten recursive-descent parser, written in Onion
     (`src/main/onion-late/onion/compiler/parser/OnionFastParser.on`, reached through
     `parser/OnionParser.scala`), over the handwritten lexer (`parser/OnionLexer.scala`, whose scanner is written in Onion:
     `src/main/onion/onion/compiler/parser/OnionScanner.on`); it must produce the same AST as the JavaCC
     parser for every accepted program, and gives up (`OnionParser.Fail`) on anything else
   - Fallback and specification: the JavaCC-generated parser from `grammar/JJOnionParser.jj`
     (parser class `JJOnionParser`, auto-generated in `sourceManaged/`) re-parses what the fast
     path rejects and owns error recovery, expected tokens and syntax hints. **A grammar change
     must be mirrored in `OnionFastParser.on`**; `-Donion.parser.javacc=true` disables the fast path
   - Converts source text → Untyped AST (`AST.scala`)
   - Uses `ASTBuilder.scala` to construct AST from parser tokens

2. **Rewriting** (`src/main/onion-late/onion/compiler/rewrite/OnionRewriting.on`, written in Onion)
   - Reached through `rewrite/RewritingPhase.scala`; `Rewriting.scala` (Scala) is its stand-in in the
     build step that compiles it and **must be changed with it** (`RewritingParitySpec`;
     `-Donion.rewriting=check` runs both, `=scala` forces the stand-in)
   - AST transformation and normalization
   - Simplifies complex constructs
   - Output: Normalized untyped AST

3. **Type Checking** (`src/main/scala/onion/compiler/Typing.scala` + `typing/` package - largest component)
   - `Typing.scala` is a thin facade/orchestrator; the implementation lives in
     `src/main/scala/onion/compiler/typing/` (~60 focused classes)
   - Four sequential passes over all compilation units:
     1. `TypingHeaderPass` - registers classes/interfaces/records/enums/aliases
     2. `TypingOutlinePass` - members, inheritance, type parameters
     3. `TypingBodyPass` - types method/constructor bodies (delegates to
        `MethodCallTyping`, `OperatorTyping`, `ControlExpressionTyping`,
        `SelectExpressionTyping`, `TryExpressionTyping`, `ClosureTyping`, etc.)
     4. `TypingDuplicationPass` - duplicate/erasure-collision detection
   - State: global registries in `typing/session/TypingGlobalState`; per-unit
     mutable state in `typing/session/TypingUnitContext` (switched by `TypingSession.activate`)
   - Type inference, method resolution with overloading, access control
   - Key supporting files:
     - `ClassTable.scala` - Class symbol table
     - `LocalContext.scala` - Local variable environments
     - `SemanticErrorReporter.scala` - Error collection
   - Output: Typed AST (`TypedAST.scala`)

4. **Tail Call Optimization** (`src/main/onion-late/onion/compiler/optimization/OnionTailCallOptimization.on`, written in Onion)
   - `optimization/TailCallOptimization.scala` (Scala) is its stand-in in the build step that compiles it and
     **must be changed with it** (`TailCallParitySpec`; `-Donion.tco=scala` forces the stand-in)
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
   - `optimization/MutualRecursionOptimization.scala` (Scala) is its stand-in, **to be changed with it**, forced by the same `-Donion.tco=scala`
   - Runs after Tail Call Optimization, as a separate phase
   - Opt-in: converts a group of `@TailRecursive`-annotated methods that call each
     other (mutual recursion, detected as a strongly connected component) into a
     single state-machine method, so the group no longer grows the call stack
   - Warns with `W0016` when a group is annotated but fails to qualify
   - Output: Optimized Typed AST

6. **Code Generation** (`src/main/scala/onion/compiler/codegen/TypedAstCodeGeneration.scala` → `backend/asm/AsmBackend.scala`)
   - **ASM-based bytecode generation**; the implementation lives in `src/main/scala/onion/compiler/backend/asm/AsmCodeGeneration.scala` (the top-level `onion/compiler/AsmCodeGeneration.scala` is a thin compatibility facade)
   - Visitor pattern: `backend/asm/AsmCodeGenerationVisitor.scala`
   - Bytecode utilities:
     - `backend/asm/MethodEmitter.scala` - JVM method generation
     - `backend/asm/LocalVarContext.scala` - Local variable tracking
     - `backend/asm/AsmUtil.scala` - ASM helper functions
   - Output: `CompiledClass` objects (in-memory or file)

### Key Architectural Components

**Orchestration:**
- `OnionCompiler.scala` - Main compiler orchestrator, composes all phases
- Returns `CompilationOutcome` (Success with classes or Failure with errors)

**Entry Points:**
- `onion.tools.CompilerFrontend` - CLI for `onionc` command (compile to .class files)
- `onion.tools.ScriptRunner` - CLI for `onion` command (compile and run in-memory)
- `onion.tools.Shell` - Interactive REPL shell

**Type System:**
- `BasicType` - Primitives (int, long, double, boolean, byte, short, char, float)
- `ClassType` - Reference types
- `ArrayType` - Array types with component tracking
- `NullType` - Null literal type
- `OnionTypeConversion.scala` - Type conversion logic

**Symbol Tables & Environments:**
- `AbstractTable.scala`, `OrderedTable.scala`, `MultiTable.scala` - Symbol storage
- `LocalBinding.scala`, `ClosureLocalBinding.scala` - Variable bindings
- `LocalFrame.scala`, `LocalScope.scala` - Scope management
- `environment/ClassFileTable.scala` - Caches loaded class metadata

**Error Handling:**
- `CompileError.scala`, `SemanticError.scala` - Error types
- `SemanticErrorReporter.scala` - Error collection and reporting
- `CompilationReporter.scala` - User-facing error formatting

**Runtime Support:**
- `onion/Function0.java` through `Function10.java` - Function interfaces for closures
- `onion/IO.java` - I/O utilities for Onion programs
- `OnionClassLoader.scala` - Custom class loading for compiled classes

**Standard Library** (`src/main/java/onion/`):
- `IO` - Console I/O (println, readLine)
- `Strings` - String utilities
- `Rand` - Random number generation (nextInt, nextLong, nextDouble, nextBoolean, shuffle, uuid)
- `Assert` - Testing assertions (isTrue, equals, notNull, fail)
- `Timing` - Time measurement (nanos, millis, measure, time, sleep)
- `Files` - File operations
- `DateTime` - Date/time utilities
- `Json` - JSON parsing/serialization
- `Http` - HTTP client; `Http::request(method, url).header(..).body(..).timeoutSeconds(n).send()` returns `Result[Http.Response, Http.HttpFailure]` (any status, 4xx/5xx included, is `Ok`; no response is `Err` with `kind()` `"timeout"`/`"connect"`/`"io"`); `sendOrThrow()` throws instead
- `Regex` - Regular expressions
- `Option`, `Result`, `Future` - Functional types
- `Db` - JDBC access (connect, query, update, transactions)
- `Archive` - Zip/gzip creation and extraction
- `Concurrent` - Thread pools, counters, locks, channels
- `Net` - TCP sockets (connect, listen)
- `Server` - Minimal HTTP server (routing, request/response)
- `Proc` - Subprocess execution (run, capture)
- `Args` - Command-line argument parsing
- `Cli` - Lower-level runtime behind auto-CLI (spec-string parsing, typed conversion, usage text)
- `Colls` - Collection factories and pipelines (map/filter/fold, chunked/windowed, sumBy/maxBy)
- `Text` - Console text layout (wrap, indent, aligned tables)
- `OnionMath` - Hyperbolic trig, safe rounding/clamping, random Double
- `Stats` - Numeric aggregation (sum, average, median, stddev)
- `Format` - Locale-independent formatting (grouping, byte sizes, durations)
- `Yaml`, `Csv` - YAML and RFC 4180 CSV parsing/serialization
- `Config` - Dot-notation config access over parsed JSON
- `Codec` - Base64/hex/URL encoding and decoding
- `Hash` - Cryptographic and checksum digests (md5, sha256, ...)
- `Outcome`, `Defect` - Reading external data: a value, or every reason it could not be read
- `Origin` - Where a value came from, in the text it was read out of
- `Shape`, `Shapes` - Bidirectional correspondence between external text and a typed value
- `Scalars` - Strict scalar parsing for boundary derivations
- `Range` - The runtime type behind `a..b`/`a..<b` range literals, `Iterable[Int]`
- `FileResource`, `HttpResource` - The objects behind the `file"…"`/`http"…"` literals: bundle a path/URL with its read/write or request operations
- `Resources` - The default-imported factory functions (`file`, `http`, `re`) backing the `file"…"`/`http"…"`/`re"…"` literals; the literal and the bare function call are exactly equivalent
- `Lossless`, `Residue` - Round-trip-preserving lens pair for lossless shape parsing (`parseLossless`/`printLossless`)
- `ConfigShape` - The `Shape[T]` backing `shape name = config`: a lossless shape over commented `key = value` documents
- `ToolCli` - The runtime dispatch behind a top-level `tool` declaration's synthesized `main` (`--help`, `--contract`, `--plan`, flag/positional parsing)
- `Format`, `Stats`, `Hash`, `Text`, `Assert`, `OnionMath`, `Codec`, `Scalars`, `Strings`, `Rand`, `Timing`, `Resources`, `Csv`, `Regex`, `Archive`, `HttpResource`, `ContractViolation` and `Residue` are written in Onion too (`src/main/onion/onion/*.on`, `module onion`). The build compiles them first with the seed, a compiler checked in at `bootstrap/seed/onion-seed.jar` (stage 0; `sbt updateSeed` refreshes it), so Java and Scala call them like any class; such a source may only use what the seed compiles, and only the Java library methods it has. The seed also compiles `src/main/onion-late` (compiler parts in Onion) against the build's Scala classes. Plan: `docs/design/self-hosting.md`
- An `Iterable`'s, a `Map`'s and a `Set`'s methods, and a `List`'s `sort`/`groupBy`/`countBy`, are written in Onion: `src/main/onion/onion/prelude/Prelude.on` (they replaced `Iterables`, `Maps`, `Sets`)

**Batteries** (`batteries/<name>/`, e.g. `batteries/llm/`): optional libraries published as
their own Maven artifact next to (never inside) `onion.jar`; a script pulls one in with
`//> using dep "org.onion-lang:onion-<name>:<version>"`, a project with `[dependencies]`.
Built/tested by sbt subproject name (`sbt llm/test`), documented separately under
`docs/batteries/` (en) and `docs/ja/batteries/` (ja). The first one, `onion-llm`
(`batteries/llm/src/main/java/onion/llm/Llm.java`), calls Claude through the Anthropic
Messages API and reads the answer back as a `Shape`-typed record.

## Testing

**Framework:** ScalaTest 3.2.19

**Test Location:** `src/test/scala/onion/compiler/tools/`

**Base Class:** Tests extend `AbstractShellSpec` for integration testing

**Locale-independence (IMPORTANT):** error messages are bilingual (`errorMessage.properties` / `errorMessage_ja.properties`), resolved from the JVM default locale. The release CI runs in an **English** locale while local dev is often `ja_JP`. Assert on error **codes** (`E0002`, `E0069`), `Shell.Failure(-1)`, or locale-agnostic substrings — never on localized message text like `"重複"` alone, or the test passes locally but fails only in CI.

**Running the suite (sbt 2.0.6 — two traps):**

```bash
sbt shutdown && sbt -Duser.language=en testFull    # then repeat with =ja
```

1. **`test` is incremental.** In sbt 2 it delegates to `testQuick`, so a second run with no
   source change reports `No tests to run` and exits 0. Use `testFull` to actually run everything.
2. **`-D` only reaches a *fresh* server.** The sbt server persists between invocations, so
   passing `-Duser.language=ja` to a server already started under `en` silently does nothing
   (`java.util.Locale.getDefault()` still reports the old one). `sbt shutdown` first.

CI is unaffected by both: the incremental state lives in `target/`, which `setup-java`'s
`cache: 'sbt'` does not cache, so every CI run starts cold and runs the full suite.

**Heap size:** `.github/workflows/scala.yml` runs CI with `SBT_OPTS="-Xmx10G -XX:+UseG1GC -Xss16m"`.
Match that locally — `-Xmx4G` reliably OOMs in `MutationFuzzSpec` (a heavy mutation-fuzzing
test) even on an otherwise-clean `main` HEAD, which looks like a test failure but is only
an under-provisioned heap:

```bash
SBT_OPTS="-Xmx10G -XX:+UseG1GC -Xss16m" sbt -Duser.language=en testFull
```

**Test Suites:**
- `HelloWorldSpec.scala` - Basic output
- `FactorialSpec.scala` - Recursion
- `StringInterpolationSpec.scala` - String features
- `BreakContinueSpec.scala` - Control flow
- `ImportSpec.scala` - Module system
- `BeanSpec.scala` - OOP features
- `ForeachSpec.scala` - Iteration
- `CompilationFailureSpec.scala` - Error handling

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

## Parser Grammar Modification

If modifying the parser grammar (`grammar/JJOnionParser.jj`):
1. Edit the JavaCC grammar file
2. Run `sbt compile` - parser will auto-regenerate
3. Generated parser appears in `target/out/jvm/scala-3.3.7/onion/src_managed/main/java/onion/compiler/parser/` (sbt 2 layout)

## Important Code Locations

- **Main compiler logic**: `src/main/scala/onion/compiler/`
- **Optimizations**: `src/main/scala/onion/compiler/optimization/`
  - `TailCallOptimization.scala` - Tail recursion → loop transformation
  - `MutualRecursionOptimization.scala` - `@TailRecursive` mutual-recursion group → state machine
- **Parser grammar**: `grammar/JJOnionParser.jj`
- **Runtime library**: `src/main/java/onion/` (Java), `src/main/onion/onion/` (Onion)
- **Batteries (optional libraries)**: `batteries/` (e.g. `batteries/llm/`)
- **Tools (CLI)**: `src/main/scala/onion/tools/`
- **Tests**: `src/test/scala/onion/compiler/tools/`
- **Test programs**: `src/test/run/` (example Onion programs)
- **Build config**: `build.sbt`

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

// select (pattern matching on values)
select value {
case 1, 2, 3: ...
case 4: ...
else: ...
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

// Method reference (static)
Type::methodName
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
// No space allowed: the identifier and the string fuse into one token, so
// `sql "SELECT 1"` (space) is a syntax error, not `sql("SELECT 1")` — unlike a
// trailing lambda, where whitespace before `{` is fine.
def sql(q: String): String = "[SQL] " + q.trim()
val query = sql"SELECT * FROM t"             // -> sql("SELECT * FROM t")

// Regex literals are first-class select patterns (ANCHORED match, compile-time
// checked: bad pattern = E0059, group/binding count mismatch = E0060):
select request {
  case re"GET (\S+) HTTP/(\S+)" (path, ver): handleGet(path, ver)
  case re"PING": pong()
  else: bad()
}

// Pattern-attached records: `from re"..."` derives a typed parser from the shape.
// `from` is a soft keyword (only before a regex literal). One group per component;
// supported component types: String/Int/Long/Double/Float/Boolean/Short/Byte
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
| `switch value { case 1: }` | `select value { case 1: }` - use `select` not `switch` |
| `case s: String:` (Java/Scala pattern) | `case s is String:` - type patterns use `is`; sealed exhaustiveness (E0042) applies |
| `case o is Result.Ok:` (nested Java type) unsupported? | ✓ correct - a type pattern names a nested Java class with dots (`Result.Ok`, `onion.Outcome.Bad`, `Map.Entry`, deeper `a.B.C.D`); the binding recovers the scrutinee's type arguments, and a Java `sealed ... permits` scrutinee gets E0042 exhaustiveness too. Java records are matched by type only: `case Ok(v)` destructuring is for Onion records |
| `case Add(l, n is Num):` nested type pattern? | ✓ correct - type patterns nest inside destructuring, and the binding is usable at the narrowed type; also works for a non-record component (`case Wrap(s is String)`) |
| `case Circle(r):` unsupported? | ✓ correct - record destructuring patterns work, also `case x when guard:` |
| `for (int i = 0; ...)` | `for var i: Int = 0; ...` - no parentheses |
| `for i in 0..10` (other langs) | `foreach i in 0..10` - ranges: `a..b` inclusive, `a..<b` exclusive; the element type is inferred (`foreach i: Int in ...` also works) |
| `for (const x of arr) { }` (JS/TS) | `foreach x: Type in arr { }` - no `for (... of ...)` |
| `i += 1`, `i -= 1`, `i++` | ✓ correct - compound assignment and `++`/`--` work as statements |
| `while (x = read()) != null` | ✓ correct - assignment in condition with parens |

### Methods & Classes

| Wrong (Java/Scala style) | Correct (Onion) |
|--------------------------|-----------------|
| `public ClassName() { }` | `def this { }` - constructor uses `def this` |
| `class Point(val x: Int, val y: Int)` | ✓ correct - primary constructor; val/var params become public fields, plain params feed `: Super(args)` |
| `public ClassName(x: Int) { }` | `def this(x: Int) { }` - with params |
| `catch (e: Exception) { }` | `catch e: Exception { }` - no parentheses |
| `public void method()` | `public: def method(): void` - section-based access |
| `String name;` (field/local) | `var name: String` (or `val`) - type comes after the name, via `val`/`var` |
| `def method(): T { }` | `def method: T { }` - parentheses optional if no params |
| `@Override void method()` | `override def method(): void` - keyword not annotation |
| `fun String.twice()` (Kotlin) | `extension String { def twice() { } }` - extension block |
| `extension List[T] { ... }` (T not declared) | `extension[T] List[T] { def second(): T = this[1] }` - a block declares its type parameters after the keyword (`extension[K, V] Map[K, V]`, bounds as in a class: `[T extends Comparable[T]]`); they are in scope for the receiver and every method and are inferred from the receiver at the call. Undeclared, `T` is an ordinary type reference: E0003. `extension List[Int] { ... }` extends one concrete instantiation (`extension List[String]` alongside it is fine); beside `extension[T] List[T]` or `extension List` a call on a `List[Int]` is ambiguous (E0006) |
| `Colls::rangeWithStep(0, 10, 3)` / a loop over `m.entrySet()` / a loop to turn an `Int[]` into a list | `(0..<10).step(3)`, `m.toList` (a `List[Map.Entry[K, V]]`), `arr.toList` - prelude extension methods, written in Onion and visible without an import; your own `extension` of the same name wins |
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
| stdlib returning an array? | No - the standard library takes and returns `List`, never arrays (`Strings::split`, `Regex::findAll`, `Files::readLines`, `Rand::shuffle`, `Http` headers/params, `Future::all`). Arrays appear only at the Java boundary: `main(args: String[])`, `byte[]` binary I/O, and varargs. Use `args.toList` to cross over |
| `foreach (x : list)` | `foreach x: Type in list { }` - different syntax |
| `for (k, v) in map` | `foreach (k, v) in map { }` - map entry destructuring |
| `val (a, b) = pair` unsupported? | ✓ correct - destructures records positionally (and Map.Entry, and a List by index: `val (yes, no) = xs.partition { ... }`); `var (x, y) = ...` for mutable |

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
| ADT / sum-of-products enum? | `enum Shape { case Circle(radius: Double); case Square(side: Double); case Origin; public: def area(): Double = select this { case c is Circle: ...; case o is Origin: 0.0 } }` - `case`-keyword cases each carry their own fields; desugars to a sealed interface + one record per case, so `select` exhaustiveness (E0042) applies. Singleton case = zero-field record via `new Origin()`. A `case`-enum is a sealed hierarchy, not a `java.lang.Enum` (no `values()`/`ordinal()`); mixing shared params with `case` cases is an error |
| generic ADT enum? | `enum Opt[T] { case Some(value: T); case Nothing }` - type parameters flow onto the generated sealed interface and each case record. A type pattern recovers the scrutinee's type argument, so matching `Some` out of an `Opt[String]` binds `Some[String]` and `s.value()` is a `String`. A *homogeneous* enum cannot take type parameters (it becomes a `java.lang.Enum`) |
| `case Ping(id: Int) derive!(Json)` / `case Leaf { def f() ... }` / `case X(...) from re"..."` | a `case` takes no body or clauses (syntax error with a hint). Declare that case as a record beside the enum instead: `record Ping(id: Int) [from re"..."] [derive!(Json)] conforms Msg { public: def ... }` (`from`/`derive!` before `conforms`; methods under `public:`). For a generic enum, repeat its type parameters: `record Some[T](value: T) conforms Opt[T]`. It joins the sealed set, so `select` must still list it (E0042) |
| match `onion.Result`/`Option`/`Outcome` by case? | `select r { case o is Result.Ok: o.value(); case e is Result.Err: e.error() }` (likewise `Option.Some`/`Option.None`, `Outcome.Ok`/`Outcome.Bad`) - Java records nested in sealed Java interfaces: matched by type (no `Result.Ok(v)` destructuring), bound at the scrutinee's type arguments, exhaustive with every case |
| derive a parser from a record by hand | `record R(...) from re"..."` - synthesizes `R::parse(s): R?` (anchored, null on no-match/convert-fail) and `R::parseAll(text): List`; `from` goes before `conforms` |
| need every parse failure, not just `null`, or more than one named boundary per record? | `record R(...) { shape name = re"..." }` - synthesizes `R::name(): onion.Shape[R]`; `.parse(s)` returns an `Outcome[R]` (a value, or every reason there is not one, via `Defect`) and `.print(v)` renders back when invertible. A record may carry several `shape` clauses (also `shape name = json`/`config` for a non-regex format); coexists with `from re"..."` |
| a list or nested object in a `shape doc = json` record? / a JSON Schema for LLM structured output? | `record S(tags: List[String], owner: Action, acts: List[Action], note: String?) { shape doc = json }` - a json shape (only json; regex/yaml/config stay scalar, else E0061 naming the clause) also reads `List[S]` of a scalar, a record `R` that declares its own json shape (read through its first one), `List[R]`, and `T?` (key absent or null); defects carry paths like `acts[2].owner`. `S::doc().jsonSchema()` returns the JSON Schema text (closed objects, `required` = non-nullable components); `hasJsonSchema()` is true only for json shapes |
| serialize a record by hand (JSON/YAML) | `record R(...) derive!(Json, Yaml)` - macro-derives `R::fromJson`/`toJson`/`fromYaml`/`toYaml` over a shared `toMap`/`fromMap` core; scalar components only (else E0062), unknown marker E0063; coexists with `from re"..."` |
| test a record in a separate suite | `record R(...) { law name(p: T) { boolExpr } example { boolExpr } }` - `law`/`example`/`shape` clauses live inside the record's brace-enclosed body, alongside any methods, separated by newlines or spaces (a `;` after a clause is a syntax error); the compiler runs them at build time; a false `example` is E0065, a falsified `law` is E0064 (with a counterexample); makes `parse∘format==id` machine-checked |

### Lambdas & Functions

| Wrong | Correct (Onion) |
|-------|-----------------|
| `x -> x * 2` | ✓ correct where an expected function type exists (`val h: Int -> Int = x -> x * 2`, a call argument); with none, an untyped param is E0052. Expression bodies work too |
| `(x) -> expr` | ✓ correct - param types inferred from the expected function type |
| a helper function inside a method? | `def fact(k: Int): Int { ... }` in a block - a local function: sees the locals around it, may call itself, is a function value (`val f: (Int) -> Int = fact`). Parentheses required; no default values, varargs or type parameters |
| `lambda x: x * 2` (Python) | `(x) -> x * 2` - no `lambda` keyword, use an arrow lambda |
| `func(arg)` for lambda | ✓ correct - function values are called directly |
| lambda as `Runnable`/`Comparator` | ✓ correct - SAM conversion to Java functional interfaces |
| `Int -> Int` | ✓ correct - single param function type |
| `(Int, Int) -> Int` | ✓ correct - multi-param function type |
| `list.map { x => x * 2 }` | `list.map { x -> x * 2 }` - the trailing-lambda arrow is `->` too; `=>` is not part of the language (one arrow everywhere: function types, `(x) -> e`, `{ x -> e }`) |
| `Future::async(() -> { return compute(); })` | `Future::async { compute() }` - a trailing lambda attaches to a static call too, with no empty `()` in between; with no parameters it needs no arrow (`{ -> body }` also works), and the block's last expression is its value. In a condition position (`if c {`, `while c {`, `foreach x in xs {`, `select v {`, the `for` header) a bare `{` is still the statement block; parenthesize the call (`if (f { 1 }) == 1 {`) to pass a lambda there |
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
| implementing a custom format ad hoc | `class MyShape conforms Shape[T]` — user-written shapes get the combinators and Outcome/Defect for free, but the file MUST assert a law (`example l1 { s.parse(s.print(v)).get() == v }`) or the class is E0080 |
| a law only checkable inside a record | top-level `example [name] { boolExpr }` — runs at build time like a record example; false claim is E0065 |
| `--effects` unknown | `onionc --effects` / `onion --effects file.on` prints every method's inferred effect set (`read write net exec env clock rand console unknown`; empty = `pure`) |

### Miscellaneous

| Wrong | Correct (Onion) |
|-------|-----------------|
| `null` check with `== null` | ✓ correct - works as expected |
| `a == b` where `a` is nullable (`T?`) | ✓ correct - null-safe value equality (java.util.Objects.equals): both-null is equal, one-null is not, else `equals()`; no null-check needed first |
| `&&`, `\|\|` operators | ✓ correct - same as Java |
| `!condition` | ✓ correct - same as Java |
| `a ? b : c` ternary | Not supported - use `if/else` expression |
| `a ?? b` nullish coalescing (JS) | `a ?: b` - use the Elvis operator instead |
| `typeof x` (JS/Python) | `x is Type` - check a value's type with the `is` operator instead |
| `operator fun plus` (Kotlin) | `def plus(o: T): T` - `+ - * / %` map to plus/minus/times/div/rem on the left operand |
| `a.compareTo(b) < 0` for Strings/dates | `a < b` - `<` `<=` `>` `>=` work on any non-null `Comparable` via `compareTo` |
| String templates `$var` or `${expr}` | `"text #{expr}"` - use `#{}` syntax |
| `self.x` (Python/Swift/Rust) | `this.x` - `self` is retired (E0117); `onion migrate` rewrites it |
| Reserved word as identifier | `` `class` `` - use backticks to escape keywords |
| `println("Hi")` | ✓ correct - top-level function, or `IO::println` |
| `Pattern.compile("\\d+")` | `re"\d+"` - raw regex literal (no double escaping) |
| `new File(p).read...` | `file"path".text()` / `.lines()` / `.csv()` / `.json()` - resource literal (dynamic: `file(p)`) |
| `x.let { f(it) }` (Kotlin) | `x \|> f` - pipeline injects x as f's first argument |
| `when (s) { matches(...) }` | `case re"(\d+)" (n):` - regex select pattern, compile-time checked |
| manual `args` parsing in main | `def main(name: String, n: Int = 1)` - auto-CLI derives flags/usage from the signature |

## Known Limitations

- The compiler enforces a no-crash / no-miscompile bar via a mutation fuzzer, a crash-reproducer corpus, and codegen-correctness tests; if you do hit a crash or miscompilation, please file a minimal repro (examples in `run/` are verified to work)
- Generics are erasure-based (no reified type info; type arguments are invariant — no variance or wildcards); nullability of type parameters is tracked at compile time (bare `[T]` is nullable, `[T extends B]` is non-null, Java type variables are platform)
- Diagnostics are still improving; some errors may be reported later in the pipeline than ideal
- Tail call optimization covers direct and mutual self-recursion (not general continuation-passing style)
- Inference is local (left-to-right, no deferred/global unification), so a type argument is pinned by what is written to its left; annotate the target when a later expression should determine it

## Entry Points for Execution

When using `onion` command (or `sbt runScript`), the entry point is determined by:
1. A main method if there is an explicit class definition and it has the main method
2. The main method of the class on the top
3. Otherwise, the first statement on the top