### Fixed

- **A parameter with a default may stand before a `T...`: `def log(text: String, level: Int = 1, tags: String...)`.**
  - Before: `log("up")` was E0005. Now `level` is 1 and `tags` is empty.
  - It holds for functions, methods, constructors, extension methods and compiled libraries.
