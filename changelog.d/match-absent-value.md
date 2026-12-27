### Fixed

- **`ages[name] match { case 30 => ...; case _ => ... }` takes the `_` case for an absent key.**
  - Before: a NullPointerException. `ages[name] == 30` was already false.
  - `case null =>` beside `true` and `false`, or beside all constants of an enum, needs no `case _` either.
