### Fixed

- **`new H[Comparable[String]]()` is rejected when `H[A extends Comparable[A]]`.**
  - Before: it compiled, because an applied interface argument was checked against the F-bound by erasure.
  - Now: E0000, as javac reports it; `H[String]` still compiles.
