### Breaking

- **A number equals an `Object` that holds the same number, whatever its class.** `m["count"] == 3` is true for a 3 read from JSON, which is a `Long`; before, it was false. `case 3 =>` compares the same way. Migration: write `Objects::equals(x, 3)` where the class must match too.

### Added

- **`==` compiles between an `Object`, a `Number` or a `T` and a number, a `Boolean` or a `Char`.** Before, E0001. `amount == 0` works on a `BigDecimal` too.
