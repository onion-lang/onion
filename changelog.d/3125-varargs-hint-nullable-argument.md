### Fixed

- **The List-to-varargs hint also names a nullable fixed argument (#3125).**
  - Before: `new K().f(n, xs)` with `n: Int?` and `xs: List[String]?`: following the hint left a second E0005 with no hint.
  - Now: the first error also says argument 1 is `Int?` and how to fix it.
