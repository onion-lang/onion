### Added

- **`Files::watch("src") { changes -> ... }` runs when files change.** `Files::watch(path)` gives a
  `FileWatcher` instead, whose `next()` waits for the changed files.
