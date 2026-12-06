### Fixed

- **A closure in a default-argument block shares a `var` that shadows an earlier parameter.**
  - Before: `s(x: Int, n: Int = { var x = 1; f = () -> { x = x + 10; x }; f(); x })` returned `1`.
  - Now: it returns `11`, as the same block does in a method body.
