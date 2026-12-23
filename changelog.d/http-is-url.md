### Added

- **`Http::isUrl(text)` tells whether `Http::request` takes a text as a URL.**
  - Use it for a URL from a user or a file. `Http::request` still throws `IllegalArgumentException` for a wrong one.
