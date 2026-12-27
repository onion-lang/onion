### Fixed

- **A `T?` in a generic interface can be implemented for a number.** `record User(id: Long?) conforms Entity[Long]`
  compiles when `Entity[I]` declares `def id(): I?`. So does a parameter, `def set(i: Long?)`.
  Before: E0000, "type Long? is expected, but type Long? is used", or E0037.
- **`val (sql, args) = query.build()` works at the top level of a script,** as `val args = ...` does. Before: E0007.
