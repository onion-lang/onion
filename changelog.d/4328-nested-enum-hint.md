### Fixed

- **The "did you mean" for a nested enum constant compiles when pasted.**
  - Before: `did you mean: K$Inner::DEEP`, a syntax error.
  - Now: `did you mean: K.Inner::DEEP`.
