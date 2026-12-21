# Self-hosting: the compiler's helpers

The small helpers the whole compiler calls, written in Onion after those in
[self-hosting.md](self-hosting.md). Each is a late source
(`src/main/onion-late/onion/compiler/toolbox/` and `src/main/onion-late/onion/compiler/`). Their Scala stand-ins have been removed.

| Helper | Onion source | Scala stand-in | Forces the stand-in |
|---|---|---|---|
| How a type or a method is named to the user (`Map[String, Int]`, `String -> Int`, `Json::parse`) | `OnionTypeForms.on` | removed | (none) |
| Boxing and unboxing a primitive value | `OnionBoxingRules.on` | removed | (none) |
| Reading a JVM class or descriptor as an Onion type | `OnionTypeConversions.on` | removed | (none) |
| The local names a subtree assigns (`x = e`, `x += e`, `x++`), which decide whether a parameter may be narrowed | `OnionAssignedNames.on` | removed | (none) |
| The text of a compile-time profile (`--profile-compile`, `--verbose`) | `pipeline/CompileProfileReporter.on` | removed | (none) |
| The tag a boundary derivation reads a record component by (`Int`, `String?`, `List[Nested]`) | `OnionComponentTags.on` | removed | (none) |

Scala reaches each one by name through a small interface (`TypeForms`, `BoxingRules`,
`TypeConversions`, `AssignedNames`, `ComponentTags`). `ToolboxGlue` and `AssignedNamesGlue`
answer what Onion cannot read from Scala directly: `Option`s, nested objects, the box
table, and the fields of a case class. The assigned names are Scala sets built by the same
Scala operations in both versions, so they iterate in the same order.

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
| File, string and reader-backed inputs | `InputSource.on`, `source/Sources.on` |
| Source spans, diagnostic values and context | `Location.on`, `DiagnosticValues.on`, `diagnostics/Diagnostic.on` |
| Error and warning codes, including `--Wno` aliases | `SemanticError.on`, `Warning.on` |
| Warning collection and localized messages | `WarningReporter.on`, `toolbox/MessageBundle.on` |
| Syntax error excerpts and expected tokens | `parser/SourceContext.on`, `parser/ExpectedTokenFormatter.on` |

The semantic reporter needs the typed trees, so it is a late source.
`OnionSemanticLog.on` owns the list, cap and duplicate filtering.
`OnionSemanticMessages.on` renders each message. The Scala entry point
keeps the hint types callers still construct.

In `typing/session/`, `OnionTypingContexts.on` selects the active unit by
identity and keeps the per-body assignment cache. `OnionSessionParts.on`
keeps the extension and binding tables. Scala still declares the unit and
global fields consumed directly by the typing passes, and exposes the
identity-keyed bindings through an immutable Scala map.
