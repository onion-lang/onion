### Added

- **W0032: a class reading a non-constant top-level `val` warns when the build has several files.**
  - Before: another file as the entry point read `0`/`null`, silently.
  - Now: the warning suggests a class `static val`. Single-file scripts and literal `val`s are unchanged.
