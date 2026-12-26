### Changed

- **An unknown type names the library class that holds it.** `val ch: Channel[Int]` now says `did you mean: Concurrent.Channel`. Before: only E0003.
- `timer.stop()` on what `Concurrent::every` returns now points to `close`.
- **`next(req)` on a value that is no function names the method to call.** Now: `Call its method: .handle(Server.Request)`. Before: no hint, or one to leave out the parentheses.
- `Files::parent`, `Files::name` and `Files::deleteAll` point to `getParent`, `getFileName` and `deleteDir`.
