### Added

- **A method can be passed where a function is expected.**
  - Before: `xs.map(Json::parse)` was E0004, and a lambda was needed.
  - Now: `xs.map(Json::parse)`, `xs.map(String::trim)` and `val f: (Int, Int) -> Int = Math::max` compile.
