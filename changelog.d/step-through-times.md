### Added

- **`(open..<close).step(duration"30m")` gives the times at one distance.**
  - It works for `LocalTime`, `LocalDateTime`, `Instant` and other times, and `LocalDate` ranges take `Period::ofMonths(1)`.
  - `(0.0..1.0).step(0.1)` does the same for `Double`s.

### Fixed

- **`(0L..<n).step(k)` takes as long as the list it gives, not as long as the range.**
- **A text where a `List[String]` is wanted, as in `path + name`, gets a hint: write `path + [name]`.**
