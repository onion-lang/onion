### Changed

- **More habits of other languages get a hint that shows the Onion form.**
  - Calls: `xs.append(4)`, `m.sortedByValue()`, `s.isalpha()`, `5.0.format("%.2f")`, `async { }`, `runCatching { }`.
  - Declarations: `x: Int | String`, `class A implements B`, `int size();`, `enum A { X = 1 }`, `get x()`.
  - `Instant.now()` without its import names the import to add.

### Fixed

- **`foreach i in xs.reversed()` over a `List[Int]` has no false W0015.** The same holds for `xs.subList(0, 2)`.
