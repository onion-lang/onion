### Changed

- **Errors name the fix for what people bring from other languages.**
  - `P(1, 2)` for a class suggests `new P(...)`; `assert(...)` in a script suggests `Assert::isTrue`.
  - `if 3 in xs` suggests `xs.contains(x)` (before: advice about `for` loops); `a and b` suggests `&&`.
  - `n.toHexString()` suggests `toRadix(16)`.
