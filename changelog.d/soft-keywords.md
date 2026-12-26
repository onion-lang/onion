### Added

- **`type`, `record`, `instance` and `forward` are ordinary names where no declaration follows.** `record Token(type: Kind)`, `val type = 1` and `token.type()` need no backticks.
- **Any keyword but `class`, `this`, `super` and `new` is a name after `.`, `?.`, `::` and `def`:** `p.or(q)`, `Thread::yield()`, `def is(n: Int): Boolean`.

### Fixed

- **A generic method can be called where a type parameter of the same name is in scope.** In a method with its own `B`, `pair(b).map { p -> p.first() }` was E0000 when `map` names its result `B` too.
- **`#{name:<8}` says how to pad:** `#{name,-8}`.
