### Added

- **A date, an enum or a `BigDecimal` works in `from re"..."`, `derive!` and `config` records.**
  - Before: `record Line(at: Instant, level: Level) from re"(\S+) (\w+)"` was E0061, and `derive!(Json)` was E0062.
  - Now they read an enum, `java.time` values, `BigDecimal`, `BigInteger`, `UUID`, `URI`, and `T?` of these.
