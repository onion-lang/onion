### Added

- **`case null =>` makes a `match` on a `T?` complete.** `p match { case null => ..; case Pair(a, b) => .. }` compiles when the
  other cases cover the rest, and an enum's constants need no qualifier there. Before: E0070.

### Fixed

- **`case Pair(id, name)` on a `Pair[Int, String]?` gives `id` and `name` their types.** Before: both were untyped, and
  `name.trim()` was E0005.
