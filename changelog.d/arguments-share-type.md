### Fixed

- **`pick(new Circle(1), new Square(2))` compiles when both are a `Shape`.**
  - Before: E0000. The first argument fixed `T`, and the second had to be the same type.
  - Now: `T` is the type they share, or the wider number: `pick(1, 2.5)` is a `Double`. A literal beside a typed argument follows it, so `[1L] + [2]` is a `List[Long]`.
