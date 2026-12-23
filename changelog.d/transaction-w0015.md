### Fixed

- **`val n: Int = db.transaction { t -> t.update("...") }` no longer warns W0015.**
  - The same holds for `pool.withConnection { ... }`, and for a body that throws in one branch.
  - A body that returns a value from Java, such as `map.get(key)`, still warns.
