### Fixed

- **A default method inherited from another interface implements a generic slot, even beside an own boxing overload.**
  - Before: `G[JInteger].n` ran the own `n(x: Int)`.
  - Now: `H`'s default `n(x: JInteger)` runs, as in Java.
