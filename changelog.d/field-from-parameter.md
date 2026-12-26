### Added

- **A field that keeps a constructor parameter needs no type:** `class Lru(limit: Int) { val max = limit }`. Before: a syntax error that asked for `val max: Int`.
