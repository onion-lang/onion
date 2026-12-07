### Fixed

- **`n?.ap { x -> x + 1 }` compiles when `n` is an `Int?`.**
  - Before: E0052, "lambda parameter x must specify a type".
  - Now: the parameter is inferred, as for object receivers.
