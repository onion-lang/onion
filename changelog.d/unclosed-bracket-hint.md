### Changed

- **A syntax error says which bracket was not closed, by line and column.**
  - For a missing `}`, the indentation tells which block it belongs to.
  - A `)`, `]` or `}` left over from an earlier error is no longer reported as an error of its own.
- **`def f(x: Int, y)` and `def f(x: Int) Int` say what is missing:** the type of `y`, and the `:` before the return type.
