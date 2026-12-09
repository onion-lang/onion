### Fixed

- **`val x: List[String] = Collections::unmodifiableList(Collections::emptyList())` compiles.**
  - Before: E0005, or the `Object` overload when passed to `f(List[String])` / `f(Object)`.
  - Now: the inner factory takes its type argument from the slot, as in Java.
