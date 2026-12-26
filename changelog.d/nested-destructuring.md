### Added

- **A part can be taken apart in its turn: `val (a, (b, c)) = pair`.** Before: a syntax error.
  - It works in `foreach (i, (k, v)) in xs.withIndex { ... }` and in `{ (a, (b, c)) -> ... }` too.
- **A record's component that is a function is called like a method: `task.run(3)`.** Before: E0005, and
  `task.run()(3)` was needed. `task?.run(3)` works for records and for fields.
- **More errors show Onion's way to write it.** Among them: `Int::MAX`, `3.times { }`, `c.isUpper()`,
  a `record` declared inside a function, and a list where a `Set` is expected.
