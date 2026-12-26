### Added

- **`a..b` takes more than `Int`.** Before: E0021, no constructor for `Range(Long, Long, Boolean)`.
  - `foreach day in from..to`, `foreach id in 1L..n` and `foreach c in 'a'..'z'` count through dates, `Long`s and characters. `step(7)` takes every seventh.
  - `price in 0.0..<10.0` and `now in opens..<closes` test a `Double` or any other `Comparable`.
