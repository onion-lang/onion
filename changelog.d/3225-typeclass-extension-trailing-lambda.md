### Fixed

- **A `[T: Trait]` extension method takes an untyped trailing lambda.**
  - Before: `"a".m { x -> x + 1 }` was E0005 ("did you mean: trim"); only `"a".m((x: Int) -> x + 1)` compiled.
  - Now: both forms compile and pass the instance the lambda's result picks.
