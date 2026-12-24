### Fixed

- **`xs.fold([]) { acc, x -> acc + [x] }` compiles without a declared type.**
  - Before: E0001 on `acc + [x]`, which named a type `R` the program never wrote.
  - Now: the lambda says what the empty list or map holds. `foldl` and `reduce` do the same.
