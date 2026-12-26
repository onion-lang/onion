### Breaking

- **`Result::ok(1)` beside `Result::err("no")` is a `Result[Int, String]`.** Before: `Result[?, ?]`, whose value was of no use.
  - It holds for the branches of `if`, `match` and `try`, for the results of a lambda, and for a list.
  - A `var` that later takes another type needs its type written: `var r: Result[Object, String] = ...`.
