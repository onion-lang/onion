# Self-hosting: typing `new`, arrays and indexing

How the compiler types `xs[i]`, `new T[n]` and `new C(...)`, written in Onion. The Scala code
stays as the stand-in, and `-Donion.standins=check` compares the two (see
[self-hosting-bootstrap.md](self-hosting-bootstrap.md), "Late sources").

| Part | Onion source (`src/main/onion-late/onion/compiler/typing/`) | Stand-in | Forced by |
|---|---|---|---|
| Indexing and array creation | `OnionConstructionTyping.on` | `ConstructionTyping` | `-Donion.construction=scala` |

## Indexing and array creation

| Expression | Typed as | Errors |
|---|---|---|
| `xs[i]` on an array | the element; the index unboxed to an integer | E0000 for a non-integer index |
| `xs[i]` on an object | `xs.get(i)` at the receiver's type arguments | E0005 when there is no `get`; E0070 for a nullable receiver; E0057 for a bare `[T]` |
| `m[1]` on a `Map[Long, V]` | the `Int` index widened to `Long`, so the lookup finds the key (#2825) | |
| `xs?[i]` | the same, null when `xs` is null; the element type becomes nullable | |
| `new T[n][m]`, `new T[n][]` | an array with one dimension per size, plus the empty ones | E0070 for a nullable size, E0000 for a non-integer one |
| `new T[] { a, b }` | a one-dimensional array; each value typed against `T` | E0000 for a value not assignable to `T` |

The Onion code reaches the typing through `ConstructionHost`.
