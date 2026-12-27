### Breaking

- **A name in `case [a, b] =>` is a new variable.** Before, the list was compared with the values of `a` and `b`. Migration: write `` case [`a`, `b`] => `` to compare.

### Added

- **`match` takes a list or an array apart.** `case [] =>`, `case ["add", name] =>`, `case [first, rest...] =>`, `case [_..., last] =>`. A length that no case takes is reported.

### Fixed

- **A pattern with one name twice, such as `P(a, a)`, is E0007.** Before, the compiler failed with I0000.
- **Comparing an `Object` with a number has no effect.** A `tool` that did so got E0077 for `unknown`.
