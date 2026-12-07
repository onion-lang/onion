### Fixed

- **`s?.f(y = 2, x = 1)` calls an extension method with named arguments.**
  - Before: E0005, although `"q".f(y = 2, x = 1)` compiled.
  - Now: it binds by name, as the plain call does; a null `s` gives `null` and runs no argument.
