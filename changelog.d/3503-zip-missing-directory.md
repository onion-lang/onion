### Fixed

- **`Archive::zip`/`zipDir` into a missing directory names that directory.**
  - Before: `could not write nodir/out.zip (nodir/out.zip)`.
  - Now: `could not write nodir/out.zip (no such directory: /abs/nodir)`, as `gzipFile` already said.
