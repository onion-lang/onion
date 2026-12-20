### Changed

- **`--contracts runtime` reports the same history counterexample (E0112) as `check`.**
  - Before: `history n >= old(n)` with `n = n + 1` was E0112 under `check` but compiled under `runtime`.
  - Now: both modes report E0112 with the breaking state (`n = 2147483647`); `runtime` only adds guards.
