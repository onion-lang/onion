### Added

- **`[a, b] match { ... }` needs cases for two elements only.**
  - Before: E0129 asked for `[]`, `[_]` and longer lists, which cannot come.
- **An operator on a class of your own names the method it calls.** `-money` without one says: add `def negate(): Money`.
