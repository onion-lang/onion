### Fixed

- **`val y = { return 1 }` compiles.**
  - Before: I0000, an internal compiler error. The same went for an initializer that always throws or breaks.
