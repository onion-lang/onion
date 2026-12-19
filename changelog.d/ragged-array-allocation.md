### Added

- **`new Int[n][]` allocates an array of rows without sizing the rows.**
  - Before: a syntax error; only `new Int[2][3]` worked.
  - Now: each row is `null` until assigned, so rows can differ in length (`rows[0] = new Int[5]`).
