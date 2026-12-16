### Fixed

- **`DateTime::of(2026, 2, 30)` says what is wrong, in Onion's words.**
  - Before: `DateTimeException: Invalid date 'FEBRUARY 30'` (a raw JDK exception).
  - Now: `IllegalArgumentException: DateTime::of: 2026-02-30 is not a date (February 2026 has 28 days)`; a bad month, hour, minute or second names the field and its range.
