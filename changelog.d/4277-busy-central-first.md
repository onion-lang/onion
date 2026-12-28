### Fixed

- **A library a busy repository refused says so first, with a mirror to add.**
  - Before: `unresolved dependency: ...: not found` came first; the HTTP 429 line followed it.
  - Now: the HTTP 429 comes first, then the URL of a Maven Central mirror and how to add it to `onion.toml` or a script.
