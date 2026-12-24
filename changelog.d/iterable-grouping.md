### Added

- **A range, a `Set`, `m.values()` and your own `Iterable` have `groupBy`, `sortedBy`, `maxBy` and the like.**
  - Before: E0005; only a `List` had them, so a call needed `.toList()` first.
  - Now also: `sortedByDescending`, `minBy`, `sumBy`, `countBy`, `count`, `find`, `partition`, `flatMap`, `mapNotNull`, `associateBy`, `associateWith` and `join`. There, `maxBy` and `minBy` return `T?`.
- **`xs.sortedWith { a, b -> b - a }` sorts a copy with a comparator**, on a `List` or any other `Iterable`.
