### Added

- **A project can change its database's schema with migrations, as in Rails.**
  - `onion generate migration CreateUsers name:string` writes a class with `createTable("users") { t -> ... }` into `db/migrate`.
  - `onion db:migrate` runs what the database has not had, and `onion db:rollback` takes it back. `db.migrate()` does the first from the program.
- **`Db::connect` takes the address a hosting service gives**, such as `postgres://user:password@host/app`.
