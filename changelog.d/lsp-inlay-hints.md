### Added

- **The editor shows inferred types and parameter names in the code (inlay hints).**
  - `val ys = xs.map { … }` shows `val ys: List[Int]`; `connect("db", true)` shows what `true` is for.
  - Lambda parameters, loop variables and destructured names show their types too.

### Fixed

- **Hover and completion name a nested class with the class around it.** `Proc.Result` was shown as `Result`.
