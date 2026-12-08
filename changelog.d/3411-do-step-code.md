### Changed

- **A do-block step that is not a value of the monad is now always `E0118`.**
  - Before: `y <- f()` with a `void` `f` was E0040; `x <- 42` was E0005. Same message, two borrowed codes.
  - Now: both, and a bare non-monad statement, are E0118, documented in the error-code reference.
