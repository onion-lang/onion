### Fixed

- **`new R(new TreeMap(), [])` is an error when the second parameter is a `Set`.**
  - Before: it compiled, and the program stopped later with an `IncompatibleClassChangeError` or a `VerifyError`.
  - Now: E0021, which names the argument and its type.
