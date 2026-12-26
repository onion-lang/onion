### Changed

- **`xs.sort()` and `s.trim()` as statements warn (W0019).** They return a changed copy and leave `xs` and `s` alone; before, nothing said so. The same for `java.time` values, `BigDecimal` and `xs + [1]`.
