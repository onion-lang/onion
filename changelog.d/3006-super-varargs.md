### Fixed

- **`class P(s: String) extends V[String](s, s)` compiles when `V` has a `def this(xs: T...)` constructor.**
  - Before: E0021, though `new V[String](s, s)` compiled.
  - Now: the trailing arguments are spread into the array, as `new` does.
