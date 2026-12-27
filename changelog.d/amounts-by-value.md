### Breaking

- **`==` compares two `BigDecimal` values by value: `1.0` equals `1.00`.**
  - Before: false, since the number of decimals was compared too. A balance of `0.00` was not `BigDecimal::ZERO`.
  - `a.equals(b)` still compares the decimals, as records and collections do.
