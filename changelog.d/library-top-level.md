### Breaking

- **A top-level `internal def` can be called in its module only.** Before, every module could call it. Remove `internal` if others may. See [the migration guide](docs/migration/pre-1.0.md).

### Added

- **`import { geo.* }` brings in the top-level functions and values of a compiled library.** Before, `area(3)` was E0005 and a value E0002, unless you imported `geo.geoMain::*`. See [the guide](docs/guide/variables-and-types.md#top-level-values-in-several-files).

### Fixed

- **A script with `internal val n: Int = 3` runs.** Before, the program stopped with `IncompatibleClassChangeError`.
