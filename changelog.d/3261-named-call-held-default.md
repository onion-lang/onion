### Fixed

- **A named call above a function whose default reads a later `val` compiles (#3261).**
  - `def a() = b(y = 1, x = 2)` above `val base = 100` and `def b(x: Int, y: Int = base)`.
  - Before: E0043 "unknown parameter name: y". Now: it binds by name, as when `b` comes first.
  - Leaving `y` out there is still E0005, now with the hint naming `base`.
