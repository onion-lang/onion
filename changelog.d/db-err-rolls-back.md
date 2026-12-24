### Breaking

- **`db.transaction { ... }` rolls back when its block returns a `Result.Err`.**
  - Before: the updates made before the `Err` were committed.
  - Now: they are undone, and the call returns the `Err`. See `docs/migration/pre-1.0.md`.
