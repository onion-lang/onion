### Added

- **New warning `W0049`: a name in a list or record pattern hides a local of the same name.**
  - `val a = 1; xs match { case [a, b] => ... }` binds a new `a`; before v0.172.0 it compared with the local.
  - Write `` `a` `` to compare, or rename the pattern name.
