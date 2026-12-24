### Added

- **`adder(1)(2)`, `steps[0](x)` and `(f ?: g)(x)` call the function an expression gives.** Before, the second
  `(` was a syntax error.
- **`"a1b2".count { c -> c.isDigit() }`, `filter`, `all` and `any` work on a text's characters,** and
  `text.split(re",\s*")` takes a pattern.

### Changed

- **E0019 says how to call a static method,** and `"%d".format(n)` points to `formatted`.
