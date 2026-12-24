### Added

- **`Concurrent::every(60000L) { ... }` repeats work until it is closed.**
  - A run that throws is logged, and the next one still takes place. Java's `scheduleAtFixedRate` stops silently.
  - `close()` waits for the run in progress. `awaitClose(5000L)` waits no longer than that.
