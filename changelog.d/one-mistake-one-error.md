### Fixed

- **One mistake in a declaration no longer gives an error for each use of the name.**
  - `q = [1]` without `var`, `val xs: List = []` without type arguments, and a top-level `var (a, b) = ...` whose value fails are each one error.
- **"did you mean" no longer offers `t` for `q`.** Two one-letter names have nothing in common.
