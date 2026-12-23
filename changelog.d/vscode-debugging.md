### Added

- **The VS Code extension debugs Onion files: set a breakpoint and press F5.**
  - No `launch.json` is needed. A project's `src/` runs as `onion run`, its `tests/` as `onion test`, and any other file as a script.

### Fixed

- **The VS Code extension finds Onion on the `PATH`, and on Windows.** Before, it looked only in `ONION_HOME` and three Unix directories.
