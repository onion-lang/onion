### Fixed

- **`g(1)` compiles after `if g != null` when `g` is a nullable function value.**
  - Before: E0070, though `g.call(1)` in the same place compiled.
  - Now: the null check narrows `g` for a direct call too; an unchecked `g(1)` is still E0070.
- **A null check no longer narrows a `var` that a lambda assigns.**
  - Before: `if g != null { clear(); g.call(1) }` compiled, then threw a null error when the lambda `clear` set `g = null`.
  - Now: E0070, for `g(1)` and `g.call(1)` alike. A `var` a lambda only reads still narrows.
