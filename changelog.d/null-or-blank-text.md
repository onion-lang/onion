### Added

- **`name.isNullOrBlank()` and `name.isNullOrEmpty()` work on a `String?`.**
  Past the check, `name` is a `String`: `if name.isNullOrBlank() { return }; name.trim()`.
