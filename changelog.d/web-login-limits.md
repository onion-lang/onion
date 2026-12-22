### Added

- **`new RateLimit(10, 900L)` limits how often something may be tried, such as signing in.** `take(key)` answers 429 with `Retry-After` past the limit.
- **`Sessions::database(db)` keeps sessions in a database, so a restart signs nobody out.**
- **`req.clientAddress()` is the client's address**, also behind a proxy after `server.behindProxy(true)`.
- **`Server::failure(...).withHeader(name, value)` adds a header to an error's answer.**
