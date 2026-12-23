# Current compiler architecture

The compiler is written in Onion. Source code and tests take precedence over this page.
[Compiler Architecture](../reference/compiler-architecture.md) explains each phase to a reader
of the language; this page names the boundaries a refactoring has to respect. The state before
the maintainability program is in [baseline.md](baseline.md).

## End-to-end flow

```text
InputSource
  -> Parsing                       untyped AST
  -> Rewriting                     normalized untyped AST
  -> Typing                        typed AST
  -> TailCallOptimization
  -> MutualRecursionOptimization
  -> BytecodeGenerationPhase       class files
  -> contract checks
  -> CompilationResult
```

`OnionCompiler` is a thin public facade. `pipeline/PipelineRunner.on` owns ordering, timing,
stopping at a failed phase and capturing diagnostics. `PhaseContext` accumulates diagnostics
and the intermediate trees.

## Two source trees

| Tree | Holds | Compiled by |
|---|---|---|
| `src/main/onion` | The runtime library, the AST and typed AST, and helpers that need nothing later | the seed, then again by the new compiler |
| `src/main/onion-late` | The phases and the command-line tools | the seed, against the first tree |

Both may use only syntax the checked-in seed can compile. See
[the bootstrap](../design/self-hosting-bootstrap.md).

## Phase boundaries

| Boundary | Entry | Implementation |
|---|---|---|
| Parsing | `parser/ParsingPhase.on`, `Parsing.on` | `parser/OnionFastParser.on` and the classes it builds on, handwritten recursive descent over `OnionScanner.on` |
| Rewriting | `rewrite/RewritingPhase.on` | `rewrite/OnionRewriting.on` and the classes it builds on, `rewrite/AdtEnumLowering.on` |
| Typing | `Typing.on`, `typing/TypingRun.on` | The passes and helpers in `typing/` |
| Optimization | `optimization/` | Self recursion to a loop; `@TailRecursive` groups to a state machine |
| Bytecode | `backend/BytecodeGenerationPhase.on` | `backend/asm/`, with ASM |
| Contract checks | `verification/OnionContractChecks.on` | Runs examples, laws and predicates against the generated classes |

## Parsing

- A syntax error raises `OnionParser.Fail`. `OnionSourceParsing.on` then runs the same parser in
  recovery mode to collect several errors.
- `SourceContext`, `ExpectedTokenFormatter`, `SyntaxHintRules` and `ControlFlowHintRules` are
  pure. They return message keys and arguments, never localized text.

## Typing

The passes run in this order over all compilation units:

1. `OnionHeaderPass`: classes, interfaces, records, enums and aliases
2. `OnionOutlinePass`: members, inheritance and type parameters
3. `TypingBodyPass`: method and constructor bodies
4. `OnionDuplicationPass`: duplicates and erasure collisions

`typing/session/` holds the state: the registries of a run, the current file and the current
body. Many helpers still reach the whole `Typing` facade through a host class. Narrowing those
hosts is the open work here.

## Hotspots

- `parser/OnionFastParser.on` and `rewrite/OnionRewriting.on` are each the last class of a chain.
  A class uses the ones before it. What it needs from a later one it declares `abstract`.
- `parser/ExpressionParser.on` is the largest of these files.
- `TypedAST.on` is large but is a set of definitions.

## Tests and CI

- Suites are `src/test/onion/tests/*_test.on`. They all run in one JVM.
- `./build.on test` runs in English and in Japanese in CI, as the jobs `test` and `test-ja`.
- `./build.on test-bootstrap` recompiles both trees and compares the class files byte for byte.
