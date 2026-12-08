### Fixed

- **`Archive::entries(zip)[0].length()` compiles: `entries` and `unzip` return `List[String]`.**
  - Before: E0005 "a method applicable for E.length() is not found".
