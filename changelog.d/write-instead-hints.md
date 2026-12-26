### Added

- **`xs.indices` and `xs.lastIndex` give the positions of a list.** `xs.indices` is `0..<xs.size`.

### Changed

- **About 40 forms from other languages now get an error that says what Onion writes.**
  - Operators: `2 ** 3`, `1 < x < 5`, `"a" to 1`, `x := 1`, `a <=> b`.
  - Names: `nil`, `True`, `len(xs)`, `m.entries`, `Array[Int]`.
  - Forms: `{"a": 1}`, `|x| x + 1`, `(Int, Int)` as a type.
