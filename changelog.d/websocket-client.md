### Added

- **`Http::webSocket(url)` opens a WebSocket as a client.** `socket.send(text)`, `socket.receive()` and
  `socket.eachText { text -> ... }` cover a feed or a chat, and `try (val socket = ...)` closes it.
