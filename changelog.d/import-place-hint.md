### Changed

- **A wrong name in an `import` is marked at its own line, with the class that was likely meant.**
  - `java.utl.List` suggests `java.util.List`, and `java.util.ArayList` suggests `java.util.ArrayList`.
  - Before, the error pointed at the word `import` and suggested nothing.
- **`(a, b) => a + b` says that a lambda is written with `->`.** Before, the hint was about tuples.
