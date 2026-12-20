### Fixed

- **A null check narrows a `var` until the branch reassigns it.**
  - Before: `if s == null { s = x } else { if s.length() > 1 { s = x } }` was E0070, because the branch assigns `s` further down.
  - Now: `s` is non-null up to the reassignment.
- **A `while v != null` body no longer treats `v` as non-null after a nested reassignment.**
  - Before: `while p != null { if c { p = null }; p.length() }` compiled and threw a NullPointerException.
  - Now: E0070 at `p.length()`.
