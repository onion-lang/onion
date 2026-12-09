### Fixed

- **`a?.append(b)` compiles for a `StringBuilder? a` and a `StringBuilder b`.**
  - Before: E0013, because the most specific `append` is not accessible.
  - Now: it takes the public overload, as `a.append(b)` does.
