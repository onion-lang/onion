### Added

- **`server.accessLog()` logs every request**, with its status, time, size and client. `ONION_LOG_FORMAT=json` makes it JSON.
- **`req.id()` names a request in the log.** An exception from a handler is logged with the same `id` and its stack trace.
- **`server.metrics()` returns counts and timings by route, in Prometheus's format.**
