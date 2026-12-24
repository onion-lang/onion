### Added

- **After `if t.due() != null`, `t.due()` is not null.**
  - It holds for record components and `val` fields read through values that cannot change: `user.address().city()`.
  - `if t.address()?.city() != null` tells that `t.address()` is not null either, and `is` works the same way.
