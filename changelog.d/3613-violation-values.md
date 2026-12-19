### Changed

- **A `requires` violation under `--contracts runtime` shows the parameter values it read.**
  - Before: `half() precondition failed: requires (x % 2) == 0`
  - Now: `half() precondition failed: requires (x % 2) == 0    x = 5`
