### Added

- **`def fail(message: String): Nothing { throw ... }` declares a function that never returns.**
  - `val port = text.toIntOrNull() ?: fail("not a port")` compiles, as with a `throw` there.
  - After `if x == null { fail("no x") }`, `x` is not null.
  - A body that may reach its end is E0067.
