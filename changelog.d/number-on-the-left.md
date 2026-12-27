### Added

- **`2.0 * v` works where an `extension Double` has `times(v: V)`.** So do `+`, `-`, `/` and `%`, and `2 * v` finds it too.
- **`m.values.flatten` flattens any collection of lists,** not only a `List`.
- **`m.mapKeys { k, v -> ... }`** makes the new key from the value as well.

### Fixed

- **`val x: Object = if c { true } else { 1.5 }` compiles.** It was E0000. In a lambda that gives an `Object` the same
  branches compiled, but the value was lost and the lambda gave null.
- **`xs.fold[List[Line]]([]) { acc, x -> ... }` uses the written type for `acc`.** It was ignored, and the error asked for it.
- **A type that only a bound mentions is worked out:** `T` in `def first[T, C extends Iterable[T]](c: C): T?`.
- **`case Empty =>` is the case `Empty` in a type that has `isEmpty()` too.** It was taken for that getter (E0000).
