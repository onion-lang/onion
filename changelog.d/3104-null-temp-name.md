### Fixed

- **A null record in `val (a, b) = ...` or `copy(..)` no longer names `symbol#0`.**
  - Before: `null value used: Cannot invoke "P.a()" because "symbol#0" is null`.
  - Now: `null value used: Cannot invoke "P.a()"`, at the right line.
