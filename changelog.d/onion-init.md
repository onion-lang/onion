### Added

- **`onion init` makes the current directory a project.**
  - It writes `onion.toml`, and a first source and test where there are none.
  - Existing files are never changed; `.on` files outside `src/` are listed.
