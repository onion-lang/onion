### Added

- **A trailing lambda takes a pair, a record or a list apart: `pairs.map { (a, b) -> a + b }`.**
  - It mixes with other parameters: `xs.fold(0) { acc, (a, b) -> acc + a * b }`.
  - Before: a syntax error, or `p -> p.first() + p.second()`.
- **`_` may ignore several values: `val (_, _, c) = t`.** Before: E0007, `_` defined twice.
