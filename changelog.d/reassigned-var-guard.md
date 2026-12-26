### Fixed

- **`if n == null { return }` settles a `var` that was assigned more than once.** It holds until the next assignment, as inside `if n != null { ... }`.
  - Before: `n.length` after the check was E0070.
