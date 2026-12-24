### Added

- **`class Parser(private val src: String)` keeps the field private.** `protected` and `internal` work too. Before: a syntax error.
- **`def this { ... }` beside a primary constructor runs on every `new`, after the fields are set.** Before: E0087.

### Fixed

- **An error inside a lambda passed to `new T(...)` is reported alone.** Before: E0052 followed for each of the lambda's parameters.
