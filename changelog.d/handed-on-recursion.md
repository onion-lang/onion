### Fixed

- **No W0015 for a generic method that calls itself on another object**, such as a `fold` that goes on with `tail.fold(f(init, head), f)`.
- **No W0015 for `foreach n in free(row) { cells[n] = n }`** when `free` is a function of your own whose `List[Int]` can hold no null.
- **`result.ifErr { }` and `result.value()` name Onion's method** (`forEachError`, `getOrThrow`).
- **`http"#{base}/users"` is W0013.** The text of such a literal is raw; write `http("#{base}/users")`.
