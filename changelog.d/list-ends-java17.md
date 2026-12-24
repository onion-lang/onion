### Added

- **`xs.filterIsInstance(Circle::class)` gives a `List[Circle]`.**
- **`xs.reversed()`, `removeLast()`, `removeFirst()`, `addFirst(x)` and `addLast(x)` work on Java 17.** Before,
  a program that used them compiled only on Java 21. `reversed` also works on a range, an array and a set.

### Fixed

- **`memo.getOrPut(n) { ... }` no longer warns W0015** when the block gives a number.
- **A call on a value typed `Object` gets a useful hint.** Before, `json["a"]` was answered with "did you mean: wait".
