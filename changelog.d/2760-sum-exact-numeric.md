### Breaking

- **`xs.sum()` returns the list's own element type; `sumInt` and `sumLong` are removed.**
  - Before: `[1, 2, 4].sum()` was `7.0`; `Stats::sumInt(xs)` gave `7`.
  - Now: `xs.sum()` is `7`, an `Int`. `Int` and `Long` throw `ArithmeticException` on overflow. `BigDecimal` is exact. `null` elements are skipped.
  - A `Double` total of an `Int` list: `(xs.sum() as Double)`.
  - `Short`, `Byte` and `Number` lists are the new **E0119**; write `xs.sumBy { x -> x.doubleValue() }`.
  - `sum` is `Stats.sum(List, Numeric)` for a Java caller; pass `Numeric.forInt()` and so on.

### Added

- **A Java parameter marked `@onion.internal.Dictionary` is filled by the compiler** like the hidden parameter of a `[T: C]` method, and error candidates list `sum(List[T])` without it.
