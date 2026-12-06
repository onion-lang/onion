### Fixed

- **A `history` over a method call (`history snap >= old(snap)`) now warns (W0024) at an inherited method that writes a field.**
  - Before: no warning; the history was broken silently.
  - Now: the same W0024 as `history total >= old(total)` gives.
