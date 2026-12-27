### Added

- **A method that overrides or implements another may leave out its return type.**
  - `class Rect(..) extends Shape { public: def area() = w * h }` takes `Double` from `Shape`.
  - Before: E0051, a return type is required. A method that overrides nothing still gets it.
