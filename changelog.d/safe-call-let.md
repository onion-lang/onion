### Added

- **`port?.let { p -> open(p) }` calls a function only when there is a value**, and is null when there is none.
  - `port?.let(open)` works too, and `port?.let(open) ?: standard` gives a default.
  - Before: E0005 with a hint to write `f(x)`, which does not take a `T?`.
- `xs.getOrElse(i, 0)` hints at `xs.getOrNull(i) ?: 0`.
- E0052 says how to write a lambda parameter's type, and to check that the call takes a function there.
- `val [a, rest...] = xs` hints at `val (a, rest...) = xs`.
