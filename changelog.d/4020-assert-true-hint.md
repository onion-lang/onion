### Fixed

- **`assertTrue(x)` in a `FunSuite` now says what to write instead.**
  - Before: E0005 with no hint.
  - Now: `did you mean: assert(condition)`; `assertFalse` points at `assert(!condition)`, `assertEqual` at `assertEquals`.
