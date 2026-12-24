### Changed

- **On Java 24 or later, `Server` answers about 1.7 times as many short requests per second.** Short handlers run on the connection's virtual thread.
  - With JDK 25, two processors and 1000 connections: 45,000 a second before, 68,000 now.

### Fixed

- **On Java 24 or later, long calculations in `Future::async` no longer stop the server from answering.**
  - Before: with one for each processor, every request waited until they were done.
  - Now: the server adds threads within about half a second.
