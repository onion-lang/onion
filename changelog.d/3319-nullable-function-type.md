### Added

- **`(Int -> Int)?` is a nullable function type, and errors print function types as arrows.**
  - Before: `(Int -> Int)?` was a syntax error that sent you to `Function1[Int, Int]?`, and a mismatch said `type Function1[Int, Int] is expected`.
  - Now: it parses, and the message says `type Int -> Int is expected` (`(Int, String) -> Int`, `(Int -> Int)?`).
