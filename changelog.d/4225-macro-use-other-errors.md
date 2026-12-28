### Fixed

- **A `name!(...)` use that fits no form no longer hides the file's other errors.**
  - Before: only its E0123 was reported, and a type error two lines later appeared on the next compile.
  - Now: both are reported in one run.
