### Fixed

- **`Args::parse` keeps a bare negative number as a positional.**
  - Before: `onion calc.on -3 5` gave `positional()` = `[5]`; `-3` became the short flag `3`.
  - Now: `positional()` = `[-3, 5]`. Short flags like `-v` are unchanged.
