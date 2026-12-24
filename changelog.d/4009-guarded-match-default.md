### Fixed

- **A guarded last case no longer counts as a `match` default.**
  - Before: `n match { case 1 => "one"; case k if k > 1 => "big" }` compiled and returned `null` for `0`.
  - Now: E0129, as for any value `match` with no `case _`.
