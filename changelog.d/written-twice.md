### Added

- **Something written twice is a warning, `W0037`.** It covers a map key (`["a": 1, "a": 2]`), a `case`, an `else if` condition and a parameter name, where only one of the two counts.
- **A statement that does nothing is a warning, `W0038`.**
  - `x == 5` where `x = 5` was meant.
  - A line that starts with `-` or `+`: it does not go on with the line above, which used to lose the number silently.
