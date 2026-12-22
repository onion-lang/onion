### Fixed

- **`-(-128B)` is `128`.**
  - Before: `-128`. `-(-32768S)` wrapped the same way.
  - `-(-5B)` is now an `Int`, like any other `-b`. The literal `-128B` is still a `Byte`.
