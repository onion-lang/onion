### Added

- **Lists, ranges and sets have more tools:** `combinations(n)`, `permutations()`, `chunkWhile { a, b -> .. }`, `filterNot`, `maxOf`, `minOf` and `isSorted()`.
  - `[1, null].filterNotNull()` is a `List[Int]`, `rows.transpose()` turns rows into columns, and `xs.getOrNull(9)` is null outside the list.
- **`12.gcd(18)`, `'a'.code()` and `"ff".toInt(16)`.** The last one is the other way of `255.toRadix(16)`.

### Fixed

- **A `List[Int?]` goes to a function of `Iterable[T?]`.** Before: E0000, for each primitive type.
- **`extension Iterable[Int?]` and `extension Iterable[String?]` may stand in one file.** Before: E0102.
