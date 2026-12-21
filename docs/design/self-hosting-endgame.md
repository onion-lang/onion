# Self-hosting: the last Scala

## Verification after the migration

The compiler, including the command-line tools, is written in Onion.
`src/main/onion` holds the early sources and `src/main/onion-late` holds the
parts that depend on the Java runtime and parser. There are no production
Scala sources. sbt still runs the ScalaTest suites, whose Scala adapters
live exclusively under `src/test`.

For a fresh checkout, run the following checks with the JDK used in CI.

```sh
sbt 'testOnly *BootstrapFixpointSpec'
sbt testFull
sbt shutdown
SBT_OPTS="-Xmx10G -Xss16m -Duser.language=ja -Duser.country=JP" sbt testFull
sbt dist
```

The fixpoint suite recompiles both source trees and checks the late tree
again with classpath priority enabled. A clean build exercises the compiler
without any test libraries. The runtime classpath guard rejects Scala jars.
To exercise the archive itself, unpack the distribution ZIP, ensure the Unix
launchers are executable and run the following from the checkout.

```sh
sbt shutdown
SBT_OPTS="-Donion.dist.path=/absolute/path/to/unpacked" sbt 'testOnly *ProjectDistributionSpec'
```

See [the bootstrap guide](self-hosting-bootstrap.md) before refreshing the seed.

## Original migration plan (2026-12-21)

The following inventory and ordering describe the starting point.

### What remained

| Group | Files (under `src/main/scala/onion/compiler/`) | Role |
|---|---|---|
| Hosts | `typing/*Host.scala`, `backend/asm/*Emitter.scala` facades | Let Onion parts reach Scala state |
| Supports and passes | `typing/*Support.scala`, `typing/Typing*Pass.scala`, `Typing.scala` | Own the typing state, call the Onion parts |
| Pipeline | `OnionCompiler.scala`, `pipeline/`, `Parsing.scala`, `ASTBuilder.scala` | Run the phases in order |
| Backend books | `backend/asm/AsmCodeGeneration*.scala`, `ClassBook.scala`, `LocalVarContext.scala` | Threads, class books, slots |
| Shared state | `LocalContext.scala`, `LocalFrame.scala`, `LocalScope.scala`, `ClassTable.scala`, `environment/` | Scopes and the class table |
| Reporting | `SemanticErrorReporter.scala`, `WarningReporter.scala`, `diagnostics/` | Collect errors and warnings |
| Data model | `AST.scala`, `TypedAST.scala`, `SemanticError.scala`, `Warning.scala`, `Location.scala`, `CompileError.scala` | Trees and diagnostics |

### Top-down migration

A late source is compiled after Scala, so Scala cannot name its classes. A Scala file can
therefore become Onion only when no remaining Scala file needs it at compile time, or
when its users reach it through a Scala trait.

So the order runs from the callers down to the data:

1. **Delete the stand-ins** (in progress, one package per PR).
2. **Fold the hosts.** For each Onion part, move the Scala support and host it talks to into
   Onion, so the part owns its state. Start with files that one Scala file uses.
3. **Passes and pipeline.** `TypingBodyPass`, `TypingOutlinePass`, `TypingHeaderPass`,
   `Typing.scala`, `PipelineRunner`, `OnionCompiler`, the backend books. Their callers are
   the tools, already Onion.
4. **Shared state and reporting.** `LocalContext`, `ClassTable`, the reporters and
   `environment/`, once only Onion uses them.
5. **Data model.** `AST`, `TypedAST` and the diagnostics become Onion records and classes.
   Their Onion users change Scala `List`/`Option`/`Map` to Java collections and nullable types.
   Accessors keep their names (`node.location()`), so most call sites stay as they are.
6. **Drop Scala from the build.** No `src/main/scala`, no Scala library on the runtime
   classpath. Java (`src/main/java`) stays: it is the runtime library, not the compiler.
   Refresh the seed so it is built without Scala.

Each step keeps `testFull` green in en and ja, and the bootstrap fixpoint spec passing.
