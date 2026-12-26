# Compiler Architecture

The Onion compiler turns `.on` files into JVM bytecode in seven phases. It is written in Onion.

## Overview

```
.on files
    ↓
[1] Parsing                      → untyped AST
    ↓
[2] Rewriting                    → simpler untyped AST
    ↓
[3] Typing                       → typed AST
    ↓
[4] TailCallOptimization         → typed AST
    ↓
[5] MutualRecursionOptimization  → typed AST
    ↓
[6] BytecodeGeneration           → class files
    ↓
[7] ContractChecks
```

`pipeline/PipelineRunner.on` runs the phases in order. A phase that finds errors stops the
compilation. A phase that crashes is reported as `I0000`, with the name of the phase.

To see the time each phase takes, compile with `--profile-compile`.

## Where the Source Is

The compiler is in two trees, because the [build](../contributing/building.md#how-the-build-works)
compiles one before the other:

| Tree | What it holds |
|---|---|
| `src/main/onion/onion/compiler/` | The scanner, both syntax trees, class lookup, error values |
| `src/main/onion-late/onion/compiler/` | The phases themselves |

The paths below start from `onion/compiler/` in one of the two.

## Phase 1: Parsing

The parser is handwritten recursive descent. It reads the tokens of `parser/OnionScanner.on` and
builds the untyped AST, defined in `AST.on`.

The grammar is split over the files in `parser/`:

| File | What it parses |
|---|---|
| `TypeParser.on` | Types and parameters |
| `LiteralParser.on` | Numbers and strings |
| `ExpressionParser.on` | Operators, calls, lambdas |
| `StatementParser.on` | Blocks, control flow, patterns |
| `DeclarationParser.on` | Functions, types, members |
| `OnionFastParser.on` | The whole file and its imports |

When the parser fails, `OnionSourceParsing.on` runs it again in recovery mode. That run collects
several syntax errors instead of the first one only.

## Phase 2: Rewriting

`rewrite/OnionRewriting.on` turns convenient syntax into simpler syntax, before any types are known:

| Written | Lowered in |
|---|---|
| `main` with parameters, `tool` | `CommandLineRewriting.on` |
| `from re"..."`, `derive!`, `shape` | `RecordRewriting.on` |
| `do[M] { ... }` | `DoRewriting.on` |
| Trait instances | `TraitRewriting.on` |
| An `enum` with `case` | `AdtEnumLowering.on` |

## Phase 3: Typing

`typing/TypingRun.on` runs four passes over all the files:

1. `OnionHeaderPass.on` registers the classes, interfaces, records, enums and aliases.
2. `OnionOutlinePass.on` resolves members, supertypes and type parameters.
3. `TypingBodyPass.on` checks the bodies of methods and constructors, and infers types.
4. `OnionDuplicationPass.on` finds duplicate members, and methods that erasure makes equal.

It then checks effects and contracts. The result is the typed AST, defined in `TypedAST.on`: every
expression has a type, and every name points to what it means.

Files to know in `typing/`:

| File | What it does |
|---|---|
| `OnionExpressionDispatch.on` | Sends each kind of expression to the code that types it |
| `OnionNameResolution.on` | Finds the type a name means |
| `MethodResolution.on` | Chooses between overloads |
| `GenericMethodTypeArguments.on` | Infers the type arguments of a call |
| `OnionMethodCalls.on` | Types method calls |

Classes are looked up through `ClassTable.on`, local variables through `LocalContext.on`.

## Phase 4: Tail Call Optimization

`optimization/OnionTailCallOptimization.on` turns a method that calls itself in tail position into a
loop. The method must be one that nothing can override: private, static, final, or in a class that
nothing can extend.

## Phase 5: Mutual Recursion Optimization

`optimization/OnionMutualRecursionOptimization.on` turns a group of `@TailRecursive` methods that call
each other into one loop. It warns with `W0016` when a group does not qualify.

## Phase 6: Code Generation

`backend/asm/OnionCodeGeneration.on` writes the class files with the
[ASM](https://asm.ow2.io/) library. They run on Java 17 or later.

| File in `backend/asm/` | What it does |
|---|---|
| `OnionCodeVisitor.on` | Sends each node of the typed AST to the code that emits it |
| `MethodEmitter.on` | Writes a method |
| `OnionLocalSlots.on` | Gives local variables their slots |
| `AsmUtil.on` | Maps Onion types to JVM types |

## Phase 7: Contract Checks

`verification/OnionContractChecks.on` runs parts of the program it just compiled:

- a counterexample to a `history` clause;
- a predicate with `ensures result`, on sample values;
- each `Shape`: what it prints must read back as the same value.

Only code without outside effects is run.

## Results and Errors

`OnionCompiler.on` is the way in for the tools. `compile` returns a `CompilationOutcome`:

- `Success(classes)`: the class files, in memory;
- `Failure(errors)`: a list of `CompileError`.

`compileDetailed` also gives the warnings, the times and the trees.

`CompilationReporter.on` prints an error with its code, its place and often a hint:

```
Wrong.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "hello"
    |              ~~~~~~~
1 error to fix.
```

[Error Codes](error-codes.md) explains every code.

## The Tools

The commands share the compiler. Their entry points are in
`src/main/onion-late/onion/tools/`:

| Command | File |
|---|---|
| `onionc` | `OnionCompilerFrontend.on` |
| `onion` | `OnionShell.on`, which runs a script through `OnionScriptRunner.on` |
| `onion repl` | `Repl.on` |

`onion` keeps a script's classes in memory and loads them through `OnionClassLoader.on`.

## Self-hosting

A compiler written in its own language needs an older copy of itself to start. That copy is the
seed, `bootstrap/seed/onion-seed.jar`. `./build.on test-bootstrap` checks that the new compiler
reproduces its own class files byte for byte.

## Next Steps

- [Language Specification](specification.md) - Language details
- [Building from Source](../contributing/building.md) - Build the compiler
- [Development Guide](../contributing/development.md) - Change the compiler
