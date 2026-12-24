### Changed

- **`Server` answers 1.6 to 1.9 times as many short requests per second.**
  - With JDK 21, two processors and 64 connections, that is about 130,000 a second, as many as Go's `net/http`.
