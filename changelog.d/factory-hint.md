### Changed

- **`new LocalDate(2026, 1, 2)` says to write `LocalDate::of(Int, Int, Int)`.**
  - The error names the static methods that give an object when a class has no public constructor.
  - `new List[Int]()` suggests `[]`, and `new Map[K, V]()` suggests `[:]`.
