### Added

- **`Server` answers a browser that has a file already with a 304.** Files carry `ETag`, `Last-Modified` and `Cache-Control: no-cache`.
- **Parts of a file can be asked for (`Range`, 206).** A video can be wound forward, and a broken download goes on.
- **Text, JSON and scripts are sent as gzip to clients that take it.** `server.compress(false)` turns it off.
