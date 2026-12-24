### Changed

- **A call with the wrong arguments shows what the method takes, also when it is an extension's.**
  - Before: `xs.filterIsInstance()` said only that no such method was found.
  - Now: `available: filterIsInstance(Class[R])`.
