### Added

- **`[test-dependencies]` in `onion.toml` lists libraries that only the tests use.**
  - `onion test`, `onion check` and the editor use them for `tests/`; `run`, `package` and `publish` leave them out.
  - `onion add --test group:artifact` adds one, and `onion.lock` pins it.
