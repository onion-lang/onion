### Added

- **A contract can say that the other elements stay as they were.**
  - `ensures (0..<xs.length).all { i -> i == at || xs[i] == old(xs[i]) }` is proved like any other clause.
  - Before: `old(...)` inside a lambda was always `E0107`. It still is in a `history`. `--contracts runtime` does not check such a clause (`W0026`).
