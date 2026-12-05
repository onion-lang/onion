### Breaking

- **`onion.Sets` is gone; call the method on the set: `a.symmetricDifference(b)` (#3320).**
  - Before: `Sets::union(a, b)`, `Sets::filter(a, f)`, `Sets::of(1, 2)`, `Sets::newSet[Int]()`, `Sets::fromList(xs)`.
  - Now: `a.union(b)`, `a.filter(f)`, `Set::of(1, 2)`, `new HashSet[Int]()`, `xs.toSet()`. A `Sets::` call is a compile error.
  - `a.union(b)`, `a.intersection(b)`, `a.difference(b)` and `a.toList()` return unmodifiable results, as those calls already did. The `Sets::` forms returned mutable ones.
  - A `null` set is no longer read as an empty set: the call throws `NullPointerException`.

### Changed

- **A `Set`'s methods are written in Onion.**
  - Before: Java code in `onion.Sets`, `onion.Colls` and `onion.Iterables`.
  - Now: one `extension[T] Set[T]` block in the prelude. Results and iteration order are unchanged.
