### Changed

- **A `match` used as a value with no `case _` now says so: E0129.**
  - Before: E0027 "type void is not a boxable type", or E0020.
  - Now: E0129 "this `match` is used as a value, so it needs a `case _ =>`".
