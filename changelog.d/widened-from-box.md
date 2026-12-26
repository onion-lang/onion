### Fixed

- **A number out of a list or a map goes where a wider number is wanted.** `val n: Long = xs[0]` and `Math::sqrt(xs[0])` work for a `List[Int]`, as they do for a plain `Int`.
  - Before: `counter.add(xs[0])` was E0005, "argument 1 is `Int`, and `Long` is wanted".
  - It holds for arguments, variables, results, and elements of a `List[Long]` or `Map[String, Double]`.
