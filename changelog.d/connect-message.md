### Added

- **`n.floorMod(m)` wraps around,** as an index in a ring does: `(-1).floorMod(5)` is 4.
- **`Text::indent(text, 4)`** moves every line by a number of spaces.

### Fixed

- **A refused connection says where it tried to go:** `could not connect to 127.0.0.1:8080`.
  Before: `ConnectException` with no message.
- **More names of other languages get a hint:** `0o17`, `255.toString(16)`, `Env::get`, `Rand::int`, `Proc::sh`.
