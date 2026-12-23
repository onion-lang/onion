### Added

- **A new database starts from `db/schema.on` and `db/seeds.on`, as with Rails' `schema.rb` and `seeds.rb`.**
  - `onion db:migrate` writes `db/schema.on` from the tables. `onion generate seeds` creates `db/seeds.on`.
  - `onion db:setup` makes the tables in an empty database and runs the seeds. A test calls `db.loadSchema()` and `db.seed()`.
