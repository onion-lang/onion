### Breaking

- **A List's `find`, `first`, `last`, `maxBy` and `minBy` give a `T?`.**
  - Before: `xs.find { ... }.length()` compiled and failed at run time when nothing matched.
  - Now: E0070. Write `?.`, `?:` or `xs[0]` ([how to update](docs/migration/pre-1.0.md)).

### Fixed

- **`xs.first` and `xs.last` mean `xs.first()` and `xs.last()` on every Java.** On Java 21 the form without parentheses threw on an empty list.
