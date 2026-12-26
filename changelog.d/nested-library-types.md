### Changed

- **An unknown type names the library class that holds it.** `val ch: Channel[Int]` now says `did you mean: Concurrent.Channel`. Before: only E0003.
- `timer.stop()` on what `Concurrent::every` returns now points to `close`.
