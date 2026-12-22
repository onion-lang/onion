### Added

- **`+ - * / %` and unary `-` work on `BigDecimal` and `BigInteger`.**
  - `total += price * 3`; the right side may also be an `Int` or a `Long`.
  - `/` on a `BigDecimal` keeps 34 significant digits instead of throwing on `10 / 3`.
- **Unary `-a` calls `a.negate()` on any object that has it.**
