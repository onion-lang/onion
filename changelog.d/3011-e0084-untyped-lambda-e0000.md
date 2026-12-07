### Fixed

- **A type mismatch inside an untyped trailing lambda passed to an E0084 extension name is reported.**
  - Before: only E0084 showed; the `E0000` inside `"a".p { x -> val s: String = 3; x }` appeared after fixing it.
  - Now: both are reported at once.
