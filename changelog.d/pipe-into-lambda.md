### Added

- **`x |> { v -> ... }` calls a lambda with `x`.** `v` takes the type of `x`. After `m[key] |>`, it is a `T?`.
  - Before: a syntax error; only a named function could stand after `|>`.
  - `((x) -> x + 1)(41)` needs no parameter type either.
