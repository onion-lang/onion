### Changed

- **A `tool` prints its result when the result is not `Int` or `void`.**
  - Before: `tool name(): String { return "Ann" }` printed nothing and exited 0.
  - Now: it prints `Ann` and exits 0. An `Int` result is still the exit code and is not printed.
