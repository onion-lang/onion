### Fixed

- **E0106 underlines the call that reaches an impure override, not an earlier pure call of the same name.**
  - Before: `requires q.add(1) > 0 && p.add(1) > 0` blamed the pure `q.add(1)` when `p.add` can run `R.add`.
  - Now: it points at `p.add(1)`.
