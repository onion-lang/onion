### Fixed

- **A List bound to a `?` inside `in (select ...)` is refused.**
  - Before: `where id in (select id from t where id = ?)` with `[1, 2]` became `id = ?, ?` and returned wrong rows.
  - Now: the same error as for `id = ?` with a List; a List goes only directly inside `in (...)`.
