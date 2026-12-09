### Added

- **A top-level `def` of one source file is callable from the other files of the build.**
  - Before: `helper(1)` from `tests/x_test.on` or another `src/` file was E0005; helpers had to sit in a class.
  - Now: it resolves when exactly one other file declares it. The file's own function wins; two declarations elsewhere stay E0005.
