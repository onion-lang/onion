### Added

- **`def main(name: String? = null, c: Char = 'x')` reads both from the command line.**
  - Before: E0094 for `String?` and `Char`.
  - Now: `--name bob --c z` binds them; an omitted `--name` is `null`. An enum parameter is still E0094.
