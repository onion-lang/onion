### Added

- **`tests/*_test.on` can call a top-level function from `src/`.**
  - Before: `twice(21)` was E0005 in a test, unless `twice` was a static method of a class.
  - Now: it resolves. A function in the test file wins; two that fit in `src/` are still E0005.
