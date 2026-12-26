### Fixed

- **`val s: Set[Long] = [1, 2].toSet` compiles, and so does an empty `[].toSet`.**
  The elements take the type expected of the set, as in a list. Before: E0000, or E0005 as an argument.
- **A `match` that gives a `Map[?, ?]`'s value or `null` no longer warns.**
  W0012 told you to declare the type as `??`.

- **`tokens + [new At(new End(), i)]` types the literal as the list beside it.** Before: E0001. Maps and sets too.

### Added

- **More class fields need no type:** `val WORD = re"\w+"` (also `duration`, `file`, `http`), and a list or map literal
  whose values are all of one kind, such as `val weights = ["a": 1, "b": 2]`.
