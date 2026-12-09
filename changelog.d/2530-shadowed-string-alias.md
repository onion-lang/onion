### Fixed

- **A json-shape record whose file imports its own `String` now gets E0061, not E0021.**
  - Before: E0021 about a generated constructor.
  - Now: E0061 at the component that uses another file's `String` alias.
