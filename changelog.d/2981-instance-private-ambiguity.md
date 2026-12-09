### Fixed

- **`p.f("a", "b")` picks the most specific accessible overload when a private one ties with a public one.**
  - Before: E0006, ambiguous with the private `f(String, Object)`.
  - Now: `f(Object, String)` is called, as in Java.
