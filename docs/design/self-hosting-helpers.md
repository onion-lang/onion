# Self-hosting: the compiler's helpers

The small helpers the whole compiler calls, written in Onion after those in
[self-hosting.md](self-hosting.md). Each is a late source
(`src/main/onion-late/onion/compiler/toolbox/`). Each keeps its Scala code as the
stand-in, and `-Donion.standins=check` compares the two.

| Helper | Onion source | Scala stand-in | Forces the stand-in |
|---|---|---|---|
| How a type or a method is named to the user (`Map[String, Int]`, `String -> Int`, `Json::parse`) | `OnionTypeForms.on` | `TypeFormatting` | `-Donion.typeforms=scala` |
| Boxing and unboxing a primitive value | `OnionBoxingRules.on` | `Boxing` | `-Donion.boxing=scala` |
| Reading a JVM class or descriptor as an Onion type | `OnionTypeConversions.on` | `OnionTypeConversion` | `-Donion.typeconversion=scala` |

Scala reaches each one by name through a small interface (`TypeForms`, `BoxingRules`,
`TypeConversions`). `ToolboxGlue` answers what Onion cannot read from Scala directly:
`Option`s, nested objects and the box table.

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |
| Test suite in English and Japanese locales | `testFull` passes in both |
