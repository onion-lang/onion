### Added

- **`bytes.map { b -> b & 0xff }` works on an array of numbers, and gives a `List`.** Before: E0005, which told you to write
  `toList()` first. `a.sorted` and `a.isEmpty` need no parentheses either.
- **`val fact: (Int) -> Int = n -> if n <= 1 { 1 } else { n * fact(n - 1) }` compiles.** Before: E0005, `fact` not found.

### Fixed

- **`names?.map { n -> n.trim() }` works on a nullable array.** Before: a `VerifyError` when the program started.
