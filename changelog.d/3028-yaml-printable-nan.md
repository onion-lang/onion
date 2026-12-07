### Fixed

- **`printable` is false for a NaN or infinite component of a YAML shape value.**
  - Before: `printable` said true, then `print` threw.
  - Now: `printable` is false whenever `print` would throw.
