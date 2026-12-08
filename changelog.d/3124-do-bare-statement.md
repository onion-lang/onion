### Fixed

- **A bare non-monad statement in a `do` block gets a do-block message.**
  - Before: `42` between two binds said `E0005 a method applicable for Int.bind() is not found`.
  - Now: "a do block statement must be `x <- expr` or a value of the monad, but this one is Int", with the `yield { ... }` hint.
