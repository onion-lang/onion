### Changed

- **`xs.sortedBy { x -> key }` and `sortedByDescending` ask for each key once.** Before, they asked again at every comparison.
  - A sort by an `Int` or a `String` key takes about half the time.
