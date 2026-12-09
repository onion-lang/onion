### Breaking

- **Unary `-` and `+` on a `Byte`, `Short` or `Char` give an `Int`, as in Java.**
  - Before: `val n: Byte = -b` compiled and wrapped, and `-b` differed from `0 - b`.
  - Now: `-b` is an `Int`; write `(-b) as Byte`. `-128B` and `-32768S` literals keep their type. See `docs/migration/pre-1.0.md`.
