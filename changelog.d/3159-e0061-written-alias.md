### Fixed

- **E0061 shows `D?` and `List[D]` as written when `D` is an alias (#3159).**
  - Before: `b has type java.util.Date?`.
  - Now: `b has type D? (= java.util.Date?)`.
