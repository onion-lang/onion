### Fixed

- **A `<-` step of another monad in a `do` block is now E0118.**
  - Before: `do[Option] { x <- [1, 2]; yield x }` compiled and yielded the List `[1, 2]`.
  - Now: E0118 at the step; each `do` block works in one monad.
