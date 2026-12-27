### Added

- **`xs.forEach(log::add)` and `xs.map(this::label)` pass a method of one object as a function.**
  - Before: `log::add` was E0003 and `this::label` a syntax error, so a lambda was needed.
  - The object must be in a `val`, a parameter or a field that never changes.
