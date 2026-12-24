### Changed

- **More errors say what to write instead.**
  - `val n: Int = "3"` names `.toInt()`, and a wider number names `(n as Int)`.
  - `= if c { "a" }` says that the `else` is missing. Before: "this method cannot return a value".
  - `it`, `_.trim()`, `(1, "a")`, `[x for x in xs]`, `interface B extends A`, `pair[0]` and `record.x = 1` each show the Onion form.

### Fixed

- **A `match` that leaves a case out reports one error.** `println(c match { case RED => 1 })` was E0042 and also E0005 on `println`.
