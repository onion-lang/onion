### Changed

- **E0003 shows the import to add.** `val a: BigDecimal = ..` without one: ``hint: add `import { java.math.BigDecimal }` ``.
- **E0003 names the part that is missing.** `List[LocalDate?]` reports `LocalDate`, not the whole type.
- **"did you mean" stays close to what was written.** `Strings::trimm(s, 1)` suggests `trim`, and `Fooz` no longer suggests `Long`.

### Fixed

- **One mistake in a nested lambda is one error.** `rows.map { row -> row.map { n -> n.nope() } }` also reported `row.map`.
- **`xs.fold(d) { best, x -> x }` compiles in a method of `T extends Comparable[T]` when `d` is a `T?`.** Before: E0000.
