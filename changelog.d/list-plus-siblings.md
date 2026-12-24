### Added

- **`circles + squares` is a `List[Shape]` when both are a `Shape`.**
  - Before: E0001 unless each list was annotated `List[Shape]`.
  - Now: the sum is a list of the class or interface that both share. `circles + shapes` works too.
  - Two lists that share only a Java type, such as `["a"] + [1]`, are still E0001.
