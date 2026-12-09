### Fixed

- **`dec(Int)` in a subclass no longer hides an inherited `dec(JInteger)` from a `history` check.**
  - Before: the two counted as one method, so a history broken by `Base.dec` was not reported.
  - Now: they are overloads, and the inherited one gets E0109 or W0024.
