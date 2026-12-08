### Fixed

- **A call through `Iterables::`, `Sets::` or `Maps::` says the class was removed.**
  - Before: E0003 "add an import", with a guess like `did you mean: Int`.
  - Now: E0003 says to call the method on the value: `xs.foldl(0, f)`.
