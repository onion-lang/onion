### Fixed

- **`sum(arr)` with an `Int[]` no longer hints `Stats::sum(...)` (#3133).**
  - Before: the hint named `Stats::sum`, and following it gave another E0005.
  - Now: no hint, since no `Stats::sum` takes an array.
