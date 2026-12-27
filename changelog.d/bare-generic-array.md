### Added

- **`new Class[0]` needs no type arguments.** It is a `Class[?][]`, as `new List[3]` is a `List[?][]`. Before: E0066.
