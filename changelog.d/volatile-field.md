### Fixed

- **A `volatile var` field is volatile.**
  - Before: the modifier was accepted and dropped, so the class file had an ordinary field.
  - Now: the field carries the JVM `volatile` flag, instance or static.
