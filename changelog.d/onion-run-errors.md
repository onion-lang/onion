### Fixed

- **`onion run` says where a program failed.**
  - Before: `error: IllegalArgumentException: negative count`, with no file or line.
  - Now: the file, the line and the calls that led there, as `onion script.on` does.
