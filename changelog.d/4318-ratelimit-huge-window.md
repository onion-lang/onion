### Fixed

- **`new RateLimit(1, Long::MAX_VALUE)` limits tries.**
  - Before: a window above about 9.2e15 seconds overflowed, and every try was allowed.
  - Now: such a window lasts as long as the clock can count, so the second try is refused.
