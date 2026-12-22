### Security

- **Slow clients no longer stop a `Server`.**
  - Before: eight clients that stopped halfway through a body, or did not read their answer, blocked everyone else.
  - Now: only running handlers take a turn, and a client that sends or takes next to nothing is cut off.
- **A request path without its leading slash is a 400.** Before: `GET admin/x` reached the route `/admin/x`, past a filter that looks for `/admin`.
- **Unfinished uploads and WebSocket messages cannot fill the memory.** Past a quarter of the heap, a request is a 503.
- **A 64 KB line between chunks is refused at once.** Before: it kept a processor busy for 15 seconds.
- **`Json::parse` refuses an integer of more than 1000 digits.** Before: the time grew with the square of the length.
- **A request cannot add lines to the server's error log.**

### Added

- **`server.maxConcurrent(n)` sets how many handlers run at once.** The default is now 64; it was 8.

### Changed

- **`Server` refuses an HTTP/1.1 request without exactly one `Host` header**, as the standard requires.

### Fixed

- **A WebSocket or feed that sends often no longer drops a listening client after 30 seconds.**
- **A response header that holds a line break is a 500.** Before: the connection closed without an answer.
- **The `Date` header is valid on the first nine days of a month.**
