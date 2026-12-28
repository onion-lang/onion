### Fixed

- **`fst!(null, 3)` warns W0012 when another argument makes the syntax's `T` an `Int` (#4265).**
  - Before: it compiled silently, then threw `NullPointerException` when the template returned the `null`.
  - Now: W0012 points at the `null`; `two!(null, 3)`, which returns the `3`, still compiles.
