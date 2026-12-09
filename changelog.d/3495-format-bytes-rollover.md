### Fixed

- **`Format::bytes(1048575)` prints `1.0 MB`, not `1024.0 KB`.**
  - A size just under a unit boundary now rolls into the next unit (likewise `1.0 GB`, `1.0 TB`).
