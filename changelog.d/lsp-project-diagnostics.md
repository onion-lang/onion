### Added

- **The editor checks the whole project, unsaved changes included.**
  - Before: each file was checked alone against the last build, so a change in another file showed up only after `onion build`.
  - Now: every file under `src/` is checked together, and errors appear in the files that use what you changed, open or not.
