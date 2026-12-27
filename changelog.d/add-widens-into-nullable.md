### Fixed

- **`xs << 1` on a `List[Long?]` adds a `Long`.**
  - Before: it stored an `Int`, and reading the element threw a `ClassCastException`.
