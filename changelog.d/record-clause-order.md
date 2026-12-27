### Added

- **`derive!(Json)` and `from re"..."` may follow `conforms` on a record.**
  - `record Opened(owner: String) conforms Event derive!(Json)` compiles.
  - Before: E0124, "there is no syntax `derive!`".
- `n.sign()` gives -1, 0 or 1.
