### Changed

- **Samples and the stdlib reference write function types as arrows.**
  - Before: `run/` and `reference/stdlib.md` used `Function1[Int, Int]` in 12 files.
  - Now: `Int -> Int`, `(Int, Int) -> Int`, `() -> Int`. The types are the same; the stdlib page now says so.
