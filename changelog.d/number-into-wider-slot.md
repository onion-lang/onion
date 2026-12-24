### Fixed

- **`val xs: List[Double] = [1, 2.5]` compiles, and so does `val o: Option[Long] = Option::some(1)`.**
  - Before: E0000 or E0005. `val d: Double = 1` was fine, but a number inside a list, a map or an `Option` had to be written `1.0` or `1L`.
  - Now: the `Int` is widened there too, also in `xs.add(1)`, `m["a"] = 1` and `new Box[Double](1)`.
