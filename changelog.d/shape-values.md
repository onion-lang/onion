### Added

- **A `json`, `yaml` or `toml` shape reads dates, money, enums and maps.**
  - `record Invoice(due: LocalDate, state: State, amounts: Map[String, BigDecimal]) { shape doc = json }`
    was E0061. It now reads and prints, and its JSON Schema has `format` and `enum`.
  - Also `java.time` values, `BigInteger`, `UUID`, `URI`, and lists of these. A `BigDecimal` keeps every digit.
