# Self-hosting: the compiler's helpers

The small helpers the whole compiler calls, written in Onion after those in
[self-hosting.md](self-hosting.md). Most are late sources
(`src/main/onion-late/onion/compiler/toolbox/` and `src/main/onion-late/onion/compiler/`). Their Scala stand-ins have been removed.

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

In `typing/session/`, `OnionTypingContexts.on` selects the active unit by
identity and keeps the per-body assignment cache. `OnionSessionParts.on`
keeps the extension and binding tables. Scala still declares the unit and
global fields consumed directly by the typing passes, and exposes the
identity-keyed bindings through an immutable Scala map.
