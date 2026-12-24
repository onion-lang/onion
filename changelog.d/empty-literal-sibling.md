### Fixed

- **`m[key] ?: []` compiles.** The empty literal takes the type of the left side.
  - Before: E0001, "not applicable for type List[Int], List[Object]".
  - Also `?: [:]`, `?: Option::none()`, and `[1, 2]` for a `List[Long]?`.
- **An empty `[]` in one `case` or `catch` takes the type of the others.** Before, the result was a `List[?]`, and `xs[0] + 1` was E0001.
