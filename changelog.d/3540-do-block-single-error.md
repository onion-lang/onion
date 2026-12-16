### Fixed

- **A `val` inside a `do[M] { ... }` block is reported once.**
  - Before: a second error at the block's `yield` said `yield` works only inside a do block.
  - Now: only the first error, which shows how to bind the value with `<-`.
