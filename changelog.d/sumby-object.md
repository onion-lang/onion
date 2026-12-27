### Fixed

- **`val o: Object = xs.sumBy { x -> x.price }` compiles, also inside a mixed list.**
  - Before: E0119, as if the sum were an `Object`.

### Added

- **A lambda parameter named by a reserved word gets a hint.**
  - `m.map { k, is -> ... }` now says that `is` is reserved.
