### Added

- **`"a1b22".replace(re"\d+", "#")` replaces the matches of a pattern.** Before: E0005, only `replaceAll` took one. A lambda works too: `.replace(re"\d+") { m -> "<" + m[0] + ">" }`.
- **`"19.99".toBigDecimal()` and `toBigDecimalOrNull()` read an exact decimal,** for money.
