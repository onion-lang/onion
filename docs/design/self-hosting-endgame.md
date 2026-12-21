# Self-hosting: the last Scala

Goal (owner, 2026-12-21): the whole compiler in Onion, then no Scala left in the build.
This file is the order for what remains once the stand-ins are deleted
([self-hosting-bootstrap.md](self-hosting-bootstrap.md), "Removing the stand-ins").

## What is left

| Group | Files (under `src/main/scala/onion/compiler/`) | Role |
|---|---|---|
| Hosts | `typing/*Host.scala`, `backend/asm/*Emitter.scala` facades | Let Onion parts reach Scala state |
| Supports and passes | `typing/*Support.scala`, `typing/Typing*Pass.scala`, `Typing.scala` | Own the typing state, call the Onion parts |
| Pipeline | `OnionCompiler.scala`, `pipeline/`, `Parsing.scala`, `ASTBuilder.scala` | Run the phases in order |
| Backend books | `backend/asm/AsmCodeGeneration*.scala`, `ClassBook.scala`, `LocalVarContext.scala` | Threads, class books, slots |
| Shared state | `LocalContext.scala`, `LocalFrame.scala`, `LocalScope.scala`, `ClassTable.scala`, `environment/` | Scopes and the class table |
| Reporting | `SemanticErrorReporter.scala`, `WarningReporter.scala`, `diagnostics/` | Collect errors and warnings |
| Data model | `AST.scala`, `TypedAST.scala`, `SemanticError.scala`, `Warning.scala`, `Location.scala`, `CompileError.scala` | Trees and diagnostics |

## The rule: top-down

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
