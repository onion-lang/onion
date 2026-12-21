# Self-hosting: the phase runner

The loop that runs the compiler's phases is written in Onion:
`src/main/onion-late/onion/compiler/pipeline/OnionPipelineRunner.on`. It has no Scala copy.

```
parsing -> rewriting -> typing -> tail calls -> mutual recursion -> bytecode -> contract checks
```

What it does:

- runs each phase on the previous one's output, and stops at the first that fails;
- turns a `CompilationException` into that phase's errors;
- turns any other failure into an internal error, I0000, naming the phase. Bytecode the JVM
  rejects (`VerifyError`, `ClassFormatError`) counts too. Fatal JVM errors still propagate;
- with `--warn error`, turns warnings into errors after typing, after the optimizations and
  after the contract checks;
- records each phase's time and input/output sizes for `--profile-compile`.

## How Scala reaches it

`PipelineRunner` (Scala) builds the phases (`PipelineRunner.defaultPhases`) and calls the Onion
class by name, through the `PhaseSequence` interface. `OnionCompiler` calls `PipelineRunner`
as before.

The phases themselves, the request and result types and `PhaseContext` stay in Scala for now:
the Scala phases use them. They move once their Scala users are gone
([self-hosting-endgame.md](self-hosting-endgame.md), "The rule: top-down").

## History

- The phase loop moved to Onion. The unused `CompilerPipeline` wrapper was deleted.
