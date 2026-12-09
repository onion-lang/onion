### Added

- **`def main(mode: Mode = Mode::FAST)` reads an enum declared in the same file from the command line.**
  - Before: E0094.
  - Now: `--mode slow` binds `Mode::SLOW` (case-insensitive); a bad value lists the choices. Enums from other files and `case`-enums are still E0094.
