### Added

- **`xs.mapNotNull { x -> f(x) }` maps a list and drops the nulls.** The result's elements are not nullable.
- **`+` and `-` work on sets, and `+` on maps.** `a + b` is `a.union(b)` or `a.merge(b)`, and `a - b` is
  `a.difference(b)`. Before, both were E0001.
