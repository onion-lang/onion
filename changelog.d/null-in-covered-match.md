### Breaking

- **A `match` whose cases cover the type throws a `NullPointerException` when the value is null after all.**
  - Before: `shapes["missing"] match { case Circle(r) => r; case Square(s) => s }` gave 0, or `null`.
  - Add `case null =>` for a value that may be missing. A `match` used as a statement still goes on.
