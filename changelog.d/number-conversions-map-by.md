### Added

- **`2.9.toInt()`, `n.toLong()` and `n.toDouble()` convert a number.** They throw `ArithmeticException`
  when the value does not fit, where `as` gives another number.
- **`maxBy`, `minBy`, `sumBy` and `sortedBy` work on a map.** `m.maxBy { k, v -> v }?.key` is the key of the
  greatest value.
