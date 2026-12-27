### Fixed

- **`Toml::parse` works on Java 17 for a key inside a table.**
  - Before: `NoSuchMethodError: java.util.List.getLast()`. Java 21 and later were not affected.
- **`if pre() == null { return ... }` in a record holds for the next `pre()`.**
  - Before: only `this.pre()` was known not to be null; the bare name was E0070.
