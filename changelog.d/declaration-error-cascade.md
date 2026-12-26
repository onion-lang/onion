### Changed

- **An error in a declaration is reported once, not again wherever the declaration is used.**
  - `record P(total: Missing)` gives E0003 at `Missing` only. Before, `new P(1)` and `p.total()` were errors too.
  - The same holds for a `def` without a return type, and for a `val` whose value has an error.
- **A type that lacks its import is reported once in a file.**
- **`Pair::of(a, b)` suggests `new Pair(a, b)`** when a class has no such factory.
