### Fixed

- **`xs.flatMap { x -> [x] }` is a `List[Int]` when `x` is an `Int`.**
  - Before: a `List[U]`, so `result[0] + 1` was E0001.
  - Now: the lambda's result fixes the type, also when one branch is `[]`, `[:]`, `Option::none()`
    or `Result::err(...)`.
