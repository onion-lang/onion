### Fixed

- **`println(1..5)` prints `1..5`, as written.**
  - Before: `Range(1..<6)`, and `Range(empty)` for an empty range.
  - Now: `1..5`, `1..<5`, `5..1`, and `3..` for an open one, like the `Long`, `Char` and date ranges.
