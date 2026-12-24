### Breaking

- **`xs.reduce { a, b -> ... }` on a List is a `T?`.** An empty list gives `null`, and the type now says so.
  - Give a start value, `xs.reduce(0) { a, b -> a + b }`, or use `?:`.
