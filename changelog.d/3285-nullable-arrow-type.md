### Added
- **`(Int -> Int)?` is a nullable function type.**
  - Before: a syntax error; the hint said to write `Function1[Int, Int]?`.
  - Now: it parses, as does `(Int -> Int)[]`. `(String)?` is still an error; write `String?`.
