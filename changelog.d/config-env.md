### Added

- **`Config::env(Settings::doc())` reads the environment into a record.**
  - The component `databaseUrl: String` reads `DATABASE_URL`. A `T?` may be left out.
  - The program stops at the start with every missing or wrong variable named, not only the first.
