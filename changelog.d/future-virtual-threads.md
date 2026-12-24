### Changed

- **On Java 21 or later, any number of `Future::async` tasks may wait at the same time.** Each has a virtual thread.
  - Before: tasks shared one thread per core. 100,000 tasks that each slept 0.1s would take about an hour; they now take about a second.
  - `Future::delay` no longer holds a thread while it waits, on any version.

### Fixed

- **A `Future::async` task that awaits tasks it started no longer hangs the program** (Java 21 or later).
- **Closing a channel wakes a `send` that waits for room.** It throws `IllegalStateException`; before, it waited forever. A waiting `receive()` now returns at once, not up to 25ms later.
