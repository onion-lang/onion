### Fixed

- **`m[1]` finds the entry when `m` is a `Map[Long, V]`.**
  - Before: it compiled, then returned `null`, because the `Int` index never equals a `Long` key.
  - Now: the index is widened to the key type, as `val k: Long = 1` does.
