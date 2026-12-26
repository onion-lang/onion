### Added

- **`flatMap` takes a range, a set or any `Iterable`, not only a list:** `xs.flatMap { x -> 1..x }`. Before, E0000. A lambda passed to your own method with an `Iterable[R]` result works the same way.
