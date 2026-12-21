### Fixed

- **A local `def` that calls itself in return position no longer overflows the stack.**
  - Before: `def count(k: Int, acc: Int): Int` inside a method failed with `stack overflow` at tens of thousands of calls.
  - Now: it is a loop, as in a method or a top-level function.
