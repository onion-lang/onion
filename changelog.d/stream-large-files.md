### Added

- **`Files::withLines(path) { lines -> ... }` and `Csv::withRecords(path) { rows -> ... }` read a large file bit by bit.** The block gets a `Lazy`, so `filter`, `take` and `find` read no further than they must. The file is closed when the block ends. `Csv::withRows` is the same without a header.

### Fixed

- **`extension[T extends Object] List[T?] { ... }` is found on a list whose elements may be null.** Before: E0005.
- **`xs.filterNotNull` works without parentheses.** Before: E0004, while `xs.filterNotNull()` compiled.
