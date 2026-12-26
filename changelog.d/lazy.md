### Added

- **`xs.lazy` works out one value at a time.** `ids.lazy.map { id -> fetch(id) }.find { u -> u.active() }` stops fetching at the first hit. Before, `map` fetched them all.
  - `Lazy::iterate(1) { n -> n * 2 }` and `Lazy::generate { nextPageOrNull() }` start from a function. Both end at the first `null`.

### Fixed

- **`find`, `contains` and `indexOfFirst` stop at the hit on every `Iterable`.** They read all of it first, so one without an end never answered.
