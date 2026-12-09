### Fixed

- **A default argument of a class read from `-classpath` or a jar can be omitted.**
  - Before: `p.f()` against a compiled `def f(n: Int = 5)` was E0005 (the hint named `f$default$1`).
  - Now: the call compiles and uses the default. Constructor defaults and named arguments of such a class still need the sources.
