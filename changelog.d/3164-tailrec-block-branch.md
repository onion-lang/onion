### Fixed

- **A `@TailRecursive` group written `= if c { x } else { stmt; f(..) }` no longer overflows the stack (#3164).**
  - Before: a statement before the tail call left the group unoptimized, with no W0016.
  - Now: the group runs as a loop, as the `return` form does. A branch that declares a local still gets W0016.
