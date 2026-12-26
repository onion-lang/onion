### Fixed

- **A generic function or class of your own no longer warns W0015 for nothing.** `val n: Int = locked { 1 }` with
  `def locked[T](body: () -> T): T`, or `new Box(3).value`, was said to be possibly null. A function that may return
  `null` still warns.

### Changed

- **A bare name that belongs to the class around a nested class gets a hint:** `did you mean: Outer::N`.
