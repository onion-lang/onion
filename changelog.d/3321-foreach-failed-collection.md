### Fixed

- **A `foreach` over a value that failed to type no longer reports its loop variable as "not found".**
  - Before: the real error, then `E0002 local variable r is not found` at each use of `r`.
  - Now: only the real error.
