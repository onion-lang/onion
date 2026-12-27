### Added

- **A part of a record or list pattern may give several values.** `case Bin("+" | "-", l, r) =>`,
  `case [1 | 2, rest...] =>`, `case Paint(RED | GREEN, _) =>`. Before, `|` worked only between whole patterns.
