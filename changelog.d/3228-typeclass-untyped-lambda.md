### Fixed

- **A `[T: Trait]` function called with an untyped lambda gets its instance.**
  - Before: `g { x -> x + 1 }` or `C::k(3) { s -> s + "!" }` compiled, then failed with "null value used".
  - Now: it runs, as the typed-lambda form `g((x: Int) -> x + 1)` already did.
