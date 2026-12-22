### Added

- **Query parameters are read as a record: `api.get("/todos").query(Search::doc()).returns(...) { req, search -> ... }`.**
  - What does not fit is a 422 that names each parameter, and the TypeScript client checks them.
  - `req.params(Search::doc())` does the same in any route, and `api.events(path, shape, query)` for a feed.
