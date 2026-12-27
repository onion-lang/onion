### Fixed

- **A class calls the file's own `parse`, not the one of `Csv`.**
  - Before: a method calling a top-level `def parse(..)` of its file silently got `Csv::parse`, which every file imports. Likewise `max`, `split` and other default names.
  - Now: the file's functions come first, as they already did at the top level.
