### Fixed

- **A nested type may stand before `throws` and before an operator.**
  - Before: `def get(): Http.Response throws Exception` and `e is Map.Entry == true` were syntax errors at the dot.
  - Now: both compile.
