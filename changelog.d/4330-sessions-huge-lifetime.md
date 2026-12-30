### Fixed

- **`new Sessions[T]().lifetimeSeconds(Long::MAX_VALUE)` keeps people signed in.**
  - Before: a lifetime above about 9.2e15 seconds overflowed, and `find` returned null right after `start`.
  - Now: such a lifetime lasts as long as the clock can count.
