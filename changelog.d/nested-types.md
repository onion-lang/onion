### Added

- **A class, record or enum body may declare types.**
  - `class Parser { public: record Result(n: Int) }` declares `Parser.Result` (`Result` inside `Parser`).
  - `class`, `record`, `interface` and `enum` are allowed. A nested type holds no outer instance, as a Java `static` nested class.
  - A type in a `private:` section can be named only inside its outermost type (E0015).
