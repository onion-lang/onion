### Added

- **`Url` takes a web address apart and builds one safely.** `Url::of(base).child(name).withQuery("page", 2)`
  escapes what you put in; `host()`, `query("page")` and `resolve("../b")` read it.
- **`Format::parseDuration("1h30m")` reads a length of time.** A `Duration` in a JSON, YAML or TOML record and in
  `Config::env` takes the same text; before, only `PT1H30M`.
