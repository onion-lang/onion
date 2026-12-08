### Fixed

- **A missing type-class instance now says so.**
  - Before: `E0003 type instance Show[String] is not found. Check spelling or add an import.`, and `Show[Double]::show(1.5)` named the internal class `Show$$Double`.
  - Now: `E0003 no instance Show[Double] is declared. Declare one: instance Show[Double] { ... }`.
