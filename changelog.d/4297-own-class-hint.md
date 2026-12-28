### Fixed
- **E0005 says when your own class hides a standard one.**
  - Before: `Server::start(8080)` after `import { geo.* }` (where `geo` has a `Server`) said only "not found".
  - Now: the hint says `Server` is `geo.Server` here and to write `import { onion.Server }`.
