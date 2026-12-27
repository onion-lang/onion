### Added

- **`val (first, rest...) = xs` takes the rest of a list or an array.** Before, `...` there was a syntax error.
- **`"2026-02-28".toLocalDateOrNull()` reads a date from text**, and `toLocalDateTimeOrNull()` a date with a time. Text that is none gives `null`.
