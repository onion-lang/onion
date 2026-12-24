### Added

- **A field can leave out its type when the value names it: `val lock = new ReentrantLock()`.**
  - Before: a syntax error; only a local variable could.
  - Now: `new T(...)`, a literal or `(e as T)` gives the type. Any other value still needs it, and the error says so.
