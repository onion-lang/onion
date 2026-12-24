### Added

- **A list, a range and a set have more of the usual methods:** `zipWithNext`, `splitAt`, `distinctBy`, `onEach`, `indexOfLast`, `findLast`, `windowed(size, step)`, and `groupBy(key, value)`.
  - A list of pairs has `unzip()`, and a map has `sortedByKey()`.
- **A text is cut at a separator with `substringBefore`, `substringAfter`, `substringBeforeLast` and `substringAfterLast`.** `"a.tar.gz".substringAfterLast(".")` is `"gz"`.
- **`"=" * 40` repeats a text.** Before: E0001.

### Changed

- **More names from other languages get a hint.** `xs.skip(1)` says `did you mean: drop`; so do `limit`, `some`, `every`, `sliding`, `findIndex`, `shuffled` and others.
