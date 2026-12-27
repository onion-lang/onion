### Fixed

- **A script with `tool`s and a plain `val path = "tasks.json"` is a command-line program.**
  - Before: it ran the `val`, ignored its arguments and ended without a word.

### Added

- **W0045 warns when a statement keeps the command line from reaching a `tool`.** A `val` worked out by a call is one, unless the script calls the tool itself.
