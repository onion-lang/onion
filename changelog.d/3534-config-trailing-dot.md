### Fixed

- **`Config::get(c, "database.")` returns `null`, not the `database` object.**
  - Before: a trailing dot was dropped, so `getString` returned the parent map's text instead of the default.
  - Now: the empty last segment is a key like any other, as `"a..b"` already was.
