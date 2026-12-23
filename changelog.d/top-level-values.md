### Fixed

- **A function finds the top-level `val`s of its file set when another file calls it.**
  - Before: with `val names = load()` and `def size(): Int = names.size` in one file, calling `size()` from another file or a test read `null` or `0`.
  - Now: the values are set just before the first use. Warning W0032, which told of part of this, is no longer reported.

### Added

- **A top-level `val` or `var` is read by name from the other files of a project, and from its tests.** Before, only functions were; a value was E0002. See [the guide](docs/guide/variables-and-types.md#top-level-values-in-several-files).
