### Added

- **`server.api("/api")` is a typed JSON API for a single-page app.**
  - `api.post("/todos").takes(Draft::doc()).returns(Todo::doc()) { req, draft -> ... }` reads and answers records.
  - A wrong field is a 422 that names it, and a change asked for by another site's page is a 403.
- **`api.typescript()` writes the browser's client, typed from the records.** Without a build step, import `/api/client.js`.
- **`api.events("/changes", Todo::doc())` pushes values to every page that listens.**
- **`server.spa("web/dist")` serves a built app, with `index.html` for the addresses it routes itself.**
- **`server.use { req, next -> ... }` runs around every request.**
- **`throw Server::failure(404, "no such todo")` answers with that error.** Before: any exception was a 500.
- **`Todo::doc().list()` is the shape of a JSON array.**
