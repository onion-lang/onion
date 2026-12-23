### Added

- **`xs.maxBy` and `xs.minBy` take any ordered key.**
  - Before: only a number; `bills.maxBy { b -> b.due() }` with a date was E0005.
  - Now: dates, amounts and strings work, and large `Long`s are compared exactly.
- **`xs.sortedDescending()` and `xs.associateWith { x -> ... }`.** The second makes a `Map` from each element to a value.
