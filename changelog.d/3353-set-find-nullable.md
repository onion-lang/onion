### Fixed

- **`set.find { ... }` is typed `T?`, so an unchecked use is a compile error, not a crash.**
  - Before: `names.find { n -> n.startsWith("z") }.length()` compiled, then threw on `null`.
  - Now: E0070 at the call; handle the miss with `?.`, `?:` or an `if` check.
