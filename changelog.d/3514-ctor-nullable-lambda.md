### Fixed

- **`new R((x) -> x + 1)` compiles when the constructor parameter is `(Int -> Int)?`.**
  - Before: E0052 "lambda parameter x must specify a type".
  - Now: the lambda takes its parameter types from `F?`, as a method argument already did (#3318).
