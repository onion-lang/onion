### Fixed

- **An inherited `n(x: Int?)` now implements an interface's `n(x: Int)`.**
  - Before: it compiled, then the call through the interface threw `AbstractMethodError`.
  - Now: the class gets a bridge, so `i.n(4)` runs the inherited method.
