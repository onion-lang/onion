### Breaking

- **`onion.Iterables` is gone; call the method on the value: `(1..10).filter { x -> x > 3 }` (#3320).**
  - Before: `Iterables::map(it, f)`, `Iterables::foldl(it, 0, f)`, `Iterables::mapMap(m, f)`, `Iterables::sort(xs)`, `Iterables::listOf(1, 2)`, `Iterables::newList(n)`.
  - Now: `it.map(f)`, `it.foldl(0, f)`, `m.mapMap(f)`, `xs.sort()`, `[1, 2]`, `[]` with a declared type. An `Iterables::` call is a compile error.
  - A bare `foldl(xs, 0, f)`, `listOf(1, 2)` or `first(xs)` no longer resolves: `onion.Iterables` was a default static import.
  - On a `List`, `xs.map(f)`, `xs.filter(p)` and `xs.reverse()` return unmodifiable lists, and `xs.take(n)`/`xs.drop(n)` can return `xs` itself, as those calls already did. The `Iterables::` forms returned mutable copies.
  - `Iterables::toList(null)` was an empty list. A method call on `null` throws `NullPointerException`.
- **`filter` on a value declared as a Set class (`HashSet`, `TreeSet`) returns a `Set`.**
  - Before: a `List`, though the same call on a `Set` returned a `Set`.
  - Now: a `Set` for both, as `map` already did.

### Changed

- **An `Iterable`'s methods, a `Map`'s `mapMap` and a `List`'s `sort()` are written in Onion.**
  - Before: Java code in `onion.Iterables`.
  - Now: `extension[T] Iterable[T]` and its neighbours in the prelude. Results, iteration order and mutability are unchanged.
