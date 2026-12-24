### Added

- **`duration"1h30m"` is a length of time.** A wrong one is a compile error, E0131.
  - `Timing::sleep`, `Concurrent::every`, `Future::delay`, `awaitTimeout` and an HTTP request's `timeout` take it, beside milliseconds.
- **`future.timeout(duration"2s")` fails with a `TimeoutException` when there is no result in time.** It blocks nothing, so `recover` can give another value.
