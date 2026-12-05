### Fixed

- **A lambda with an early `return` keeps its inferred type when it holds another such lambda.**
  - Before: `val f = () -> { val g = () -> { return "a" }; return g() }` then `val s: String = f()` was E0000 "String is expected, but Object is used".
  - Now: it compiles; `f` returns `String`.
