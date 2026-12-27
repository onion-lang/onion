### Fixed

- **Java's collectors take a function by its name.** `Collectors::summingInt(Emp::pay)`, `Comparator::comparingInt(Emp::pay)` and `Collectors::toMap(Emp::name, Emp::pay, (a, b) -> a + b)` compile.
  - Before: E0005 or E0001. A lambda with written types, `(e: Emp) -> e.pay()`, failed the same way.
- **`Collectors::groupingBy(Emp::dept, Collectors::summingInt((e) -> e.pay()))` knows what `e` is.**
- **A lambda copes with the null that Java passes for a number.** `map.compute(k, (key, n) -> (n ?: 0) + 1)` counts, and `future.handle((n, error) -> ..)` runs after an error.
  - Before: E0001 for the check, or a NullPointerException before the lambda began.
