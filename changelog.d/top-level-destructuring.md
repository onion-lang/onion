### Fixed

- **Functions see the names of a top-level `val (a, b) = ...`.**
  - Before: `def f(): Int = a.size` was E0002, though it worked for `val a = ...`.
  - Now: each name is a value of the script, for `var (a, b)` too.
- **A script with a function no longer fails with `VerifyError` when a later top-level value reads such a name.**
