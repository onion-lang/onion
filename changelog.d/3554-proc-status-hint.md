### Fixed

- **`r.exitCode()` on a `Proc::capture` result now hints `did you mean: status`.**
  - Before: a bare E0005, also for `exitValue()`, `returncode()` and `exitStatus()`.
  - Now: each names `status()`, Onion's exit-code accessor.
