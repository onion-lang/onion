### Changed

- **`Csv::stringify` takes rows of any values**, such as `[["Ann", 300], ["Bob", null]]`; a null is an empty cell.
  - Before: only strings (E0005).

### Fixed

- **`val seen: Set[N] = [].toSet` compiles for a type parameter `N`.** Before: E0000.
- **`xs.fold([[]]) { acc, x -> ... }` takes the type it is declared to have**, such as `List[List[Int]]`. Before: E0000.
- **`case n: JInteger => n + 1` has no false W0015:** a value that passed a type test is not null. For a `Boolean`,
  the warning now suggests `x ?: false`, not `x ?: 0`.
