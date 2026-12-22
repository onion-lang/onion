### Fixed

- **`server.graceSeconds(0).stop()` no longer answers a request it cuts off.**
  - Before: the cut-off client sometimes got a 500 for the interrupted handler.
  - Now: its connection closes with no answer, every time.
