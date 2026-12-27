### Added

- **`show(xs.fold([]) { acc, x -> join(acc, [x]) })` compiles.** What `show` takes says what `acc` is.
  - Before: E0005 for `join(R, List[Int])`, and the type had to be written.
  - The same holds for a method, a static method and `new`.
- **`xs.combine(mapOf(sum))` takes the types `mapOf` cannot tell on its own from `xs`.** Before: E0000 with `Map[Object, Int]`. So do the calls in `chain(f, retrying(3), memo())` and `all(f, [retrying(3)])`.
- **`tags + ["x"]` and `tags - ["x"]` work on a `Set`,** with a list, a range or any other `Iterable`.
- **`s.removeSurrounding("[", "]")`** takes off both ends, or nothing.
- **`"2026-02-28".toLocalDate()` and `toLocalDateTime()`** read a date or throw, beside the `OrNull` forms.
- **`enum Level { LOW MID }` and `enum Level { LOW; MID }` say that the constants need commas.**
