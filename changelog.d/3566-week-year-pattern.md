### Fixed

- **`DateTime::format(t, "YYYY-MM-dd")` is refused instead of printing the wrong year.**
  - Before: `Y` (week-based year) printed 2026-12-28 as `2027-12-28`.
  - Now: an IllegalArgumentException says "did you mean yyyy?". `DateTime::parse` checks too; `Y` with a week field `w` still works.
