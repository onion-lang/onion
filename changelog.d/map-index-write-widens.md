### Fixed

- **`m[1] = v` works on a `Map[Long, V]`.** So does `m[1] += 2`.
  - Before: E0005, although reading `m[1]` widened the key.
