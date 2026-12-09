### Fixed

- **An inherited generic `n(x: T)` from `B[JInteger]` implements an interface's `n(x: JInteger)`.**
  - Before: it compiled, then `i.n(4)` threw `AbstractMethodError`.
  - Now: the class gets a bridge to the inherited method.
