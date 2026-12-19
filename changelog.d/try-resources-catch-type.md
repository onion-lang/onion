### Fixed

- **A `catch` after `try (val r = ...)` can use the exception at its declared type.**
  - Before: `catch e: IOException { describe(e) }`, with `describe(e: IOException)`, failed to load with `VerifyError`.
  - Now: it runs.
