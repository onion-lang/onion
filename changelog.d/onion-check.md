### Added

- **`onion check` finds the errors of a project, tests included, without running anything.**
  - It also takes scripts and directories: `onion check scripts/`.
  - `--format github` marks the lines of a pull request, `--format json` is for programs, and `--deny-warnings` fails on a warning.
- **`onion explain E0066` says what an error or warning code means.** It needs no network.
