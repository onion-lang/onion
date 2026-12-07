### Fixed

- **`k()` on a function-valued field compiles inside a top-level `def` or `static def` (#3043).**
  - Before: E0005 with a hint to drop the parentheses.
  - Now: the call runs, as `k.call()` already did. Instance fields in a `static def` are still rejected.
