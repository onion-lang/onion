### Fixed

- **`bind(Clock::class) { new FixedClock() }` compiles for a `bind[T](c: Class[T], make: () -> T)`.**
  - Before: E0000, because the lambda alone was a `() -> FixedClock`.
  - Now: the other arguments decide `T`, and the lambda is typed for it. `firstOr(longs) { 3 }` works too.
