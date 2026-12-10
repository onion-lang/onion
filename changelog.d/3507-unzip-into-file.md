### Fixed

- **`Archive::unzip` into an existing file says it is not a directory.**
  - Before: `could not extract ok.zip (/work/a.txt)`.
  - Now: `could not extract ok.zip (not a directory: /work/a.txt)`.
