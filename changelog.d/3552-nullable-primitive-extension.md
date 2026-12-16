### Fixed

- **`xs.filter { x -> x != null }` compiles when `xs` is a `List[Int?]` (#3552).**
  - Before: E0005 for every generic extension (`filter`, `map`, `count`, your own `extension[T] List[T]`) on a list of `Int?`, `Long?` or another nullable primitive.
  - Now: `T` is `Int?`, as it is `String?` for a `List[String?]`.
