### Fixed

- **`Rand::choice(1..6)` now says how to pass a range or a Set where a List is expected.**
  - Before: E0005 with `available: choice(List[T])` and nothing else.
  - Now: a second hint line says to convert it first with `.toList()`, e.g. `(1..6).toList()`.
