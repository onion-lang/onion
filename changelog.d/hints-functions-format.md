### Fixed

- **More errors say what Onion writes instead.**
  - `require(ok, "...")`, `error("...")`, `TODO()`, `sorted(xs)`, `enumerate(xs)`, `zip(xs, ys)`, `open(path)` and `1 if c else 2` have hints.
  - `#{n,04x}` and `#{x,.2f}` say that a format goes after `:`.
  - A mistake inside `#{...}` no longer gets a hint about enum constants.
