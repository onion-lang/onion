### Added

- **`Files::lastModified(path)` tells when a file was last changed.** It is in epoch milliseconds,
  as `DateTime::format` takes, and 0 when the file does not exist.
  - In a `tool` it needs only `read`. `java.io.File`'s own method needs `unknown`.
