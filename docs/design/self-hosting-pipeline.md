# Self-hosting: the pipeline

The compiler's pipeline is written in Onion (`src/main/onion-late/onion/compiler/`). It has no
Scala copy.

```
parsing -> rewriting -> typing -> tail calls -> mutual recursion -> bytecode -> contract checks
```

| Part | Onion source |
|---|---|
| The phase loop, the phase list, the request, the default run | `pipeline/PipelineRunner.on` |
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

## What stays in Scala, and why

`OnionCompiler` stays as a thin Scala facade: Scala tools still call it. It loads the Onion run
(`DefaultCompilerRun`) by name through the `CompilerRun` trait. These types stay too, because
Scala code still names them: `CompilerPhase`, `PhaseContext` (the verification and rewriting
phases), `CompilationResult`, `CompilationOutcome`, `DebugArtifacts`, `PhaseTiming`,
`CompileProfile*` (the facade and `CompilerConfig`), `Processor` (`Typing`, the optimizations),
and `ASTBuilder` (the JavaCC parser, which is Java). Move each once its Scala users are gone
([self-hosting-endgame.md](self-hosting-endgame.md), "The rule: top-down").

## A trap for specs

A class compiled by Onion names a member of a Scala object by its JVM name
(`AST$CompilationUnit`) in its generic signature, and Scala cannot resolve it. A spec that
receives such a type casts it (`.asInstanceOf[Seq[AST.CompilationUnit]]`) or builds the value
reflectively (`PipelineRunnerSpec`).

## History

- #3782 moved the phase loop to Onion and deleted the unused `CompilerPipeline` wrapper.
- #3787 moved the error and profile reporters, then the phases, `Parsing` and the rest of the
  loop; `OnionCompiler` became a facade.
