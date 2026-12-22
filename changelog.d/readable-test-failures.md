### Changed

- **A failed comparison of several-line texts shows which lines differ.**
  - Before: both texts in full, one after the other.
- **A failed `FunSuite` test shows its message and your source line, not the JVM's frames.**
  - `onion --stacktrace test.on` still prints the full trace.
