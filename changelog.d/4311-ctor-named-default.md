### Fixed
- **`new C(a = 1)` calls `C(a: Int)` beside `C(a: Int, b: Int = 2)`.**
  - Before: E0022, ambiguous between the two constructors.
  - Now: the constructor that needs no default wins, as `new C(1)` and methods already do.
