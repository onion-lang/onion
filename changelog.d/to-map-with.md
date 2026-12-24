### Added

- **`xs.toMap { x -> new Pair(k, v) }` makes a map in one step.** It works on a `List`, a range, a `Set` and your own `Iterable`. When two pairs have the same key, the later one wins.
