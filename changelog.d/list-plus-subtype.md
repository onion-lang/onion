### Added

- **`shapes + circles` compiles when `Circle` is a `Shape`.** A `List[Shape]` takes a list of a
  subtype with `+` and `+=`.
  - Before: E0001.
  - Now: the sum is a new `List[Shape]`; neither operand changes.
