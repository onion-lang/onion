### Fixed

- **`(1..10).sum()` and `sum()` on any `Iterable` compile.**
  - Before: E0005, "did you mean: size"; only a `List` had `sum`.
  - Now: `55`, with the same exact, element-typed sum as a `List`.
