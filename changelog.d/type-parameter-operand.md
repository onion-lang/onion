### Fixed

- **`xs << 1` is an error for a `List[T]` of the method's own `T`,** as `xs.add(1)` is (E0000). So is `this + 1` where
  `plus` takes a `T`. Before, both compiled, and reading the list back threw a `ClassCastException`.
- **An error about a type `R` that nothing has settled says what to write:** `ask[Long] { reply -> ... }`.
