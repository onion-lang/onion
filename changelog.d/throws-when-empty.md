### Added

- **`xs.max ?: 0` is a warning, `W0040`.** `max` throws for an empty list, so the default was never used. Write `xs.maxOrNull() ?: 0`.
