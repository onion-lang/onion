# Self-hosting: the compiler's helpers

The small helpers the whole compiler calls, written in Onion after those in
[self-hosting.md](self-hosting.md). Each is a late source
(`src/main/onion-late/onion/compiler/toolbox/` and `src/main/onion-late/onion/compiler/`). Each keeps its Scala code as the
stand-in, and `-Donion.standins=check` compares the two.

| Helper | Onion source | Scala stand-in | Forces the stand-in |
|---|---|---|---|
| How a type or a method is named to the user (`Map[String, Int]`, `String -> Int`, `Json::parse`) | `OnionTypeForms.on` | `TypeFormatting` | `-Donion.typeforms=scala` |
| Boxing and unboxing a primitive value | `OnionBoxingRules.on` | `Boxing` | `-Donion.boxing=scala` |
| Reading a JVM class or descriptor as an Onion type | `OnionTypeConversions.on` | `OnionTypeConversion` | `-Donion.typeconversion=scala` |
| The local names a subtree assigns (`x = e`, `x += e`, `x++`), which decide whether a parameter may be narrowed | `OnionAssignedNames.on` | `AssignedVariableScanner` | `-Donion.assignednames=scala` |
| The text of a compile-time profile (`--profile-compile`, `--verbose`) | `pipeline/OnionProfileText.on` | `CompileProfileReporter` | `-Donion.profiletext=scala` |
| The tag a boundary derivation reads a record component by (`Int`, `String?`, `List[Nested]`) | `OnionComponentTags.on` | `ScalarConversions.ofAst`/`ofType`, `JsonShapeComponents` | `-Donion.componenttags=scala` |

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

## What stays in Scala, and why

The rest of the compiler's support code is state or plumbing that Scala code drives through
Scala-only features. It moves with the typing passes that use it, not as a stand-in pair:

- `LocalContext`, `LocalFrame`, `LocalScope`: the typing's local environment, opened with
  by-name blocks (`openScope { ... }`) and read on every name lookup.
- `VariableUsageTracker`, `WarningReporter`: per-method state whose warnings come out in
  Scala hash-map order.
- `pipeline/` and `source/`: the phase runner and the source adapters, small classes that
  implement Scala traits.
