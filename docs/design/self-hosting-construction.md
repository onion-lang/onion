# Self-hosting: typing `new`, arrays and indexing

> **Historical.** The Scala classes, stand-ins and `-Donion.standins` switches named below are
> gone: the compiler is all Onion. The Onion files and the behaviour described are current. See
> [status and verification](self-hosting-endgame.md).

How the compiler types `xs[i]`, `new T[n]` and `new C(...)`, written in Onion. The Scala
stand-in is deleted: `ConstructionTyping` only delegates (see
[self-hosting-bootstrap.md](self-hosting-bootstrap.md), "Late sources").

| Part | Onion source (`src/main/onion-late/onion/compiler/typing/`) | Stand-in | Forced by |
|---|---|---|---|
| Indexing and array creation | `OnionConstructionTyping.on` | deleted (`ConstructionTyping` delegates) | deleted |

## Indexing and array creation

| Expression | Typed as | Errors |
|---|---|---|
| `xs[i]` on an array | the element; the index unboxed to an integer | E0000 for a non-integer index |
| `xs[i]` on an object | `xs.get(i)` at the receiver's type arguments | E0005 when there is no `get`; E0070 for a nullable receiver; E0057 for a bare `[T]` |
| `m[1]` on a `Map[Long, V]` | the `Int` index widened to `Long`, so the lookup finds the key (#2825) | |
| `xs?[i]` | the same, null when `xs` is null; the element type becomes nullable | |
| `new T[n][m]`, `new T[n][]` | an array with one dimension per size, plus the empty ones | E0070 for a nullable size, E0000 for a non-integer one |
| `new T[] { a, b }` | a one-dimensional array; each value typed against `T` | E0000 for a value not assignable to `T` |

## Helpers for `new C(...)`

The helpers the constructor resolution uses are Onion code too, in the same file:

- the varargs fallback: `new ProcessBuilder("echo", "x")` spreads into `String...` (#2839); of
  several, the most specific wins (#2868), else E0022;
- boxing against the substituted signatures: `new Pair[String, Integer]("x", 42)`;
- retyping a list or map literal, or a generic call, against a constructor's slots, so
  `new Simple[Int](1, [])` finds `List[Int]` (#232); with overloads, only a unique fit (#2841);
- E0013 for a constructor `new` may not name (#2827);
- E0000 for `null` into a slot whose type argument is a primitive (#2991);
- W0012 for `null` into a non-null parameter of an Onion constructor (#2464).

## `new C(...)`

The rest of `new C(...)` is Onion code as well, so the whole of `ConstructionTyping` now has an
Onion version. In order, it:

1. finds the class: the expected type's arguments for a bare generic class
   (`val b: Box[String] = new Box("x")`), else ones inferred from the arguments (#305), else
   the type as written (E0066 for a bare generic nothing pins);
2. rejects a primitive (`new Double(1.5)`, E0092) and an abstract class (E0038);
3. resolves a call with named arguments by name, defaults filled (E0043, E0044, E0045);
4. types lambda arguments against the one constructor the other arguments leave (#2919, #2950);
5. types the rest, retrying list/map literals and generic calls against the constructor (#1399);
6. picks the most specific accessible constructor, then the default-parameter and varargs
   fallbacks; none is E0021, two are E0022.

The Onion code reaches the typing through `ConstructionHost`.
