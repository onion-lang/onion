### Added

- **A `Map` has `filterNot`, `sortedByDescending`, `take`, `join`, `removeIf`, `isNotEmpty` and `m - keys`.**
  `counts.sortedByDescending { word, n -> n }.take(3)` gives the three most frequent words.

### Fixed

- **A script may hold a `//> using` line in a `"""` text.** It was refused as a directive after code.
