### Fixed

- **`val r = println(1)` now says the call returns no value.**
  - Before: `E0000 type Object is expected, but type void is used. Consider a cast ...`
  - Now: the same E0000 without cast advice, plus a hint to drop `r =` and call it as a statement.
