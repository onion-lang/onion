### Fixed

- **A `--contracts runtime` violation shows a clause with a method call, a static call or `null` as written.**
  - Before: `requires ... > 0`, `requires (s != ...) && !...`
  - Now: `requires xs.size() > 0`, `requires (s != null) && !s.isEmpty()`, `requires Math::abs(x) < 10`
