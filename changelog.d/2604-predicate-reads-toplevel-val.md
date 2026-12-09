### Fixed

- **A closed predicate that reads a top-level `val` is no longer called false at build time.**
  - Before: E0113, because the build saw the `val` uninitialised.
  - Now: the build skips it with a "did not run" warning.
