### Fixed

- **`lock.release()` without a matching `acquire()` explains itself.**
  - Before: a bare `java.lang.IllegalMonitorStateException` with no message.
  - Now: `IllegalStateException: Concurrent: release() without a matching acquire() on this thread`.
