### Fixed

- **`two!(null, "x")` compiles when both slots are `Expr[T]`.**
  - Before: E0123, because the `null` fixed `T` first.
  - Now: a `null` leaves `T` open, and `"x"` makes it a `String`, as `two!("x", null)` already did.
