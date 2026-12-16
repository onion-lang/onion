### Fixed

- **`val n: Int = lock.withLock { 42 }` no longer warns W0015 (#3512).**
  - Before: a false "possible NullPointerException" warning, though the lambda returns an `Int`.
  - Now: no warning when the lambda only returns primitives. A lambda returning a Java value (`m.get(k)`) still warns.
