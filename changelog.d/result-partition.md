### Added

- **`Result::partition(results)` gives every value and every error.**
  `val (rows, problems) = Result::partition(lines.map(parse))` reports all the bad lines, where `Result::all` stops at the first.
- **`res.errorOrNull()`** is the error, or null on an `Ok`.
- **More hints for other languages' names.** `res.unwrap()`, `opt.isPresent()` and `future.thenApply(f)` name the Onion
  method, and `def +(o: V)` says to write `def plus(...)`.
- **Two more hints.** A `Stream` where a `List` is expected names `stream.toList()`, and `xs.sorted(comparator)` names
  `sortedWith`.
