### Fixed

- **`Yaml::stringify` refuses a top-level scalar, `null` or an empty `List`.**
  - Before: it wrote `hello`, `null` or an empty text; `Yaml::parse` then failed, or read `[]` back as `{}`.
  - Now: it throws `IllegalArgumentException` with a hint (wrap the value in a Map, e.g. `["v": x]`).
