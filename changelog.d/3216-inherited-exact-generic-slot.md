### Fixed

- **An inherited `n(x: JInteger)` implements `G[JInteger]`'s `n(x: T)` when the class has no `n` of its own.**
  - Before: it compiled, then `g.n(4)` threw `AbstractMethodError`.
  - Now: the class bridges to the inherited method. The other two shapes in #3216 are not covered.
