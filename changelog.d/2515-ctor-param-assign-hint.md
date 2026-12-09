### Fixed

- **Assigning a plain constructor parameter in a method now says to declare it `var`.**
  - Before: E0002 `local variable x is not found` with no hint (only a read had one).
  - Now: the same hint as for a read.
