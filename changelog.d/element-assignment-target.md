### Added

- **`req.query("page")` reads one query parameter.** It is null when the address has none. `req.param("page")` now says so when the route has no `:page`.

### Fixed

- **`commands["square"] = x -> x * x` needs no parameter type.** The value is read against what the map, list or array holds. It holds for `xs << (x -> x + 1)` and `m["a"] = new Pair(circle, 1)` too.
- **`rows << [1, 2.5]` puts Doubles into a `List[List[Double]]`.** Before, the 1 stayed an `Int`, and reading it as a `Double` failed at run time.
- **`catch` and `finally` may start a line after the `}`.** Before: a syntax error.
