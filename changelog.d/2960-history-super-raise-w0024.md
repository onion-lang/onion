### Fixed

- **An override that only calls `super.inc()` gets W0024 under a subclass `history n >= old(n)`.**
  - Before: clean build, although `n = n + 1` can overflow.
  - Now: W0024 says the history is not checked for it.
