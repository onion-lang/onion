### Fixed

- **A bare `greet` inside a static method calls the zero-arg static `greet()`.**
  - Before: E0002 `local variable greet is not found`, though `greet()` worked.
  - Now: both spellings call the static sibling.
