### Fixed

- **`url.resolve("/a/../b")` gives `/b`.** A link that starts with `/` kept its `.` and `..`. Browsers take them away, as RFC 3986 says.
