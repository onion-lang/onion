### Fixed

- **A lambda in a `finally` block may capture a local declared in that block.**
  - Before: when the `try` could also `return`, `break` or `continue`, the program failed to load with a `VerifyError`.
