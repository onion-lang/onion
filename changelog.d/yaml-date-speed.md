### Changed

- **`Yaml::stringify` is about ten times as fast, and `Yaml::parse` three times.** The results are the same.
- **`DateTime::parse` is over twice as fast for a time with `Z` or an offset, and five times for a date alone.**
