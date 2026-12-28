### Added

- **Contracts about `String`, `Double` and `Float` are proved.**
  - Before: `ensures result.startsWith(dir)`, `result.length() == 2` and `result >= 0.0` were often left unproved (`W0048`).
  - Now: they are proved, or shown to be wrong with real values, such as `price = Infinity, rate = 1.0, result = NaN`.
  - Under `@Verified` and `--contracts verify`, such a mistake is `E0136` instead of `E0137`.

### Fixed

- **`(s + "!") === (s + "!")` is no longer proved to be true.** The two are equal texts, but two objects.
