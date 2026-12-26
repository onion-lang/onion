### Added

- **A variable that holds a function goes where Java expects an interface.**
  - `sizes.computeIfAbsent("abc", size)`, `new Thread(job)` and `val g: Function[String, Int] = size` compile.
  - Before: E0005, E0021 or E0000, and you wrote `s -> size(s)`.
- **`new Grid(2, 3, (r, c) -> r * 3 + c)` needs no type arguments.**
  A lambda without parameter types was E0066 in a generic class's constructor.
