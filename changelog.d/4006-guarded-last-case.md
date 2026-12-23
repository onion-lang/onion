### Fixed

- **A statement `match` whose last case is guarded and has no `case _` compiles.**
  - Before: `def h(n: Int): void { n match { case k if k > 1 => println(k) } }` stopped with I0000.
  - Now: when the guard fails, nothing runs.
