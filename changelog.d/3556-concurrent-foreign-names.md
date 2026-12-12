### Fixed

- **Java names on a `Concurrent` channel or pool now hint Onion's method.**
  - Before: `ch.take()` gave E0005 with `did you mean: size`; `pool.shutdown()` gave no hint.
  - Now: `take`/`put`/`offer`/`poll` name `receive`/`send`/`trySend`/`receiveTimeout`; `shutdown`/`shutdownNow` name `close`.
