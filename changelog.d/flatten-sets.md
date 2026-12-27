### Added

- **`flatten` works on a list of sets or of ranges:** `[1..3, 7..8].flatten()` is `[1, 2, 3, 7, 8]`. Before: E0005.

### Fixed

- **`n.toHexString` without parentheses points at `toRadix(16)`,** as `n.toHexString()` does.
- **`db.query(sql, [a, b])` says how to pass the values:** one by one after the SQL, or `values...` for a list.
