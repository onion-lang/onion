### Fixed

- **`r.fold(e -> [], xs -> xs)` compiles: the results of two lambdas join, as the branches of an `if` do.**
  - Before: E0000, `List[Object]` against `List[Int]`. The same for `Result::err(e)` beside `Result::ok(x)`, `0` beside `2.5`, and a lambda that only throws.
  - A lambda that gives `null` makes the result nullable: `r.fold(e -> null, x -> x)` is an `Int?`.
- **Lambdas that do not agree are reported once, not twice.**
