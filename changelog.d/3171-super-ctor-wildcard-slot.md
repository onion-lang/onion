### Fixed

- **`class S extends ArrayList[String](List::of(1, 2))` is E0021.**
  - Before: it compiled, then threw a ClassCastException at the first `get`.
  - Now: E0021 at the `extends`, as `new ArrayList[String](List::of(1, 2))` already gave.
- **A list literal takes its element type from a `Collection` or `Iterable` target.**
  - Before: `val it: Iterable[Object] = ["a"]` was E0000.
  - Now: it compiles, as `val xs: List[Object] = ["a"]` does.
