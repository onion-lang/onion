### Fixed

- **A trailing lambda also skips a defaulted `List`, `Set` or other interface before it.**
  - Before: with `def task(name: String, deps: List[String] = [], body: () -> void)`, the call `task("clean") { ... }` was E0005.

### Changed

- **`val [a, b] = xs` and `val {a, b} = p` say what to write:** `val (a, b) = ...`.
