### Fixed

- **A top-level `val` with a literal value reads that value from a class in another file's run.**
  - Before: `val k = 5` in `A.on` read as `0` when `B.on` was the entry point.
  - Now: `5`. A non-literal `val` is still set only when its own script runs.
