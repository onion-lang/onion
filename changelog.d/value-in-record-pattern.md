### Added

- **A record pattern can compare a component with a value: `case Bin("+", l, r) =>`.**
  - Before: a syntax error, so it took a guard: `case Bin(op, l, r) if op == "+" =>`.
  - Now: a literal, `null`, `Color::RED` or an expression, at any depth. Such a case does not cover the record for E0042.
