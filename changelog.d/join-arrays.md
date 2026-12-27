### Added

- **`a + b` joins two arrays of one type.** `bytes + more` was E0001.
- **`do[M] { ... }` works with a class that has `flatMap` and `map`.** Before, the method had to be called `bind`.
- **`n.toBigDecimal()`** for an `Int`, a `Long` and a `Double`; `0.1.toBigDecimal()` is exactly 0.1.

### Changed

- **More errors say what to write.** `var x = null; x = "a"`, `try (c) { }`, `type T = Int` inside a class, `enum E derive!(Json)`, `n.coerceIn(1, 3)`.
