### Fixed

- **`Y += 1` compiles on an inherited `Byte`/`Short`/`Char` static.**
  - Before: E0000, `Byte` expected but `Int` used.
  - Now: the result narrows, as it does for the class's own static.
