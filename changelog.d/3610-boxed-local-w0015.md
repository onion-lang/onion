### Fixed

- **`foreach s in [1, 2] { f(s) }` no longer warns W0015 when `f` takes an `Int`.**
  - Before: a local holding an element of a `List[Int]` (a `foreach` variable, or `val n = xs[0]`) warned about a possible NullPointerException when unboxed.
  - Now: no warning, as for `f(xs[0])`. A `var` that is reassigned, or a value from `Map.get`, still warns.
