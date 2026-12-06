### Fixed

- **A cyclic `conforms` now reports only E0016.**
  - Before: a correct call `i.b()` across the cycle also got E0005 with `did you mean: a`, and `val j: J = i` got E0000.
  - Now: those follow-on errors are gone; fix the cycle and the call compiles.
