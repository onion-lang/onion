### Fixed

- **A `void` value on the right of `<-` in a `do` block names the do block (#3124).**
  - Before: `[E0040] cannot call method bind on primitive type void.`
  - Now: `the right side of `<-` in a do block must be a value of the monad, but this one is void.`
