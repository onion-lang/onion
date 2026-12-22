### Fixed

- **`onion test` fails when a test calls `System::exit`.**
  - Before: the run stopped there with the test's own exit code. `System::exit(0)` passed for a green run, even after a failure.
  - Now: exit code 1, and the message names the file.
- **`onion --help` and `onionc --help` give the right default for `--contracts`:** `check`, not `off`.
