### Added

- **A trait body may declare types, as an interface body does.**
  - `trait Shape { record Circle(r: Int) conforms Shape }` declares `Shape.Circle`.
  - Before: a syntax error.
