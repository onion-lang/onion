### Added

- **A `Result[Int, Overdrawn]` is a `Result[Int, Refusal]`, when an `Overdrawn` is a `Refusal`.**
  - Before: E0000, and each call that can fail in one way needed a `mapError` in a function that can fail in several.
  - The same for `Option`, `Outcome`, `Future`, `Pair` and function types: a `Shape -> Circle` is a `Circle -> Shape`.
  - A `List`, a `Map` and your own classes keep their exact type.
- **`flatMap` and `do[Result]` join errors of different kinds** into the type they share.
