### Fixed

- **`y <- 42` in a `do` block names the do block, not a `bind` call.**
  - Before: `[E0005]` on `Int.bind()` (or `map`), names the user never wrote.
  - Now: "the right side of `<-` in a do block must be a value of the monad, but this one is Int."
