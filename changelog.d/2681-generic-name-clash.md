### Fixed

- **`n(x: Object)` beside `n(x: String)` in a class that conforms to `G[String]` is rejected.**
  - Before: it compiled, and `g.n("a")` ran the wrong method.
  - Now: E0035 (erased signature collision), as javac's name clash.
