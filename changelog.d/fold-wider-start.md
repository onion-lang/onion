### Fixed

- **`events.fold(new Empty()) { s, e -> evolve(s, e) }` compiles when `evolve` returns the shared type.**
  - Before: E0000, and the start had to be written `new Empty() as State`.
