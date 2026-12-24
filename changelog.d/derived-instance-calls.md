### Added

- **`user.toJson()` works on a record with `derive!(Json)`.**
  - `toYaml()` and `toMap()` too, and `user?.toJson()` when the user may be null.
  - Before: E0005; only `User::toJson(user)` compiled, and it still does.
