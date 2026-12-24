### Added

- **Local functions declared one right after the other call each other in any order.** Before, `def sum() { ... atom() ... }` before `def atom()` was E0005.
