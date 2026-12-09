### Fixed

- **A bare `log("x")` calls the top-level `log` when the superclass only has a private `log`.**
  - Before: E0013 on the inherited private method.
  - Now: the top-level function is called; E0013 stays when there is none.
