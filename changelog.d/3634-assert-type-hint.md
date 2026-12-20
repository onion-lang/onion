### Fixed

- **`Assert::equals(6, total)` with a `Long` total now says why it failed.**
  - Before: `Expected <6> but was <6>`.
  - Now: `Expected <6> (Integer) but was <6> (Long)`. Values that print differently keep the old message.
