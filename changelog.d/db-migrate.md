### Added

- **`db.migrate("migrations")` brings a database's schema up to date.**
  - It runs the numbered SQL files the database has not had, once each, and records them.
  - A file that was changed after it ran is an error. Several servers may start at once.
