### Fixed

- **`G::f[Cat](new Cat())` is rejected when `f[C extends Animal[C]]` and `Cat` is an `Animal[Dog]`.**
  - Before: it compiled, then threw `ClassCastException` at a line with no cast.
  - Now: E0000 at the call, as javac reports it.
