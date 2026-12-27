### Added

- **A regex pattern works inside a list or a record pattern.** `case ["get", re"id=(\d+)" (id)] =>` names the group in place.
  - Before: a syntax error.
