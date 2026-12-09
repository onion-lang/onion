### Fixed

- **`new A((s) -> s + "!")` compiles when `A` has constructors over `Function1` and `java.util.function.Function`.**
  - Before: E0022, ambiguous; a method with the same overloads already picked `Function1`.
  - Now: the constructor takes `Function1` too.
