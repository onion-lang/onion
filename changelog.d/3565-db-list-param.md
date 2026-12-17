### Fixed

- **`db.query("... IN (?)", [1, 2, 3])` fails with a message instead of returning no rows.**
  - Before: the list was bound as one value; `IN (?)` silently matched nothing.
  - Now: `IllegalArgumentException` says to pass separate arguments and write one `?` per element.
