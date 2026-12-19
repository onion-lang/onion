### Fixed

- **`new AssertionError("message")` compiles.**
  - Before: E0013, because the private `AssertionError(String)` was chosen.
  - Now: `new` picks among the accessible constructors, as Java does, so `AssertionError(Object)` is used.
- **A method with a default argument or a `[T: Trait]` bound no longer shows a `name$default$N` helper to Java.**
  - Before: the helper was an ordinary public method in reflection and to Java callers.
  - Now: it is marked synthetic.
