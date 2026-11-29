### Changed

- **`def greet(self)` now says what to do (#3119).**
  - Before: `Syntax error. Encountered "self", but expecting ")"`, with no hint.
  - Now: the error adds a hint to drop `self` and use `this` in the body.
