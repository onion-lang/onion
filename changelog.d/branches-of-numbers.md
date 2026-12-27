### Fixed

- **`if`, `match` and `try` give a `Double` when one is wanted, also with `xs.sum` in one branch and `3` in another.**
  - Before: E0000, `Double` expected but `Number` used.
- **`case re"..." =>` takes a `String?`.** A null matches no pattern. Before: E0000, also after `case null =>`.
- **A mistake inside `#{...}` no longer hides the errors after it, nor causes one of its own.**
  - Before: `"#{x:>5}"` in a `case` also reported the next `case` as a syntax error.

### Added

- **`case Cell.Blank =>`** names a case without fields in full, as `case Cell.Num(n) =>` does.
- `"ff".toIntOrNull(16)` reads a number in another base.
- Hints for `xs.toArray(new Byte[0])` (`toByteArray`), `x.roundToInt()` and `s.parseInt(16)`.
