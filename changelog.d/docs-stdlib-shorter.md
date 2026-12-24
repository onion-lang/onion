### Fixed

- **The standard library reference says which string calls run Java's own method, in one table each.**
  - `Strings` and `Regex` had long notes on this. The `Regex` one listed calls that never compiled, such as `s.findAll(p)`.
  - `Hash::sha256(text)` and the other digests take a `null` text; the page said they did not.
