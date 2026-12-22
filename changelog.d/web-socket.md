### Added

- **`server.webSocket("/rooms/:id") { socket -> ... }` routes WebSockets.** `socket.send`, `onText`, `onBytes` and `onClose` do the rest.
- **A web app works in any number of tabs.** `api.subscribe` listens over a WebSocket, and over server-sent events where a proxy lets none through.
  - Before: a browser opened six streams to a server, and the seventh tab hung.
  - A closed page now leaves its feed at once instead of after some seconds.
  - Vite needs `ws: true` in its proxy setting.

### Changed

- **`Server` speaks HTTP/1.1 itself instead of using the JDK's server.** A request with an ambiguous length or a malformed header is a 400.
