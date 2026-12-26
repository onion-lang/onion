### Fixed

- **`Math::max(id(1), 2)` is `2`, not `2.0`.** A number that a generic function returns keeps its type when an
  overload is chosen. The same goes for `f(1, Option::some(1))`.
- **The element of a `[null]` can be passed on.** `new T([null][0])` compiled, and the JVM refused it.
- **`null match { ... }` compiles.** It was E0000 or an internal error.
- **`id(f())` with an `f` that returns `void` is E0005** instead of an internal error.

- **A name bound by a `case` inside a nested generic call is read correctly.** Some such programs compiled, and
  the JVM refused them with a `VerifyError`.

### Changed

- **`println(f())` says that `f` returns `void`.** The hint asks to call it as a statement of its own.
