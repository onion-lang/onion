### Fixed

- **`return Result::err(new Missing(name))` fits a `Result[Int, Problem]`.**
  - Before: E0000, because the error type was read as `Missing`, not as its supertype `Problem`.
  - Now: the expected type decides. It holds for every generic call, such as `Option::some(circle)`.
- **A lambda picks the overload that takes a function over one that takes a `String`.**
  - Before: `f("a") { x -> ... }` could be E0052 when `f(String, String)` existed too.
