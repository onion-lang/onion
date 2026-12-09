### Fixed

- **`g(1)` compiles after `if g != null` when `g` is a nullable function value.**
  - Before: E0070, though `g.call(1)` in the same place compiled.
  - Now: the null check narrows `g` for a direct call too; an unchecked `g(1)` is still E0070.
