### Fixed

- **A nested type that uses its host's type parameter gets a hint instead of "did you mean: Int".**
  - Before: `class Box[T] { record Holder(x: T) }` gave `E0003 type T is not found` and `did you mean: Int`.
  - Now: E0003 says `T` belongs to `Box`, that nested types are static, and to declare `Holder[T]`.
