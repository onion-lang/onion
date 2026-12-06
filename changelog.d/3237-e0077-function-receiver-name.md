### Fixed

- **E0077 names an extension on `List[Int -> Int]` as written (#3237).**
  - Before: `calling List[(int) -> int].shout`.
  - Now: `calling List[Int -> Int].shout`.
