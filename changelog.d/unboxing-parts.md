### Fixed

- **W0015 no longer warns for a value that cannot be null.** `foreach (i, x) in xs.withIndex()`,
  `val (a, b) = pair`, `pair.first()` and `foreach x in xs` over a `List[Int]` parameter were reported.
  A value that a Java call made is still reported.
