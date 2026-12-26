### Added

- **`people.sortedBy { p -> [p.city(), p.name()] }` sorts by several keys.** A List or a `Pair` compares part by part, also in `maxBy` and `minBy`. Before: a ClassCastException.
- **`Result::all(results)` gives every value, or the first error.** `Result::all(lines.map(parse))` is a `Result[List[Row], String]`.

### Fixed

- **A null sort key comes first.** Before: a NullPointerException.
- **`import { java.util.* }; println(1)` on one line parses.**
