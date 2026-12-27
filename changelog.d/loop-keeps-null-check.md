### Added

- **A null check before a loop holds inside it, when the loop only assigns non-null values.**
  - Before: `if at == null { return }; while true { at.go(); ...; at = next }` was E0070 at `at.go()`.
  - Now: it compiles, if `next` cannot be null there. The same goes for `at is Node`.
