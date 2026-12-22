### Changed

- **`foreach i in a..b` is as fast as the `for` loop that counts the same way.**
  - Before: each element was a boxed `Integer` from an iterator. A matrix product took 4 times as long as in Java.
  - Now: the loop counts in a local, and `i` is an `Int`. The values visited are the same.

### Fixed

- **A call to an undefined `compile("a", "b")` is E0005, not an `IllegalAccessError` when it runs.**
  - Before: a bare call could pick a private helper of a default static import, here `onion.Regex`.
  - Now: only members the caller may use are considered.
