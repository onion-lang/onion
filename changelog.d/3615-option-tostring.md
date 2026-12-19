### Changed

- **`println` of an `Option`, `Result` or `Outcome` prints like an Onion record.**
  - Before: `Some[value=1]`, `None[]`, `Err[error=bad]`.
  - Now: `Some(value=1)`, `None()`, `Err(error=bad)`, the same form as `Circle(radius=1.0)`.
