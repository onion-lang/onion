### Breaking

- **After `case null =>`, the `k` of `case k =>` is not null.** `n match { case null => -1; case k => k + 1 }` compiles.
  - Before: `k` was an `Int?`, and `k + 1` was an error.
  - Where `[k]` must be a `List[Int?]`, write the type (`docs/migration/pre-1.0.md`).
