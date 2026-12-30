### Fixed

- **A comment before `select` in `in ( /* */ select ...)` no longer hides the subquery.**
  - Before: a List bound to a `?` inside it still expanded and returned wrong rows.
  - Now: the same error as `in (select ... = ?)`; `/* */` and `--` comments are skipped.
