### Added

- **`db.transaction { ... }` returns what its body returns.**
  - Before: E0020, so a result had to go through a `var` outside the body.
  - Now: `val id = db.transaction { t -> t.insert("...") }`, on a `Db.Conn`, a `Db.Pool` and a `Db.Session`.
