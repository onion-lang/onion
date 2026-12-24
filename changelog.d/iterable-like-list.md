### Added

- **A range, a `Set`, a `Deque` and your own `Iterable` have what a `List` has.**
  - Before: `(1..5).reduce { a, b -> a * b }` and `tags.sorted()` were E0005, so a call needed `.toList()` first.
  - Now also: `fold`, `first`, `last`, `take`, `drop`, `takeWhile`, `dropWhile`, `chunked`, `windowed`, `zip`, `withIndex`, `mapIndexed`, `distinct`, `reverse`, `toSet`, `sorted`, `min`, `max`, `average` and more.
  - `first`, `last` and `reduce` return `T?` there. `take` and `takeWhile` stop early, so an endless `Iterable` works.
