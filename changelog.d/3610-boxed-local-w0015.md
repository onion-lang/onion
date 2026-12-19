### Fixed

- **`foreach s in [1, 2] { f(s) }` no longer warns W0015 when `f` takes an `Int`.**
  - Before: a local holding an element of a `List[Int]` (a `foreach` variable, or `val n = xs[0]`) warned about a possible NullPointerException when unboxed.
  - Now: no warning when Onion made the list (a literal, a range, an Onion method's result). A list from a Java call (`Arrays::asList(...)`) still warns: it may hold nulls.
