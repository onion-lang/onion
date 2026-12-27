### Added

- **`case Add(l, r) | Sub(l, r) => [l, r]` compiles.** Alternatives of a `case` may bind names, as long as each binds the same ones; it was E0100.
  - A name has the type its values share, so `case x: Circle | x: Square` gives a `Shape`.

### Fixed

- **`new Monoid[Int] { def plus(a: Int, b: Int) = a + b }` finds its return type.** It was E0051 for a method that takes a `T` read as a number.
