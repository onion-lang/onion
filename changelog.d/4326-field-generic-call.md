### Fixed

- **`val l = List::of("a")` as a field says it needs its type (E0135).**
  - Before: E0066, "raw type List is not allowed", about a type the user never wrote.
  - Now: E0135, "the field l needs its type: `l: Type = ...`".
