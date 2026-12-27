### Added

- **`case v @ TVar(id) =>` names the whole value beside its parts.** `v` is a `TVar` there. It was a syntax error.
  - It works inside other patterns, too: `case Fn(l @ TVar(_), r) =>`.
  - Choices go in parentheses: `case Bin(op @ ("+" | "-"), l, r) =>`.
