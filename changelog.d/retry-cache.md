### Added

- **`new Retry(3).run { download(url) }` tries again what fails now and then**, with growing waits; `onlyIf` picks the exceptions, `runUntil` looks at the result.
- **`new Cache[Long, User](1000, 60000L)` keeps slow results** with a limit on size and age. `cache.get(id) { load(id) }` loads a key once, however many threads ask.
