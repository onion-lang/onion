### Fixed

- **`Url::parse("http://my_service:8080/")` and `Url::parse("https://例え.jp/")` give a `Url`.**
  - Before: null, and `Url::of` threw "not a URL with a scheme and a host".
  - Now: `host()` is `my_service` / `例え.jp`, and `port()` reads the port that is written.
