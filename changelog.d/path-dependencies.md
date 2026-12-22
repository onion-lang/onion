### Added

- **A project can use another one by path: `greeter = { path = "../greeter" }` in `[dependencies]`.**
  - Its classes and top-level functions can be used directly, and its own dependencies come along.
  - `build`, `run`, `test` and `package` build it first, and rebuild when it changes.
