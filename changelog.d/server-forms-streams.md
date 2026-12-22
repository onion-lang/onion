### Added

- **`req.form()` reads HTML forms and file uploads.** `form.file("photo")!!.saveTo(path)` keeps a file.
- **A long request body no longer has to fit in memory.** Over 1 MiB it waits in a temporary file, and `req.open()` reads it as a stream.
- **`server.maxBodySize("/videos", bytes)` sets the limit of one path.**
- **`Server::stream("text/csv") { out -> ... }` writes an answer bit by bit.**
