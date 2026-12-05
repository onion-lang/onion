### Breaking

- **`onion.Maps` is gone; call the method on the map: `m.filter { k, v -> v > 1 }` (#3320).**
  - Before: `Maps::filter(m, f)`, `Maps::mergeWith(a, b, f)`, `Maps::countBy(xs, f)`, `Maps::newMap()`.
  - Now: `m.filter(f)`, `a.mergeWith(b, f)`, `xs.countBy(f)`, `[:]` with a declared type. A `Maps::` call is a compile error.
  - `m.keys()`, `m.mapValues(f)` and `xs.groupBy(f)` return unmodifiable results, as those calls already did. The `Maps::` forms returned mutable ones.
  - `m.values()` is `java.util.Map`'s live view, as it already was. `Maps::values(m)` returned a list.
  - A `null` map or list is no longer read as an empty one: the call throws `NullPointerException`.

### Changed

- **A `Map`'s methods, and a `List`'s `groupBy` and `countBy`, are written in Onion.**
  - Before: Java code in `onion.Maps` and `onion.Colls`.
  - Now: `extension[K, V] Map[K, V]` and `extension[T] List[T]` in the prelude. Results and iteration order are unchanged.

### Fixed

- **`(0..<10).step(2)`, `m.toList()` and `arr.toList()` are `pure` inside a `tool`.**
  - Before: each inferred `unknown`, so the tool needed `requires { unknown }` (E0077).
  - Now: the prelude's extension methods are in the effect table as `pure`.
