### Added

- **An `if` can be an operand:** `total + if paid { 0 } else { fee }`, `name ?: if known { a } else { b }`. In a condition it
  still needs parentheses.
- **`xs << 1 << 2` adds both values.** It works on a `List`, a `Set` and a `Queue`; it was E0001.
- **A default stands beside a width or a format:** `"#{n ?: "-",6}"` and `"#{price ?: "n/a":.2f}"`.
