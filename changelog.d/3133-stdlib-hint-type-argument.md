### Fixed

- **`sum(xs)` with `xs: List[String]` no longer hints `Stats::sum`.**
  - Before: the hint, but `Stats::sum(xs)` then fails (E0005), since `sum` needs numbers.
  - Now: no hint when the list's element type breaks the parameter's bound.
