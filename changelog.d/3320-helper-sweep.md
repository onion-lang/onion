### Documentation

- **Samples and guides call collection methods on the value (#3320).**
  - Before: `Colls::toList(args)`, `Colls::mutableListOf(3, 1, 2)`, `Maps::countBy(words) { ... }`.
  - Now: `args.toList`, `[3, 1, 2]`, `words.countBy { ... }`.
  - The collections guide no longer presents `Colls::map(xs, f)` as an alternative spelling.
