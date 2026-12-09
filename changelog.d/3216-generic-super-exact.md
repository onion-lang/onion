### Fixed

- **An inherited `Base[JInteger].n(x: U)` implements `G[JInteger].n(x: T)` even when the class has its own `n(x: Int)`.**
  - Before: the call through `G` ran the own `n(Int)`.
  - Now: the inherited method runs, as in Java.
