### Added

- **`server.onStop { db.close() }` runs after the last request is answered.**
  - It also runs after SIGTERM and Ctrl-C while the program is in `server.await()`.
  - Before, a shutdown hook of one's own ran at the same time as the last requests, and could close the database under them.
