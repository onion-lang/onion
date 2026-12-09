### Fixed

- **`foo(1, 1)` calls the public `foo(Object, Int)` when the superclass also has a private `foo(Int, Object)`.**
  - Before: E0006, ambiguous.
  - Now: the accessible overload is chosen.
