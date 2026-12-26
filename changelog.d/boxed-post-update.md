### Fixed

- **`i++` and `i--` work on a number from a `Pair`.** `var (i, j) = new Pair(0, 0)` followed by `i++` was E0001; `i += 1` already compiled.
