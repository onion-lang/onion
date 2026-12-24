### Added

- **A list of pairs becomes a map: `names.zip(ages).toMap()`.** So does a list of a map's entries.
- **A text has `take`, `drop`, `takeLast`, `dropLast`, `takeWhile`, `dropWhile` and `toList`.** `"2026-12-24".take(4)` is `"2026"`; a number past the end is no error.
- **A list has `takeLast`, `dropLast` and `scan`.** `[1, 2, 3].scan(0) { acc, x -> acc + x }` is `[0, 1, 3, 6]`.

### Fixed

- **`xs.sum` works without its parentheses.** Before: E0004, while `xs.sum()` compiled.
- **An `extension[T] List[List[T]]` no longer claims a `List[String]`.** The error is E0005 alone, and another block of that name is found.
