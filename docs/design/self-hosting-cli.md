# Self-hosting: onionc, onion and their helpers

> **Historical.** The Scala classes, stand-ins and `-Donion.standins` switches named below are
> gone: the compiler is all Onion. The Onion files and the behaviour described are current. See
> [status and verification](self-hosting-endgame.md).

The parts of `onionc`, `onion` and the REPL written in Onion. See also [self-hosting-tools.md](self-hosting-tools.md) and
[self-hosting.md](self-hosting.md).

## Bootstrap source sets

The [seed compiler](self-hosting-bootstrap.md) compiles the stage 0 tools in
`src/main/onion` before the late sources. Tools using the current
compiler live in `src/main/onion-late`. The seed compiles these against the checkout's
classes. This build's `CompilerFrontend` then compiles the stage 0 sources again.

## Stage 0 tools

| Part | Onion source | What Scala sees |
|---|---|---|
| Console encoding (`ONION_CONSOLE_ENCODING`) | `onion/tools/ConsoleEncoding.on` | `ConsoleEncoding.install()`, `decide`, `decideStdin`, `parseMode`; `ConsoleDecision`, `ConsoleEncodingMode` |
| Command-line option parser | `onion/tools/option/CommandLineParser.on` | `CommandLineParser`, `OptionConfig`, `ParseSuccess`/`ParseFailure` (Java collections), `ValuedParam`/`NoValuedParam` |
| Version string | `onion/tools/OnionVersion.on` | `OnionVersion.value` |
| Runtime error report (`onion script.on`, `onion test`) | `onion/tools/RuntimeErrorReporter.on` | `render`; `firstUserFrame` and `sourceLine` return null for "none" |
| Compile daemon (`ONION_DAEMON=1`) | `onion/tools/daemon/*.on` | `DaemonClient`, `OnionDaemon`, `DaemonProtocol`; the daemon runs requests through `CompilerWork` (late source, loaded by name) |
| Markdown example extractor (readiness checks) | `onion/tools/readiness/docs/MarkdownExampleExtractor.on` | `MarkdownExampleExtractor.extract`, `DocumentationDirectives.parse`; Java lists |
| `//> using` directives: where they stand, how a line splits | `onion/tools/ScriptDirectiveScanner.on` | `ScriptDirectiveScanner.scan` (directives up to the first problem, and that problem), `directiveLines`; what a value means is checked by the late source below |
| Class file writer (`onionc -d`, `onion build`) | `onion/tools/CompiledClassFiles.on` | `CompiledClassFiles.writeAll`, `relativePath`; `CompiledClassWriter` converts `CompiledClass` to `ClassFileEntry` in the late sources. Stage 0, so the build's own `onionc -d` runs it too |
| Script classpath cache and cache directory | `onion/tools/ScriptClasspathCache.on` | `key`, `file`, `read` (null for a miss), `write`, `directory` (null when unknown); resolving is the late source below |
| Script entry point (`onion script.on`, the test shell) | `onion/tools/ScriptEntryPoint.on` | `ScriptEntryPoint.find` (an `EntryPointSearch`), called by the late source `OnionShell` below |
| `onion` subcommand arguments and usage text | `onion/tools/OnionCliArguments.on` | `usage`, `projectName`, `optionalVerbose`, `run`, `test` (null when not accepted), `usageError`; the dispatch is the late source `OnionCliDispatch` below |

Notes:

- The option records are Java records: Scala matches them by type
  (`case Some(p: ValuedParam) => p.value()`), not by destructuring.
- Example kinds are records (`CompileExample`, `RunExample`, `RejectExample(code)`,
  `FragmentExample(reason)`): the pinned release has no nested types in an interface.
- The daemon cannot name the compiler (stage 0 sees only the release), so `OnionDaemon` loads
  `onion.tools.daemon.CompilerWork` by name. That late source runs `onionc` or the compile
  half of `onion`, and converts classes to and from the wire records.
- The runtime error report reads the `errorMessage` bundle itself, as the compiler's messages do.
- `parseMode` returns null for a value it does not know; `unknownModeWarning` gives the warning.
- Gotcha met: a function-typed parameter named like a static method of the same class
  (`consoleIsTerminal`) resolves the call `consoleIsTerminal()` to the method. Name them apart.

## Late sources

These paths are relative to `src/main/onion-late/onion/tools/`.

| File | Entry points and responsibilities |
|---|---|
| `OnionShell.on` | `OnionCli` dispatches subcommands and scripts. `OnionShell` compiles a script in memory and runs it in its own class loader. The Scala `Shell` helper lives only in tests. |
| `OnionScriptRunner.on` | Defines `CompilerFrontend` and `ScriptRunner`. Script preparation returns a `ScriptPreparation` with an exit code and an optional `ScriptRunner.Prepared`. |
| `OnionCompilerFrontend.on` | `onionc` option handling, `--print-classpath`, daemon prefetch and class writing |
| `OnionCompilerOptions.on` | Shared option validation, compiler configuration, dumps, diagnostics, profiling and `--effects` |
| `OnionScriptDirectives.on` | `ScriptDirectives` parses and merges declarations. `ScriptDependencies` resolves and caches jars. Both use Onion `Result` for errors. |
| `daemon/CompilerWork.on` | Runs a compile request with the daemon's captured output and converts script classes to and from wire records |
| `Repl.on`, `ReplCompiling.on` | Interactive session and compiler integration |

Usage, version lines and diagnostics use `System.out` and `System.err`, so the
daemon can capture them directly. Embedders can pass a diagnostic stream to
`OnionShell.run`. Compiler APIs still expose Scala collections and options. The tools
convert these at the call sites. See [project commands](self-hosting-project.md) for
the project data model and dependency resolver.

## Readiness benchmark, ported without a stand-in

The benchmark (`onion.tools.BenchmarkRunner`) and its performance policy are stage 0 sources.
They never run while the compiler builds, so they need no stand-in: the Scala versions are deleted.

| Part | Onion source | What Scala sees |
|---|---|---|
| Runner (`onion.tools.BenchmarkRunner`) | `onion/tools/BenchmarkRunner.on` | `BenchmarkRunner.main`, `buildReport`, `runScenarios`, `effectiveConfig`; Java lists |
| Model, statistics, options, report | `onion/tools/readiness/benchmark/Benchmark{Model,Statistics,Options,Report}.on` | records, enums with `wireName()` (`ScenarioKind.PROCESS_COLD`), `BenchmarkRunConfig`; null for "none" |
| Engine (timeouts, deferred session close) | `onion/tools/readiness/benchmark/BenchmarkEngine.on` | `BenchmarkEngine`, `SystemNanoClock`, `BenchmarkExecutor`; interfaces `BenchmarkScenario`, `BenchmarkSession`, `NanoClock` |
| Environment and git metadata | `onion/tools/readiness/benchmark/BenchmarkMetadata.on` | `EnvironmentMetadata.capture`, `parseOsRelease` (an `OsRelease`), `GitMetadata.capture` (a `GitCapture`) |
| JSON and text rendering | `onion/tools/readiness/benchmark/BenchmarkRender.on` | `BenchmarkRender.json`, `text` |
| Workloads, child JVM, processes, REPL client | `onion/tools/readiness/benchmark/{CompileWorkload,JvmRuntime,ProcessSupport,ReplProcess}.on` | `CompileWorkload.fromFiles`, `JvmRuntime.current`, `SystemProcessLauncher`, `ProcessReplClient` |
| Process-cold and persistent-REPL scenarios | `onion/tools/readiness/benchmark/{ProcessColdScenario,PersistentReplScenario}.on` | `ProcessColdScenario`, `PersistentReplScenario` |
| Absolute performance policy | `onion/tools/readiness/policy/PerformancePolicy.on` | `AbsolutePerformancePolicy.evaluate`, `budgets()`; `PolicyCheckStatus`, `PolicyOverallStatus` |

The compile scenarios use the compiler, so they are a late source:
`onion-late/onion/tools/readiness/benchmark/FreshCompileScenario.on` (`FreshCompileScenario`,
`CompileScenarioCatalog.of`, and `DefaultScenarioCatalog`, which `BenchmarkRunner` loads by name).
`onion migrate`'s entry point (`MigrateCommand.run`) is a late source too
(`onion-late/onion/tools/migrate/MigrateCommand.on`).

Notes:

- The runner loads the catalog by name: `DefaultScenarioCatalog` (Onion, no-argument
  constructor) implements the Onion interface `ScenarioCatalog`.
- `JvmRuntime` names the compiler, Scala, ASM and JLine classes (`Class.forName`) to find the
  child JVM's class path entries.
- `BenchmarkRender.json` calls `onion.Json.stringifyPretty` by reflection: `onion.Json` is a Java
  class of this build, which a stage 0 source cannot see.
- `Either` results became records with one null side: `SummaryOutcome`, `BenchmarkOptionsParse`,
  `GitCapture`. `BenchmarkRunConfig` is a class, so its constructor keeps rejecting bad counts.
- Gotcha met: the pinned release leaves a `static val` in a record body uninitialized (null).
  Put such constants in a class, or in a local.

## Checks before the final entry point port

| Check | Result |
|---|---|
| The CLI specs (options, console encoding, daemon, script runner, fixpoint) | pass |
| The readiness benchmark and policy specs, and `onion.tools.BenchmarkRunner` with the same JSON fields as before | pass |
| `testFull` in `en` and `ja` | pass |
