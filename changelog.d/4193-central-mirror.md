### Fixed

- **`./build.on build` falls back to Google's mirror of Maven Central when Central answers 429.**
  - Before: four retries against Central, then `HTTP 429 fetching ...`, and no build.
  - Now: each attempt tries Central, then the mirror; the lock's checksums still check every jar.
