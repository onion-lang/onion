### Added

- **A method in `new L { ... }` takes its return type from the one it implements.** `new Comparator[String] { def compare(a: String, b: String) = a.length() - b.length() }` compiles; it was E0051.
- **W0046 warns when a program starts a `Server` and ends at once.** Call `await()` on the server last.
- **More hints for forms Onion writes in another way.**
  - `lines.flatMap { s -> s.split(" ") }`: add `.toList` in the function.
  - `Map[String, (Int, String)]`: write `Pair[Int, String]`.

### Fixed

- **`Stats::percentile` no longer loses digits it could keep.** The percentage is divided last.
