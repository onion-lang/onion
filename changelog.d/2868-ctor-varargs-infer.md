### Fixed

- **`new Box(1, 2, 3)` infers `T` for a `def this(xs: T...)` constructor.**
  - Before: E0066 raw type; only `new Box[Int](1, 2, 3)` worked.
  - Now: `T` is inferred from the spread arguments, as for a generic varargs method.
