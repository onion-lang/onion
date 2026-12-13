### Fixed

- **E0005's `available:` hint no longer lists private methods.**
  - Before: `Db::open("x")` offered `open(String, Properties)`, a private helper.
  - Now: only methods the call site can access are listed.
