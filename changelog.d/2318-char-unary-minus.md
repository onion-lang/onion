### Fixed

- **`-c` on a `Char` is an `Int`, as in Java.**
  - Before: typed `Char` but held -97, so `println(-c)` crashed while boxing.
  - Now: `-c` and `+c` are `Int`; `val d: Char = -c` is a type error.
