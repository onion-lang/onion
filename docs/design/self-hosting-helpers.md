# Self-hosting: the compiler's helpers

> **Historical.** The Scala classes, stand-ins and `-Donion.standins` switches named below are
> gone: the compiler is all Onion. The Onion files and the behaviour described are current. See
> [status and verification](self-hosting-endgame.md).

The compiler uses helpers in `src/main/onion/onion/compiler/` and
`src/main/onion-late/onion/compiler/`. The seed builds the early helpers
together with the typed trees. Their Scala stand-ins have been removed.

| Helper | Onion source | Scala stand-in | Forces the stand-in |
|---|---|---|---|
| How a type or a method is named to the user (`Map[String, Int]`, `String -> Int`, `Json::parse`) | `OnionTypeForms.on` | removed | (none) |
| Boxing and unboxing a primitive value | `OnionBoxingRules.on` | removed | (none) |
| Reading a JVM class or descriptor as an Onion type | `OnionTypeConversions.on` | removed | (none) |
| The local names a subtree assigns (`x = e`, `x += e`, `x++`), which decide whether a parameter may be narrowed | `AssignedVariableScanner.on` | removed | (none) |
| The text of a compile-time profile (`--profile-compile`, `--verbose`) | `pipeline/CompileProfileReporter.on` | removed | (none) |
| The tag a boundary derivation reads a record component by (`Int`, `String?`, `List[Nested]`) | `OnionComponentTags.on` | removed | (none) |

The seed builds `OnionTypeForms` and `OnionBoxingRules` with `TypedAST`.
Both Scala and Onion callers use them directly. Boxing needs only the class
lookup in `TypedAST.ArrayLoader`. `Classes.on` collects inherited interface methods
in the compiler's method order. `MethodInvoker.on` resolves reflective calls by
argument class and retains the cause when invocation fails.

The assignment and closure scanners live with the tree under
`src/main/onion/onion/compiler/`. Typing calls them directly. The assigned-name
memo uses node identity and lives in the typing context. A parsed block can
supply its own recorded set, including an empty one. A block constructed
without that information falls back to scanning its components.

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |
| Same profile text in every format | `ProfileTextParitySpec` |
| Test suite in English and Japanese locales | `testFull` passes in both |

## Imports and compiler helper APIs

`DefaultStaticImports.on` reads the classpath resource, falling back to
`java.lang.Math` and `onion.IO` when the resource is missing or empty.
`ImportItem.on` caches a qualified name or a wildcard prefix. A wildcard in
the default package has an empty prefix. `resolve` returns the qualified
name or null. `PrimitiveTypeNames` gets its names from the same list as
the syntax hints.

The following changes affect Scala code that embeds compiler internals.

- Instantiate `ImportItem` and the `GenericModel` records with `new`. Use
  Java lists for the name segments and type arguments. These types no longer
  have Scala case-class companions. `Symbol.apply(name)` still returns the
  canonical reference for a name.
- Extend `Processor[A, B, E]` with the environment type as the third argument.
  This replaces the Scala `type Environment` member. `andThen` runs each
  step's own environment setup and hooks.
- `ClassTable` takes a nullable parent directly. Its cache methods take a
  `java.util.function.Supplier` in the same argument list as the lookup keys.
  `SemanticErrorReporter.dropProblemsSince` takes the start index and predicate
  together. The hint constants are static fields and the hints carrying
  additional information are records.

## Shape and scalar conversion tables

The seed builds `OnionComponentTags.on`, `ScalarConversions.on`,
`JsonShapeComponents.on` and `ShapeFormats.on` with the syntax and typed trees.
Rewriting and typing use the same tables for CLI parameters, regex captures and
record shapes. A JSON component must have the same tag before and after name
resolution. A missing tag means the format cannot read the component.
`DeriveMarkers`, `ShapeFormats` and `ScalarConversions` expose their entries as
immutable Java lists. Their lookups return nullable values directly.

## Sources, diagnostics and typing state

The seed builds the files under `src/main/onion/onion/compiler/` before
Scala. The parser, the typing passes and the tools can use these directly.

| Area | Early Onion source |
|---|---|
| Compiler options and contract modes | `CompilerConfig.on` |
| Contract sample values, sample count and seed | `verification/SampleValues.on` |
| File, string and reader-backed inputs | `InputSource.on`, `source/Sources.on` |
| Source spans, diagnostic values and context | `Location.on`, `DiagnosticValues.on`, `diagnostics/Diagnostic.on` |
| Phase diagnostics and failure types | `diagnostics/DiagnosticBag.on`, `exceptions/Exceptions.on` |
| Error and warning codes, including `--Wno` aliases | `SemanticError.on`, `Warning.on` |
| Warning collection and localized messages | `WarningReporter.on`, `toolbox/MessageBundle.on` |
| Syntax error excerpts and expected tokens | `parser/SourceContext.on`, `parser/ExpectedTokenFormatter.on` |

`CompilerConfig` keeps the five-argument constructor. For optional settings use
`config.withWarningLevel(level)` or `config.withContracts(mode)`. Each call returns
a new configuration and preserves other settings. `CompilerConfig.forEditor`
disables contract execution so validation never runs a half-written predicate.

`DiagnosticBag` returns a new snapshot on each addition. `DiagnosticRenderer.on`
prints warnings before errors and delegates source excerpts and typed class dumps
to `OnionDiagnosticText.on`. Both are late sources because they use the tree types.

The early `SemanticErrorReporter` in `OnionSemanticLog.on` declares the
hint types and owns the list, cap and duplicate filtering. It calls the
late `OnionSemanticMessages.on` through `SemanticMessageText` to render
each message with access to the typing pass's built-in extensions.

The seed compiles `LocalContext.on` and `VariableUsageTracker.on` alongside
`LocalFrame.on`. A body owns its frames, variable usage, loop labels and
narrowing facts. Saving a narrowing snapshot copies both fact maps so
changes on one branch cannot affect the others.

In `typing/session/`, `TypingSession.on` owns global and per-unit state. Units
are keyed by identity. Each `OnionBodyContext` in `OnionTypingContexts.on`
reads the active class and mapper and keeps its own assignment cache.
`SessionTables.on` keeps extension methods and the links from syntax to typed
nodes. The REPL and history checker share a read-only Java map that preserves
identity lookup, even for structurally equal syntax trees.
