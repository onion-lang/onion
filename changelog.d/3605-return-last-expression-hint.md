### Changed

- **E0067 points at a method's last line when that line is the value to return.**
  - Before: `def f(): Int { val r = 3; r }` got E0067 with no pointer to `r`.
  - Now: a hint says a method block does not return its last expression, names its line, and suggests writing `return` before it (#3605).
