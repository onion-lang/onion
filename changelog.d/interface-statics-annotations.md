### Added

- **An interface or trait can have `static def` methods.**
  - `interface Shape { static def unit(): Shape = new Square(1) }`, called as `Shape::unit()`.
- **`annotation` declares an annotation type for Java and reflection.**
  - `annotation Route(path: String, method: String = "GET") on METHOD, TYPE retention RUNTIME`
  - A component or default the class file cannot hold is E0120.

### Changed

- **A compiled `sealed` type lists its subtypes in the class file, as Java's does.**
  - A `select` in another module is now checked for missing cases (E0042).
  - A class in another module, or a lambda, that implements a sealed interface is now E0018.

### Fixed

- **A class can implement a generic method that returns its own interface.**
  - Before: `def map[U](f: T -> U): Box[U]` implementing the same signature was E0000.
