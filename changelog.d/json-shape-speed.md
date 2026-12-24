### Fixed

- **Reading a long list through a `shape doc = json` takes time in proportion to its length.**
  - Before: a list of 20,000 records took 39 seconds, and twice the length took about four times as long.
  - Now: 0.1 seconds.

### Changed

- **JSON is read and written about 20% faster**, both as plain values and as records.
