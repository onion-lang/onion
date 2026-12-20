### Added

- **A parameter list may break across lines, in a class body too.**
  - Before: `def f(` followed by a line break was a syntax error for a method.
  - Now: break after `(`, after a `,` and before `)`, as in a call.
