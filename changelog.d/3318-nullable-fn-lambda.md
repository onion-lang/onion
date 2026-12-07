### Fixed

- **A lambda gets its parameter types from a nullable function type (#3318).**
  - Before: `val n: Function1[Int, Int]? = (x) -> x * 3` was E0052.
  - Now: it compiles, as it does without the `?`.
