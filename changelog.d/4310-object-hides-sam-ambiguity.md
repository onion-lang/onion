### Fixed

- **A lambda that fits two interface overloads equally is E0006, even beside an `Object` overload.**
  - Before: `w(() -> "x")` with `w(Object)`, `w(Callable[String])` and `w(Supplier[String])` silently called `w(Object)`.
  - Now: E0006 names the two interface overloads, as Java does and as it already did without the `Object` one.
