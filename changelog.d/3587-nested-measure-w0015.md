### Fixed

- **`val c: Int = Timing::measure { Timing::measure { 3 } }` no longer warns W0015.**
  - Before: the outer call warned about unboxing a possibly-null value.
  - Now: a nested `Timing::measure`/`withLock` whose own body is non-null counts as non-null.
