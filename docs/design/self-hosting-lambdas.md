# Self-hosting: typing lambdas and re-typed arguments

Two parts of expression typing, written in Onion after those in
[self-hosting-typing.md](self-hosting-typing.md). Each is a late source
(`src/main/onion-late/onion/compiler/typing/`). The lambda part's Scala stand-in is removed; the other keeps its Scala code as the stand-in, and
`-Donion.standins=check` compares the two.

| Part | Onion source | Scala stand-in | Forces the stand-in |
|---|---|---|---|
| A lambda typed against its target: parameter types, inferred result, the body's frame, the void-tail rule; and whether a body gives a value, for overload choice | `OnionClosures.on` | none: removed, the seed compiles it | none |
| Call arguments re-typed against the parameter the call resolves to (`takes(Result::ok(7))`, a lambda whose result the call's target fixes) | `OnionArgumentRetyping.on` | `ArgumentExpectedTypeRetyping` | `-Donion.argumentretyping=scala` |

Scala reaches each one by name through a small interface (`Closures`, `ArgumentRetyping`).
Each takes a host of its own, `ClosureHost` or `RetypingHost`. A host answers what Onion
cannot read from Scala directly: a frame opened around a block, suppressed reporting,
`Option`s, Scala sequences and maps, and the typed tree's case classes.

The Onion part and the stand-in keep separate memos of a lambda's inferred result. The host
builds the memo key (the lambda, its parameter types, what its body sees), so both key the
same way.

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |
| Test suite in English and Japanese locales | `testFull` passes in both |
