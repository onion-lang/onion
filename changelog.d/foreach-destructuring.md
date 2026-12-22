### Added

- **`foreach (x, y) in points` takes apart records, entries, lists and arrays.**
  - Before: E0103 for anything but a `Map`. Any number of names works: `foreach (x, y, z) in ps`.
- **`memo.getOrPut(key) { compute() }` stores what it computes, and the block may use the map itself.**
- **`Char` has `isDigit()`, `isLetter()`, `toUpperCase()`, `digit()` and more.**
- **`xs.zip(ys) { x, y -> x * y }` combines two lists.**

### Fixed

- **`synchronized lock { ... }` compiles.**
  - Before: a syntax error at the top level of a script, and `{ ... }` was read as an argument of `lock`.
