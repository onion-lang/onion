### Added

- **A server in `await()` answers the requests in flight before SIGTERM or Ctrl-C ends it.** Before: they were cut off.
- **`server.graceSeconds(n)` sets how long `stop()` waits for them.** The default is now 5 seconds; it was 1.
