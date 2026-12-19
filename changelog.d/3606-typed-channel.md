### Added

- **A `Concurrent` channel carries one element type.**
  - Before: `receive()` returned `Object`, so every value needed `as String`, and `ch.send(42)` on a string channel failed later, on the consumer's thread.
  - Now: `val ch: Concurrent.Channel[String] = Concurrent::channel(4)` (or `Concurrent::channel[String](4)`) gives a `String?` from `receive()` and rejects `ch.send(42)` at compile time. An unannotated `channel(n)` still takes any value.
