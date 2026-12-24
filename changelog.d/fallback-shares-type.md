### Fixed

- **`circle ?: new Square(2)` and `option.getOrElse(new Square(2))` compile when both are a `Shape`.**
  - Before: E0001 and E0005. The fallback had to be a `Circle`.
  - Now: the result is the type they share. `orElse`, `orElseGet`, `recover` and `recoverWith` do the same on an `Option`, a `Result`, an `Outcome` and a `Future`.
