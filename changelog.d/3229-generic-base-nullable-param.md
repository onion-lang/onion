### Fixed

- **`override def f(k: Int, ...)` over a generic base's `f(k: Int?, ...)` is E0068, as for a non-generic base.**
  - Before: it compiled, then a `null` through the base threw in the bridge.
  - Now: E0068; without `override` it is a separate overload and `null` reaches the base method.
