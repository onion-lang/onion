### Added

- **An `Outcome` hands out its value under the same names as a `Result`.** New are `getOrThrow()`, `getOrThrow { defects -> error }`,
  `orElseGet`, `recover`, `forEach`, `exists` and `toList`. An `Option` has `getOrThrow()` and `toResult(error)`.
