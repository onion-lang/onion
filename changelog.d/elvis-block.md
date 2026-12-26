### Added

- **`x ?: { ... }` works out the fallback in a block.** Its last expression is the value.
  - Before: a syntax error at `{`.
  - In a condition (`if a ?: b {`), `{` still opens the body.
- **A `;` may follow a method's `{ ... }`,** so several members fit on one line.
