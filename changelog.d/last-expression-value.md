### Added

- **A method returns its last expression, as a lambda does.**
  - `def size(n: Int): String { if n > 9 { "large" } else { "small" } }` compiles. Before: E0067, with advice to write `return`.
  - `return` still gives a value earlier. A path that ends without a value stays E0067.
