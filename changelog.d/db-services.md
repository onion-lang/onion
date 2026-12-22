### Added

- **`db.queryAs(User::class, "SELECT ...")` reads rows as records.**
  - `createdAt` reads the column `created_at`. `queryOneAs` returns one record or null.
  - A missing column, an unexpected NULL or a value that does not fit is an error naming the component.
- **`db.insert(sql, ...)` returns the generated key.**
- **`Db::pool(url, user, password, size)` shares connections between threads.**
  - A `Conn` and a `Pool` both conform to `Db.Session`.
- **A `;` after a block is accepted: `if c { ... }; println(1)`.**
  - Before: a syntax error with a hint to drop the `;`.

### Fixed

- **`row["id"]` works when the database reports the column as `ID`, as H2 and Oracle do.**
  - Before: `null`.
- **`Db::connect` finds a dependency's driver on any thread.**
  - Before: `No suitable driver` inside a `Future` or a server handler.
- **A refused connection gives the database's reason, such as a wrong password.**
  - Before: `No suitable driver`, for a driver that came from `[dependencies]`.
