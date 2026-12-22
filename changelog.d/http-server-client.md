### Breaking

- **`Server` answers 413 to a request body over 10 MiB.**
  - Before: a body of any size was read into memory.
  - Fix: `server.maxBodySize(bytes)` sets another limit.
- **In a path given to `server.handle`, a segment that starts with `:` is a parameter.**
  - Before: `:id` matched only the text `:id`.

### Added

- **`server.get("/todos/:id") { req -> ... req.param("id") }` routes by method and path.**
  - Also `post`, `put`, `delete`, `patch` and `route(method, ...)`. `/todos/new` wins over `/todos/:id`.
  - A known path with another method answers 405 with `Allow`.
- **`server.files("/assets", "public")` serves a directory.**
  - Nothing outside it is served, nor any hidden file.
- **`Server` handles bodies that are not text.** `req.bytes()`, `Server::bytes(content, type)` and `Server::file(path)`.
- **`Server` reads and sets cookies.** `req.cookie("sid")`, `response.withCookie("sid", token)` and `Server::cookie(...)` for the attributes.
- **`http"...".download("data.zip")` streams to disk, and `http"...".bytes()` reads bytes.**
  - Both throw on a status other than 2xx, so an error page is never saved as the file.
  - `Http.Response.bytes()` and `Http.Request.bodyBytes(...)` do the same for the request builder.

### Fixed

- **`Server` sends an empty body with `Content-Length: 0`.** Before: chunked.
