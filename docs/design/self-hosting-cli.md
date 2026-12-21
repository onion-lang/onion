# Self-hosting: onionc, onion and their helpers

The parts of `onionc`, `onion` and the REPL written in Onion. See also [self-hosting-tools.md](self-hosting-tools.md) and
[self-hosting.md](self-hosting.md).

## Two kinds of port

| | Stage 0 source (`src/main/onion`) | Late source (`src/main/onion-late`) |
|---|---|---|
| When | the part uses only the JDK | the part uses this build's Scala classes |
| Scala version | deleted | kept as the stand-in until the stage 0 pin moves |
| Scala calls it | directly, like a Java class | by name, through a Scala trait |

A stage 0 source may only use what the pinned release (0.170.0) compiles.

## Ported without a stand-in

These are stage 0 sources. The Scala versions are gone.

| Part | Onion source | What Scala sees |
|---|---|---|
| Console encoding (`ONION_CONSOLE_ENCODING`) | `onion/tools/ConsoleEncoding.on` | `ConsoleEncoding.install()`, `decide`, `decideStdin`, `parseMode`; `ConsoleDecision`, `ConsoleEncodingMode` |
| Command-line option parser | `onion/tools/option/CommandLineParser.on` | `CommandLineParser`, `OptionConfig`, `ParseSuccess`/`ParseFailure` (Java collections), `ValuedParam`/`NoValuedParam` |
| Version string | `onion/tools/OnionVersion.on` | `OnionVersion.value` |
| Runtime error report (`onion script.on`, `onion test`) | `onion/tools/RuntimeErrorReporter.on` | `render`; `firstUserFrame` and `sourceLine` return null for "none" |
| Compile daemon (`ONION_DAEMON=1`) | `onion/tools/daemon/*.on` | `DaemonClient`, `OnionDaemon`, `DaemonProtocol`; the daemon runs requests through `CompilerWork` (Scala, loaded by name) |
| Markdown example extractor (readiness checks) | `onion/tools/readiness/docs/MarkdownExampleExtractor.on` | `MarkdownExampleExtractor.extract`, `DocumentationDirectives.parse`; Java lists |
| `//> using` directives: where they stand, how a line splits | `onion/tools/ScriptDirectiveScanner.on` | `ScriptDirectiveScanner.scan` (directives up to the first problem, and that problem), `directiveLines`; `ScriptDirectives` (Scala) still checks what a value means, because that needs the project model |
| Class file writer (`onionc -d`, `onion build`) | `onion/tools/CompiledClassFiles.on` | `CompiledClassFiles.writeAll`, `relativePath`; `CompiledClassWriter` (Scala) only turns `CompiledClass` into `ClassFileEntry` and the result into `Either`. Stage 0, so the build's own `onionc -d` runs it too |
| Script classpath cache and cache directory | `onion/tools/ScriptClasspathCache.on` | `key`, `file`, `read` (null for a miss), `write`, `directory` (null when unknown); `ScriptDependencies` (Scala) keeps resolving, which needs the project's resolver |
| Script entry point (`onion script.on`, the test shell) | `onion/tools/ScriptEntryPoint.on` | `ScriptEntryPoint.find` (an `EntryPointSearch`); `Shell` (Scala) still compiles and invokes, because it needs the compiler |
| `onion` subcommand arguments and usage text | `onion/tools/OnionCliArguments.on` | `usage`, `projectName`, `optionalVerbose`, `run`, `test` (null when not accepted), `usageError`; `OnionCli` (Scala) only dispatches to the project, fmt, migrate, REPL and script commands |

Notes:

- The option records are Java records: Scala matches them by type
  (`case Some(p: ValuedParam) => p.value()`), not by destructuring.
- Example kinds are records (`CompileExample`, `RunExample`, `RejectExample(code)`,
  `FragmentExample(reason)`): the pinned release has no nested types in an interface.
- The daemon cannot name the compiler (stage 0 sees only the release), so `OnionDaemon` loads
  `onion.tools.daemon.CompilerWork` by name. That small Scala class runs `onionc` or the compile
  half of `onion`, and converts classes to and from the wire records.
- The runtime error report reads the `errorMessage` bundle itself, as the compiler's messages do.
- `parseMode` returns null for a value it does not know; `unknownModeWarning` gives the warning.
- Gotcha met: a function-typed parameter named like a static method of the same class
  (`consoleIsTerminal`) resolves the call `consoleIsTerminal()` to the method. Name them apart.

## Ported as a late source, without a stand-in

The REPL uses this build's compiler classes, so it is a late source. It is not run while the
compiler builds, so it needs no Scala stand-in: the Scala version is deleted.

| Part | Onion source | How Scala reaches it |
|---|---|---|
| REPL (`onion repl`, `onion-repl`) | `onion-late/onion/tools/Repl.on` | by name: the launchers name `onion.tools.Repl`, `onion repl` calls its `main` reflectively |

`ReplSupport` (Scala) hands the REPL the compiler's results as Java collections and nulls, and
makes the one case-class copy Onion cannot (dropping the placeholder class of a lone `import`).

## Ported as late sources, with a stand-in

`onionc` and `onion script.on` call the compiler, so they are late sources. The build runs
`onionc` to compile the late sources, before they exist, so the Scala versions stay as the
stand-in.

| Part | Onion source | How Scala reaches it |
|---|---|---|
| `onionc` (`main`, `runCommandLine`, `run`, `--print-classpath`, the daemon prefetch, class writing) | `onion-late/onion/tools/OnionCompilerFrontend.on` | `CompilerFrontend` delegates through the trait `FrontEnds` |
| `onion script.on` (`runMain`, `run`, `prepare`, `execute`, `--watch`, `--stacktrace`, the daemon path) | `onion-late/onion/tools/OnionScriptRunner.on` | `ScriptRunner` delegates through `FrontEnds` |
| The shared options: names, checks, `CompilerConfig`, the dumps, diagnostics, profile and `--effects` output | `onion-late/onion/tools/OnionCompilerOptions.on` | called by the two files above only |

| Switch | Effect |
|---|---|
| (none) | the Onion version runs when its classes are present |
| `-Donion.frontends=scala` | the Scala stand-in runs |
| `StandIns.run { ... }` | the Scala stand-in runs on that thread |
| the build's own `onionc` step | the Scala stand-in runs: the late classes are not there yet |

Notes:

- `FrontEnds.inOnion` loads `onion.tools.OnionFrontEnds` by name; null means "not built yet".
- `FrontEndGlue` (Scala) only builds a `CompilerConfig` with Scala's default arguments and
  appends jars to its class path.
- The Scala `CompilerOptions` stays: the stand-in uses it, and its constants are the flag
  registry the documentation specs read.
- Usage, version lines and diagnostics go to Scala's `Console.out`/`Console.err`, as before,
  so the daemon's capture and the specs see them.
- `FrontEndsParitySpec` runs each command line both ways and compares exit code, stdout and
  stderr.
- Removal of the stand-in waits for the stage 0 pin to move (see
  [self-hosting-bootstrap.md](self-hosting-bootstrap.md), "Removing the stand-ins").

## Readiness benchmark, ported without a stand-in

`sbt benchmark` (`onion.tools.BenchmarkRunner`) and its performance policy are stage 0 sources.
They never run while the compiler builds, so they need no stand-in: the Scala versions are deleted.

| Part | Onion source | What Scala sees |
|---|---|---|
| Runner (`sbt benchmark`, `sbt bench`) | `onion/tools/BenchmarkRunner.on` | `BenchmarkRunner.main`, `buildReport`, `runScenarios`, `effectiveConfig`; Java lists |
| Model, statistics, options, report | `onion/tools/readiness/benchmark/Benchmark{Model,Statistics,Options,Report}.on` | records, enums with `wireName()` (`ScenarioKind.PROCESS_COLD`), `BenchmarkRunConfig`; null for "none" |
| Engine (timeouts, deferred session close) | `onion/tools/readiness/benchmark/BenchmarkEngine.on` | `BenchmarkEngine`, `SystemNanoClock`, `BenchmarkExecutor`; interfaces `BenchmarkScenario`, `BenchmarkSession`, `NanoClock` |
| Environment and git metadata | `onion/tools/readiness/benchmark/BenchmarkMetadata.on` | `EnvironmentMetadata.capture`, `parseOsRelease` (an `OsRelease`), `GitMetadata.capture` (a `GitCapture`) |
| JSON and text rendering | `onion/tools/readiness/benchmark/BenchmarkRender.on` | `BenchmarkRender.json`, `text` |
| Workloads, child JVM, processes, REPL client | `onion/tools/readiness/benchmark/{CompileWorkload,JvmRuntime,ProcessSupport,ReplProcess}.on` | `CompileWorkload.fromFiles`, `JvmRuntime.current`, `SystemProcessLauncher`, `ProcessReplClient` |
| Process-cold and persistent-REPL scenarios | `onion/tools/readiness/benchmark/{ProcessColdScenario,PersistentReplScenario}.on` | `ProcessColdScenario`, `PersistentReplScenario` |
| Absolute performance policy | `onion/tools/readiness/policy/PerformancePolicy.on` | `AbsolutePerformancePolicy.evaluate`, `budgets()`; `PolicyCheckStatus`, `PolicyOverallStatus` |

Kept in Scala, because they use the compiler: `FreshCompileScenario` and `CompileScenarioCatalog`
(`src/main/scala/onion/tools/readiness/benchmark/FreshCompileScenario.scala`).

Notes:

- The runner loads the catalog by name: `DefaultScenarioCatalog` (Scala, no-argument
  constructor) implements the Onion interface `ScenarioCatalog`.
- `JvmRuntime` names the compiler, Scala, ASM and JLine classes (`Class.forName`) to find the
  child JVM's class path entries.
- `BenchmarkRender.json` calls `onion.Json.stringifyPretty` by reflection: `onion.Json` is a Java
  class of this build, which a stage 0 source cannot see.
- `Either` results became records with one null side: `SummaryOutcome`, `BenchmarkOptionsParse`,
  `GitCapture`. `BenchmarkRunConfig` is a class, so its constructor keeps rejecting bad counts.
- Gotcha met: the pinned release leaves a `static val` in a record body uninitialized (null).
  Put such constants in a class, or in a local.

## Checks

| Check | Result |
|---|---|
| The CLI specs (options, console encoding, daemon, script runner, fixpoint) | pass |
| The readiness benchmark and policy specs, and `sbt benchmark` with the same JSON fields as before | pass |
| `testFull` in `en` and `ja` | pass |
