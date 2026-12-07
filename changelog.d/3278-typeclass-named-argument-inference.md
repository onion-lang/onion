### Fixed

- **`a.total(xs = [1, 2])` compiles when `total` is a `[T: Numeric]` method.**
  - Before: E0000 "type Int is expected, but type T is used"; only the positional call worked.
  - Now: the named call infers `T` and passes the instance, as the positional call does.
