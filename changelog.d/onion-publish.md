### Added

- **`onion publish` puts a library on Maven Central.**
  - A `[publish]` table in `onion.toml` holds what Central asks for: group, description, license, repository and developer.
  - It uploads and checks, and you press Publish on the page; `--release` does that too. `--dry-run` needs no account.
- **Top-level functions of an Onion library from Maven can be called by name**, when `onion publish` made the library.
