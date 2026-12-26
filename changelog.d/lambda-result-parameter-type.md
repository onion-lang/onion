### Fixed

- **`new Grid(rows.map { _ -> [] })` compiles where `Grid` takes a `List[List[Int]]`.**
  - Before: E0021 or E0005, unless the list was put in a typed `val` first.
  - Now: the lambda's result takes the type of the parameter.
- **`xs.map { _ -> null }` no longer warns that `Object` is not nullable (W0012).** Nobody wrote that type.
- **`val n: Int = result match { case Ok(v) => v; case Err(_) => 0 }` no longer warns (W0015).** The same goes for
  `Future.await()`, `Retry.run { }`, `Cache.get(key) { }`, a map's `fold`, and `counts.getOrDefault(k, 0)`.
