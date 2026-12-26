### Added

- **`s?[1..3]` takes a part of a nullable String, List or array.** It is null when `s` is. Before: E0005.

### Fixed

- **`text * n` repeats when `n` came out of a list, a map or a `Pair`.** Before: E0001, because the number was boxed.
- **`xs + 3`, `re"x".findAll(s)`, `val d: BigDecimal = 0.5` and `val a: Int[] = [1]` say what to write instead.**
