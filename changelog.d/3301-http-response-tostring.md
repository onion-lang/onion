### Fixed

- **`println(r)` on an `Http.Response` shows its status and body size (#3301).**
  - Before: `onion.Http$Response@5f7f2382`.
  - Now: `Http.Response(200, 29 bytes)`, like `Server.Response`.
