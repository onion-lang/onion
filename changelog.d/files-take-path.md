### Added

- **`Files` takes a `java.nio.file.Path` wherever it takes a path as text.**
  - `Files::exists(dir.resolve("a.txt"))` was E0005 and needed `.toString()`.
  - Also `file(path)`, `Csv::withRows`, `Csv::withRecords`, `Http::download`, and `zipDir`, `unzip`, `tarDir`, `untar` of `Archive`.

### Fixed

- **A record with an unknown type in it is reported once.** Every `case P(a, b)` on it added an E0046, "has 0 fields".
