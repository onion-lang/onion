### Added

- **A `match` case after `case name =>` or `case _ =>` now warns W0003 (unreachable code).**
  - Before: `case limit => ...; case 3 => ...` compiled silently, and `case 3` never ran.
  - Now: each later case gets W0003. To compare with a local, write `` case `limit` => ``.
