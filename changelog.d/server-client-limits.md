### Added

- **`server.limitRequests(600, 60L)` lets one client make 600 requests a minute.** Past that it gets a 429 with `Retry-After`.
- **`server.maxConnectionsPerClient(n)` sets how many connections one client may hold.** The default is 2500 of the 10,000.
