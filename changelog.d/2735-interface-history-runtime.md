### Fixed

- **An interface's `history` is enforced on its implementations under `--contracts runtime`.**
  - Before: `setX(2)` after `setX(7)` broke `x() >= old(x())` with no error.
  - Now: it throws `onion.ContractViolation`, as a class's own `history` does.
