### Fixed

- **A misspelled library method names the one meant.** `xs.fitler { ... }` and `s.capitlize()` now say `did you mean: filter` and `capitalize`. Before, only the class's own Java methods were suggested. Your own `extension` methods count too.
- **`s.afterLast("/")` suggests `substringAfterLast`:** where nothing is close, the only name that begins or ends with yours is shown.
- **A bare `PI`** (E0002) says `Math::PI`.
