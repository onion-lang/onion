### Fixed

- **A failed `requires` on a top-level function names just the function.**
  - Before: `reproMain.half() precondition failed: ...` (the script's hidden class name).
  - Now: `half() precondition failed: ...`. A method in a class keeps `Check.positive()`.
