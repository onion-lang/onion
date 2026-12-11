### Fixed

- **A `Server` handler that throws prints one line naming the request (#3516).**
  - Before: a raw JVM trace with ten JDK frames, and no word of which request failed.
  - Now: `app.on:3: error in handler for GET /boom: RuntimeException: kaboom`. The client still gets `500`; `--stacktrace` shows the full trace.
