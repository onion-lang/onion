### Fixed

- **A `def` inside a block now hides a top-level function or method of the same name.**
  - Before: `label()` silently called the outer `label`, and the local one was reported as an unused variable (W0001).
  - Now: the local `def` is called. Arguments it cannot take are a compile error, never a call to the outer function.
