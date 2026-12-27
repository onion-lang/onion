### Added

- **A function that takes nothing can be passed by its name: `retry(3, load)`, `val f: () -> Int = load`.**
  - Before: an error, since the name called the function. `() -> load()` was needed.
  - Where the value itself fits, the name still calls the function.

### Changed

- **More hints for the forms of other languages.** `e::class` and `p.class` point to `getClass()`, `A.super.m()` to `super.m()`, and a `Server` handler that gives a text to `Server::text(s)`.
