### Fixed

- **A bare `millis()`, `nextInt(10)`, `uuid()` or `sleep(100L)` now says where the function lives.**
  - Before: E0005 "not found", with no hint.
  - Now: `hint: millis is a static member of Timing, which is not a default import -- call it as Timing::millis(...).`
