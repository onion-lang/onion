# Self-hosting: the pipeline

The compiler's pipeline is written in Onion (`src/main/onion-late/onion/compiler/`). It has no
Scala copy.

```
parsing -> rewriting -> typing -> tail calls -> mutual recursion -> bytecode -> contract checks
```

| Part | Onion source |
|---|---|
| The phase loop, the phase list, the request | `pipeline/PipelineRunner.on` |
| Public entry point for files and in-memory sources | `OnionCompiler.on` |
| Per-run diagnostics, intermediate trees and timers | `pipeline/PhaseContext.on` |
| Result and profile construction | `pipeline/CompilationResult.on` |
| Profile settings and records | `src/main/onion/onion/compiler/pipeline/CompileProfile.on` (stage 0) |
| Rewriting phase | `rewrite/RewritingPhase.on` |
| Parsing phase and the per-file parse loop | `parser/ParsingPhase.on`, `Parsing.on` |
| Typing phase (runs `Typing`) | `typing/TypingPhase.on` |
| Bytecode phase | `backend/BytecodeGenerationPhase.on` |
| Build-time contract checks | `verification/OnionContractChecks.on`, `verification/OnionBuildRunning.on` |
| Error printing, compile profile output | `CompilationReporter.on`, `pipeline/CompileProfileReporter.on` |

What the loop does:

- runs each phase on the previous one's output, and stops at the first that fails;
- turns a `CompilationException` into that phase's errors;
- turns any other failure into an internal error, I0000, naming the phase. Bytecode the JVM
  rejects (`VerifyError`, `ClassFormatError`) counts too. Fatal JVM errors still propagate;
- with `--warn error`, turns warnings into errors after typing, after the optimizations and
  after the contract checks;
- records each phase's time and input/output sizes for `--profile-compile`.

## Embedding the compiler

`OnionCompiler` accepts file names or a `java.util.List[InputSource]`. The compiler
configuration takes a JVM list for the classpath and a JVM set for suppressed warnings.
Phases use JVM lists for source handles, units and classes. A compilation result
exposes classes, diagnostics and timings directly. `CompilationOutcome.Success`
and `CompilationOutcome.Failure` are records with `classes()` and `errors()`.

For an optional diagnostic value or intermediate artifact, use its `OrNull` accessor.
For example, `error.errorCodeOrNull()` returns the code when assigned, and
`result.debugArtifacts().parsedUnitsOrNull()` returns the units after parsing.
Locations expose `endLineOrNone()` and `endColumnOrNone()` with -1 for a missing end.
Use `hasSpan()` to check whether both positions are present.

Scala callers can pass `sources.asJava` and read `result.classes().asScala` with
`scala.jdk.CollectionConverters.*`. The test suite has its own extractors and
conversions in `CompilerTestApi.scala`. They do not ship with the compiler.

## A trap for specs

A class compiled by Onion names a member of a Scala object by its JVM name
(`AST$CompilationUnit`) in its generic signature, and Scala cannot resolve it. A spec that
receives such a type casts it (`.asInstanceOf[Seq[AST.CompilationUnit]]`) or builds the value
reflectively (`PipelineRunnerSpec`). The tests also use `ScalaAstInterop` to supply the
missing inner-class metadata for the rewriting and effect checks.

## History

- #3782 moved the phase loop to Onion and deleted the unused `CompilerPipeline` wrapper.
- #3787 moved the error and profile reporters, then the phases, `Parsing` and the rest of the
  loop; `OnionCompiler` became a facade.
