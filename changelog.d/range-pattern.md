### Added

- **A range is a pattern: `case 90..100 =>` and `case 80..<90 =>`.**
  - Before: E0000 on a number, so every value had to be listed: `case 90 | 91 | 92 | ...`.
  - It works on numbers, `Char`, and anything `<=` compares, such as a `String` or a `LocalDate`, also inside a record pattern: `case Point(0..9, y)`.
