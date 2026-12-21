# Self-hosting: typing lambdas and re-typed arguments

> **Historical.** The Scala classes, stand-ins and `-Donion.standins` switches named below are
> gone: the compiler is all Onion. The Onion files and the behaviour described are current. See
> [status and verification](self-hosting-endgame.md).

Two parts of expression typing, written in Onion after those in
[self-hosting-typing.md](self-hosting-typing.md). Each is a late source
(`src/main/onion-late/onion/compiler/typing/`), and has no Scala copy.

| Part | Onion source | Reached from Scala through |
|---|---|---|
| A lambda typed against its target: parameter types, inferred result, the body's frame, the void-tail rule; and whether a body gives a value, for overload choice | `OnionClosures.on` | `ClosureTyping` |
| Call arguments re-typed against the parameter the call resolves to (`takes(Result::ok(7))`, a lambda whose result the call's target fixes) | `OnionArgumentRetyping.on` | `ArgumentExpectedTypeRetyping` |

Scala reaches each one by name through a small interface (`Closures`, `ArgumentRetyping`).
Each takes a host of its own, `ClosureHost` or `RetypingHost`. A host answers what Onion
cannot read from Scala directly: a frame opened around a block, suppressed reporting,
`Option`s, Scala sequences and maps, and the typed tree's case classes. The host also builds
the memo key of a lambda's inferred result (the lambda, its parameter types, what its body
sees).

The seed compiler (stage 0) builds the late sources, so every compiler built from this
repository has both parts. One without them stops with an internal error.

## History

- #3724 ported both parts, with the Scala code kept as a stand-in
  (`-Donion.closures=scala`, `-Donion.argumentretyping=scala`). `-Donion.standins=check`
  found no difference over the whole suite.
- The stand-ins were deleted once the seed compiler built the late sources (#3757).
