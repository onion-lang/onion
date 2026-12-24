### Breaking

- **`[["a", 1], ["b", null]]` is a `List[List[Object?]]`, so `xs[1].size` compiles.**
  - Before: `List[Object]`, and E0004.
  - Such a list in a variable no longer goes to a `List[Object]`: declare it as one.
