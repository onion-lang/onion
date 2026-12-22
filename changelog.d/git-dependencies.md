### Added

- **A project can use a library from a git repository: `greeter = { git = "https://github.com/someone/greeter", tag = "v1.0.0" }`.**
  - `onion add --git <url>` writes the entry, with the newest version tag.
  - `onion.lock` records the commit, so a tag that is moved later changes nothing.
