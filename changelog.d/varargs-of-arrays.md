### Fixed

- **`JList::of[String[]](row)` works in a program that also uses `String[][]`.**
  - Before: `ArrayStoreException` when it ran.
