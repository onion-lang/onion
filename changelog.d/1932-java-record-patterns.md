### Added

- **`case Result.Ok(v):` destructures a Java record.**
  - Before: `Result.Ok(v)` read as a member call, E0091; only `case o is Result.Ok:` worked.
  - Now: the dotted name binds the record's components, also for `Option.Some(v)` and `Outcome.Bad(..)`. `select` stays exhaustive (E0042).
