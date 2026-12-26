### Added

- **`foreach job in channel { ... }` receives until the channel is closed and empty.** A worker is one loop,
  and several loops share the items. Before: a `while true` loop with `receive()` and a null check.
- **The error for `foreach i in 5` shows a range,** and the one for a class says how to make it iterable.
