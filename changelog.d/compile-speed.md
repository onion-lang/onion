### Changed

- **`onionc` compiles a large program in about half the time.**
  - 44,000 lines: 5.5s before, 2.8s now (JDK 21, 4 cores). 2,000 lines: 0.40s before, 0.33s now.
  - The check of overriding methods searched the whole program for each one.
