### Breaking

- **`xs.zip(ys)` gives a `List[Pair[A, B]]`, so both halves keep their types.**
  - Before: a `List[List[Object]]`, and `(pair[1] as Int) + 1` for every use.
  - Now: `foreach (name, age) in names.zip(ages) { println(age + 1) }`, or `pair.first()` and `pair.second()` ([how to update](docs/migration/pre-1.0.md)).

### Added

- **`Pair[A, B]`, a record of two values.** It also serves a function with two results: `val (low, high) = minMax(xs)`.
- **`zip` without a function works on a range, a `Set` and any `Iterable`.**
