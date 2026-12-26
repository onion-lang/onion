### Fixed

- **`count == 1` is true when `count` is a `Long?` that holds 1.** Before, a nullable number never equalled a number of another type. The same for `Double?`, `JLong` beside `JInteger`, and `!=`.
- **`case 1 =>` works on a `Long?` or a `Double?`.** Before, the program compiled and then failed with an invalid type cast. It also works on an `Object?`; before, that was E0000.

### Added

- **`sb << "text"` appends to a `StringBuilder`.**
