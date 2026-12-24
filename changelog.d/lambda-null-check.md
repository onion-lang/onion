### Fixed

- **A null check holds for a `var` inside a lambda.** `() -> { var n = first; while n != null { n = n.next } }`
  compiles, and so does the same loop in a method of `new T { ... }`. Before: E0070.
