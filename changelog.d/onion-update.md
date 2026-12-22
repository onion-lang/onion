### Added

- **`onion outdated`, `onion update` and `onion remove` look after a project's dependencies.**
  - `onion update` takes versions that should be compatible. `--major` takes the newest.

### Fixed

- **`onion add` no longer takes a date for the newest version.**
  - Before: `onion add commons-io:commons-io` chose `20030203.000550`.
