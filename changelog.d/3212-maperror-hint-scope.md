### Fixed

- **The `.mapError` hint on a `do` block bind appears only for `do[Result]`.**
  - Before: `do[Option]` and `do[Future]` blocks with a `Result` bind also said "convert with `.mapError`", and the example used names the user never wrote (`q(a)`).
  - Now: only a `Result` bind whose error type differs gets the hint, with a generic `bind.mapError(toMyError)` example.
