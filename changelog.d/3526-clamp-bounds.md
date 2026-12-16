### Fixed

- **`OnionMath::clamp(x, 10.0, 0.0)` now throws instead of returning `10.0`.**
  - Before: swapped bounds (`min > max`) silently returned `min` for every value.
  - Now: `IllegalArgumentException` naming both bounds, as Java's `Math.clamp` does. `clampInt` likewise.
