### Fixed

- **A lambda takes its parameter types from the other arguments of a generic call, lambdas included.**
  - Before: in `chain(3, (x) -> x + 1) { y -> y > 3 }`, `y` had no type (E0001), and `check((n) -> n > 2) { 3 }` was E0005.
  - Now: both compile. Arguments still run in the order they are written.
