### Fixed

- **`xs[0].twice()` compiles for a `List[Int]` when `twice` is an `extension Long`.**
  - Before: E0005, though `n.twice()` on an `Int` and `f(xs[0])` both worked.
  - Now: the element widens to `Long`, as an argument does. An `extension Int` still comes first.
